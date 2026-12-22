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
package com.teradata.jaqy.resultset;

import java.io.Closeable;
import java.io.IOException;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.PriorityQueue;

import com.teradata.jaqy.JaqyException;

/**
 * The rows of an {@link InMemoryResultSet}.  They are kept in memory until
 * they use more than a given number of bytes, and then all of them, and the
 * rows added after, are written to a temporary file.
 * <p>
 * A row that was read from the file is a new copy each time.
 *
 * @author  Heng Yuan
 */
public class RowStore extends AbstractList<Object[]> implements Closeable
{
    /** The part of the Java heap the rows may use before they go to a file. */
    private final static int HEAP_FRACTION = 8;

    private final long m_memoryLimit;
    private ArrayList<Object[]> m_rows = new ArrayList<Object[]> ();
    private long m_memory;
    private RowCodec m_codec;
    private RowFile m_file;
    private RowFile.Cursor m_cursor;

    /**
     * Creates a store that keeps rows in memory up to an eighth of the Java
     * heap.
     */
    public RowStore ()
    {
        this (Runtime.getRuntime ().maxMemory () / HEAP_FRACTION);
    }

    /**
     * @param   memoryLimit
     *          the bytes the rows may use in memory.
     */
    public RowStore (long memoryLimit)
    {
        m_memoryLimit = memoryLimit;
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

    @Override
    public int size ()
    {
        return m_file != null ? m_file.size () : m_rows.size ();
    }

    @Override
    public boolean add (Object[] row)
    {
        try
        {
            if (m_file != null)
            {
                write (m_file, row);
                return true;
            }
            m_rows.add (row);
            // Without a limit, the size does not matter.
            if (m_memoryLimit != Long.MAX_VALUE)
            {
                m_memory += RowCodec.getSize (row);
                if (m_memory > m_memoryLimit)
                    spill (row.length);
            }
            return true;
        }
        catch (IOException ex)
        {
            throw new JaqyException (ex);
        }
    }

    private void spill (int columns) throws IOException
    {
        m_codec = new RowCodec (columns);
        m_file = new RowFile ();
        m_cursor = m_file.new Cursor ();
        for (int i = 0; i < m_rows.size (); ++i)
            write (m_file, m_rows.get (i));
        m_rows = null;
    }

    private void write (RowFile file, Object[] row) throws IOException
    {
        int length = m_codec.encode (row);
        file.add (m_codec.getBytes (), 0, length);
    }

    private Object[] read (RowFile.Cursor cursor, int row) throws IOException
    {
        cursor.move (row);
        return m_codec.decode (cursor.getBytes (), cursor.getStart (), cursor.getLength ());
    }

    @Override
    public Object[] get (int index)
    {
        if (m_file == null)
            return m_rows.get (index);
        if (index < 0 || index >= m_file.size ())
            throw new IndexOutOfBoundsException ("Index: " + index + ", Size: " + m_file.size ());
        try
        {
            return read (m_cursor, index);
        }
        catch (IOException ex)
        {
            throw new JaqyException (ex);
        }
    }

    /**
     * Sorts the rows.  Rows that are equal stay in the same order.
     */
    @Override
    public void sort (Comparator<? super Object[]> comparator)
    {
        if (m_file == null)
        {
            m_rows.sort (comparator);
            return;
        }
        try
        {
            RowFile file = sortFile (comparator);
            m_file.close ();
            m_file = file;
            m_cursor = file.new Cursor ();
        }
        catch (IOException ex)
        {
            throw new JaqyException (ex);
        }
    }

    /**
     * Sorts as many rows as fit in memory at a time, and then merges these
     * sorted runs.
     */
    private RowFile sortFile (Comparator<? super Object[]> comparator) throws IOException
    {
        RowFile file = new RowFile ();
        RowFile merged = null;
        boolean success = false;
        try
        {
            ArrayList<Integer> starts = writeRuns (file, comparator);
            while (starts.size () > 1)
            {
                // Each run being merged has one block in memory.
                int fanIn = (int)Math.max (2, Math.min (starts.size (), m_memoryLimit / (2L * file.getMaxBlock ())));
                merged = new RowFile ();
                ArrayList<Integer> mergedStarts = new ArrayList<Integer> ();
                for (int i = 0; i < starts.size (); i += fanIn)
                {
                    mergedStarts.add (merged.size ());
                    merge (file, starts, i, Math.min (i + fanIn, starts.size ()), merged, comparator);
                }
                file.close ();
                file = merged;
                merged = null;
                starts = mergedStarts;
            }
            success = true;
            return file;
        }
        finally
        {
            if (!success)
            {
                file.close ();
                if (merged != null)
                    merged.close ();
            }
        }
    }

    /**
     * @return  the first row of each run.
     */
    private ArrayList<Integer> writeRuns (RowFile file, Comparator<? super Object[]> comparator) throws IOException
    {
        ArrayList<Integer> starts = new ArrayList<Integer> ();
        ArrayList<Object[]> rows = new ArrayList<Object[]> ();
        long memory = 0;
        int size = m_file.size ();
        for (int i = 0; i < size; ++i)
        {
            Object[] row = read (m_cursor, i);
            rows.add (row);
            memory += RowCodec.getSize (row);
            if (memory > m_memoryLimit || i == size - 1)
            {
                rows.sort (comparator);
                starts.add (file.size ());
                for (Object[] r : rows)
                    write (file, r);
                rows.clear ();
                memory = 0;
            }
        }
        return starts;
    }

    /**
     * A run being merged.
     */
    private class Run
    {
        final RowFile.Cursor cursor;
        final int id;
        final int end;
        int index;
        Object[] row;

        Run (RowFile file, int id, int start, int end) throws IOException
        {
            this.cursor = file.new Cursor ();
            this.id = id;
            this.index = start;
            this.end = end;
            row = read (cursor, index);
        }

        boolean next () throws IOException
        {
            ++index;
            if (index >= end)
                return false;
            row = read (cursor, index);
            return true;
        }
    }

    private void merge (RowFile file, ArrayList<Integer> starts, int first, int last, RowFile merged, final Comparator<? super Object[]> comparator) throws IOException
    {
        PriorityQueue<Run> queue = new PriorityQueue<Run> (last - first, new Comparator<Run> ()
        {
            @Override
            public int compare (Run r1, Run r2)
            {
                int c = comparator.compare (r1.row, r2.row);
                return c != 0 ? c : Integer.compare (r1.id, r2.id);
            }
        });
        for (int i = first; i < last; ++i)
        {
            int end = (i + 1 < starts.size ()) ? starts.get (i + 1) : file.size ();
            queue.add (new Run (file, i, starts.get (i), end));
        }
        while (!queue.isEmpty ())
        {
            Run run = queue.poll ();
            merged.add (run.cursor.getBytes (), run.cursor.getStart (), run.cursor.getLength ());
            if (run.next ())
                queue.add (run);
        }
    }

    private static void free (Object[] row)
    {
        for (Object o : row)
        {
            if (o instanceof CachedClob)
                ((CachedClob)o).free ();
            else if (o instanceof CachedBlob)
                ((CachedBlob)o).free ();
            else if (o instanceof CachedSQLXML)
                ((CachedSQLXML)o).free ();
        }
    }

    /**
     * Frees the rows, and deletes the files.
     */
    @Override
    public void close ()
    {
        if (m_rows != null)
        {
            for (Object[] row : m_rows)
                free (row);
        }
        m_rows = new ArrayList<Object[]> ();
        if (m_file != null)
            m_file.close ();
        if (m_codec != null)
            m_codec.close ();
        m_file = null;
        m_cursor = null;
        m_codec = null;
    }
}
