/*
 * Copyright (c) 2017-2021 Teradata
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.teradata.jaqy.utils;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * Rows of text that are read back once, in order.  They are kept in memory
 * until they use more than a given number of bytes, and then all of them,
 * and the rows added after, are written to a temporary file.
 *
 * @author  Heng Yuan
 */
public class RowCache implements Closeable
{
    /** The part of the Java heap the rows may use before they go to a file. */
    private final static int HEAP_FRACTION = 8;

    private final long m_memoryLimit;
    private final ArrayList<String[]> m_rows = new ArrayList<String[]> ();
    private long m_memory;
    private int m_columns;
    private File m_file;
    private DataOutputStream m_os;
    private DataInputStream m_is;
    private int m_index;

    /**
     * Creates a cache that keeps rows in memory up to an eighth of the
     * Java heap.
     */
    public RowCache ()
    {
        this (Runtime.getRuntime ().maxMemory () / HEAP_FRACTION);
    }

    /**
     * @param   memoryLimit
     *          the bytes the rows may use in memory.
     */
    public RowCache (long memoryLimit)
    {
        m_memoryLimit = memoryLimit;
    }

    /**
     * An estimate of the memory a row uses.
     */
    private static long getSize (String[] row)
    {
        long size = 16 + 8L * row.length;
        for (String str : row)
        {
            if (str != null)
                size += 40 + 2L * str.length ();
        }
        return size;
    }

    public void add (String[] row) throws IOException
    {
        m_columns = row.length;
        if (m_os != null)
        {
            write (row);
            return;
        }
        m_rows.add (row);
        m_memory += getSize (row);
        if (m_memory > m_memoryLimit)
        {
            spill ();
        }
    }

    /**
     * Checks if the rows are in a file.
     *
     * @return  true if the rows are in a file.
     */
    public boolean isSpilled ()
    {
        return m_file != null;
    }

    private void spill () throws IOException
    {
        m_file = FileUtils.createTempFile ().getFile ();
        m_file.deleteOnExit ();
        m_os = new DataOutputStream (new BufferedOutputStream (new FileOutputStream (m_file)));
        for (String[] row : m_rows)
        {
            write (row);
        }
        m_rows.clear ();
        m_memory = 0;
    }

    private void write (String[] row) throws IOException
    {
        for (String str : row)
        {
            if (str == null)
            {
                m_os.writeInt (-1);
            }
            else
            {
                byte[] bytes = str.getBytes (StandardCharsets.UTF_8);
                m_os.writeInt (bytes.length);
                m_os.write (bytes);
            }
        }
    }

    /**
     * Gets the next row, in the order they were added.
     *
     * @return  the next row, or null if there are no more rows.
     */
    public String[] next () throws IOException
    {
        if (m_file == null)
        {
            if (m_index >= m_rows.size ())
                return null;
            String[] row = m_rows.get (m_index);
            // The row is not needed after it is read.
            m_rows.set (m_index, null);
            ++m_index;
            return row;
        }
        if (m_os != null)
        {
            m_os.close ();
            m_os = null;
            m_is = new DataInputStream (new BufferedInputStream (new FileInputStream (m_file)));
        }
        if (m_is == null)
            return null;
        String[] row = new String[m_columns];
        for (int i = 0; i < m_columns; ++i)
        {
            int len;
            try
            {
                len = m_is.readInt ();
            }
            catch (EOFException ex)
            {
                if (i == 0)
                {
                    m_is.close ();
                    m_is = null;
                    return null;
                }
                throw ex;
            }
            if (len < 0)
            {
                row[i] = null;
            }
            else
            {
                byte[] bytes = new byte[len];
                m_is.readFully (bytes);
                row[i] = new String (bytes, StandardCharsets.UTF_8);
            }
        }
        return row;
    }

    /**
     * Frees the rows and deletes the file.
     */
    @Override
    public void close ()
    {
        m_rows.clear ();
        try
        {
            if (m_os != null)
                m_os.close ();
        }
        catch (IOException ex)
        {
        }
        try
        {
            if (m_is != null)
                m_is.close ();
        }
        catch (IOException ex)
        {
        }
        m_os = null;
        m_is = null;
        if (m_file != null)
        {
            m_file.delete ();
            m_file = null;
        }
    }
}
