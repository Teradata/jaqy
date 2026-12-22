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
package com.teradata.jaqy.path;

import java.io.BufferedInputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import software.amazon.awssdk.http.ContentStreamProvider;

/**
 * Reads a part of a file.  The AWS library asks for a new stream each time
 * it needs to read the part again, such as to retry after an error.
 *
 * @author  Heng Yuan
 */
class FilePartProvider implements ContentStreamProvider, Closeable
{
    private final static int BUFFER_SIZE = 64 * 1024;

    private static class PartInputStream extends InputStream
    {
        private final InputStream m_is;
        private long m_remaining;

        PartInputStream (InputStream is, long length)
        {
            m_is = is;
            m_remaining = length;
        }

        @Override
        public int read () throws IOException
        {
            if (m_remaining <= 0)
                return -1;
            int b = m_is.read ();
            if (b >= 0)
                --m_remaining;
            return b;
        }

        @Override
        public int read (byte[] bytes, int offset, int length) throws IOException
        {
            if (length == 0)
                return 0;
            if (m_remaining <= 0)
                return -1;
            int count = m_is.read (bytes, offset, (int)Math.min (length, m_remaining));
            if (count > 0)
                m_remaining -= count;
            return count;
        }

        @Override
        public void close () throws IOException
        {
            m_is.close ();
        }
    }

    private final File m_file;
    private final long m_start;
    private final long m_length;
    private InputStream m_is;

    FilePartProvider (File file, long start, long length)
    {
        m_file = file;
        m_start = start;
        m_length = length;
    }

    @Override
    public InputStream newStream ()
    {
        try
        {
            close ();
            FileInputStream is = new FileInputStream (m_file);
            m_is = is;
            is.getChannel ().position (m_start);
            m_is = new PartInputStream (new BufferedInputStream (is, BUFFER_SIZE), m_length);
            return m_is;
        }
        catch (IOException ex)
        {
            throw new UncheckedIOException (ex);
        }
    }

    /**
     * Closes the last stream.
     */
    @Override
    public void close () throws IOException
    {
        if (m_is != null)
        {
            m_is.close ();
            m_is = null;
        }
    }
}
