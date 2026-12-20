/*
 * Copyright (c) 2026 Teradata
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import com.teradata.jaqy.utils.AbortableOutputStream;

/**
 * Writes to a local file, which is deleted if the output is canceled.
 *
 * @author  Heng Yuan
 */
class LocalOutputStream extends AbortableOutputStream
{
    private final File m_file;
    private final FileOutputStream m_os;

    LocalOutputStream (File file) throws IOException
    {
        m_file = file;
        m_os = new FileOutputStream (file);
    }

    @Override
    public void write (int b) throws IOException
    {
        m_os.write (b);
    }

    @Override
    public void write (byte[] b, int off, int len) throws IOException
    {
        m_os.write (b, off, len);
    }

    @Override
    public void close () throws IOException
    {
        m_os.close ();
    }

    @Override
    public void abort () throws IOException
    {
        try
        {
            m_os.close ();
        }
        finally
        {
            // do not delete things like /dev/null or a named pipe.
            if (m_file.isFile ())
            {
                // if it is a symbolic link, delete the file and not the link.
                File file = m_file.getCanonicalFile ();
                if (!file.delete ())
                    throw new IOException ("Unable to delete " + file);
            }
        }
    }
}
