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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import com.teradata.jaqy.utils.AbortableOutputStream;
import com.teradata.jaqy.utils.FileUtils;

import software.amazon.awssdk.services.s3.S3Client;

/**
 * @author Heng Yuan
 */
class S3UploadStream extends AbortableOutputStream
{
    private final String m_bucket;
    private final String m_file;
    private final File m_tmpFile;
    private final FileOutputStream m_os;
    private final S3Client m_s3;
    private boolean m_closed;
    private boolean m_error;

    S3UploadStream (String bucket, String file, S3Client s3) throws IOException
    {
        m_bucket = bucket;
        m_file = file;
        m_tmpFile = FileUtils.createTempFile ().getFile ();
        // in case the program exits before the stream is closed
        m_tmpFile.deleteOnExit ();
        m_os = new FileOutputStream (m_tmpFile);
        m_s3 = s3;
    }

    @Override
    public void write (int b) throws IOException
    {
        write (new byte[] { (byte)b }, 0, 1);
    }

    @Override
    public void write (byte b[], int off, int len) throws IOException
    {
        try
        {
            m_os.write (b, off, len);
        }
        catch (IOException ex)
        {
            m_error = true;
            throw ex;
        }
    }

    @Override
    public void flush () throws IOException
    {
        m_os.flush ();
    }

    @Override
    public void close () throws IOException
    {
        if (m_closed)
            return;
        m_closed = true;
        try
        {
            m_os.close ();
            // do not upload an incomplete file after an error.
            if (m_error)
                return;
            m_s3.putObject (b -> b.bucket (m_bucket).key (m_file), m_tmpFile.toPath ());
        }
        finally
        {
            m_tmpFile.delete ();
        }
    }

    @Override
    public void abort () throws IOException
    {
        if (m_closed)
            return;
        m_closed = true;
        try
        {
            m_os.close ();
        }
        finally
        {
            m_tmpFile.delete ();
        }
    }
}
