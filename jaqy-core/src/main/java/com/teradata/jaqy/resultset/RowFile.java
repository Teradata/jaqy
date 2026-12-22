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
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.Arrays;

import com.teradata.jaqy.utils.FileUtils;

/**
 * A temporary file of rows, which are appended, and then read in any order.
 * <p>
 * The rows are grouped in blocks.  Only the position of each block is kept
 * in memory, rather than the position of each row.
 *
 * @author  Heng Yuan
 */
class RowFile implements Closeable
{
    /** A block is written once it has this many bytes. */
    final static int BLOCK_SIZE = 64 * 1024;

    private final File m_file;
    private final RandomAccessFile m_io;

    /** The rows not written yet.  Each one is its length and its bytes. */
    private byte[] m_buffer = new byte[BLOCK_SIZE];
    private int m_length;

    private int m_numRows;
    private int m_numBlocks;
    /** The first row of each block, and of the next block to be written. */
    private int[] m_firstRows = new int[16];
    /** The start of each block, and of the next block to be written. */
    private long[] m_offsets = new long[16];
    private int m_maxBlock = BLOCK_SIZE;

    public RowFile () throws IOException
    {
        // Only the user can read a file created by Files.
        m_file = Files.createTempFile (FileUtils.TEMPFILE_PREFIX, FileUtils.TEMPFILE_SUFFIX).toFile ();
        m_file.deleteOnExit ();
        boolean success = false;
        try
        {
            m_io = new RandomAccessFile (m_file, "rw");
            success = true;
        }
        finally
        {
            if (!success)
                m_file.delete ();
        }
    }

    public int size ()
    {
        return m_numRows;
    }

    /**
     * Gets the size of the largest block, which is the memory a cursor uses.
     */
    public int getMaxBlock ()
    {
        return m_maxBlock;
    }

    public void add (byte[] bytes, int start, int length) throws IOException
    {
        if (m_numRows == Integer.MAX_VALUE)
            throw new IOException ("Too many rows.");
        long newLength = (long)m_length + 4 + length;
        if (newLength > m_buffer.length)
        {
            flush ();
            newLength = 4L + length;
            if (newLength > Integer.MAX_VALUE - 8)
                throw new IOException ("The row is too large.");
            if (newLength > m_buffer.length)
                m_buffer = new byte[(int)newLength];
        }
        m_buffer[m_length] = (byte)(length >> 24);
        m_buffer[m_length + 1] = (byte)(length >> 16);
        m_buffer[m_length + 2] = (byte)(length >> 8);
        m_buffer[m_length + 3] = (byte)length;
        System.arraycopy (bytes, start, m_buffer, m_length + 4, length);
        m_length = (int)newLength;
        ++m_numRows;
        if (m_length >= BLOCK_SIZE)
            flush ();
    }

    /**
     * Writes the rows that are only in memory.
     */
    private void flush () throws IOException
    {
        if (m_length == 0)
            return;
        long offset = m_offsets[m_numBlocks];
        m_io.seek (offset);
        m_io.write (m_buffer, 0, m_length);
        m_maxBlock = Math.max (m_maxBlock, m_length);
        ++m_numBlocks;
        if (m_numBlocks == m_offsets.length)
        {
            m_offsets = Arrays.copyOf (m_offsets, m_numBlocks * 2);
            m_firstRows = Arrays.copyOf (m_firstRows, m_numBlocks * 2);
        }
        m_offsets[m_numBlocks] = offset + m_length;
        m_firstRows[m_numBlocks] = m_numRows;
        m_length = 0;
        // Do not keep the memory of a very large row.
        if (m_buffer.length > BLOCK_SIZE)
            m_buffer = new byte[BLOCK_SIZE];
    }

    @Override
    public void close ()
    {
        try
        {
            m_io.close ();
        }
        catch (IOException ex)
        {
        }
        m_file.delete ();
    }

    /**
     * Reads the rows.  Each cursor keeps the last block it read.
     */
    class Cursor
    {
        private byte[] m_bytes;
        private int m_block = -1;
        /** The start of each row in the block, and the end of the block. */
        private int[] m_starts;
        private int m_index;

        /**
         * Moves to a row.
         *
         * @param   row
         *          the row, from 0.
         */
        public void move (int row) throws IOException
        {
            if (m_block < 0 ||
                row < m_firstRows[m_block] ||
                row >= m_firstRows[m_block + 1])
            {
                load (row);
            }
            m_index = row - m_firstRows[m_block];
        }

        private void load (int row) throws IOException
        {
            flush ();
            m_block = -1;
            int block = Arrays.binarySearch (m_firstRows, 0, m_numBlocks, row);
            if (block < 0)
                block = -block - 2;
            int length = (int)(m_offsets[block + 1] - m_offsets[block]);
            if (m_bytes == null || m_bytes.length < length || m_bytes.length > BLOCK_SIZE)
                m_bytes = new byte[Math.max (length, BLOCK_SIZE)];
            m_io.seek (m_offsets[block]);
            m_io.readFully (m_bytes, 0, length);

            int numRows = m_firstRows[block + 1] - m_firstRows[block];
            m_starts = new int[numRows + 1];
            int start = 0;
            for (int i = 0; i < numRows; ++i)
            {
                m_starts[i] = start;
                start += 4 + (((m_bytes[start] & 0xff) << 24) |
                              ((m_bytes[start + 1] & 0xff) << 16) |
                              ((m_bytes[start + 2] & 0xff) << 8) |
                              (m_bytes[start + 3] & 0xff));
            }
            m_starts[numRows] = start;
            m_block = block;
        }

        public byte[] getBytes ()
        {
            return m_bytes;
        }

        public int getStart ()
        {
            return m_starts[m_index] + 4;
        }

        public int getLength ()
        {
            return m_starts[m_index + 1] - m_starts[m_index] - 4;
        }
    }
}
