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
import java.util.ArrayList;
import java.util.List;

import com.teradata.jaqy.utils.AbortableOutputStream;
import com.teradata.jaqy.utils.FileUtils;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ChecksumAlgorithm;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.NoSuchUploadException;
import software.amazon.awssdk.services.s3.model.UploadPartResponse;

/**
 * Writes a temporary file, which is uploaded when the stream is closed.
 *
 * S3 only allows 5 GB in a single upload, so a larger file is uploaded in
 * parts.  The S3 file is created, or replaced, after all the parts are
 * uploaded.
 *
 * @author Heng Yuan
 */
class S3UploadStream extends AbortableOutputStream
{
    private final static long MB = 1024 * 1024;
    /** The largest file S3 allows in a single upload. */
    private final static long MAX_SINGLE_SIZE = 5 * 1024 * MB;
    private final static long MIN_PART_SIZE = 64 * MB;
    /** The largest number of parts S3 allows. */
    private final static int MAX_PARTS = 10000;

    private final String m_bucket;
    private final String m_file;
    private final File m_tmpFile;
    private final FileOutputStream m_os;
    private final S3Client m_s3;
    private boolean m_closed;
    private boolean m_error;
    private final long m_maxSingleSize;
    private final long m_minPartSize;

    S3UploadStream (String bucket, String file, S3Client s3) throws IOException
    {
        this (bucket, file, s3, MAX_SINGLE_SIZE, MIN_PART_SIZE);
    }

    /**
     * @param   maxSingleSize
     *          a file larger than this is uploaded in parts.
     * @param   minPartSize
     *          the part size, unless there would be too many parts.
     */
    S3UploadStream (String bucket, String file, S3Client s3, long maxSingleSize, long minPartSize) throws IOException
    {
        m_maxSingleSize = maxSingleSize;
        m_minPartSize = minPartSize;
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
            if (m_tmpFile.length () <= m_maxSingleSize)
                m_s3.putObject (b -> b.bucket (m_bucket).key (m_file), m_tmpFile.toPath ());
            else
                uploadParts ();
        }
        finally
        {
            m_tmpFile.delete ();
        }
    }

    /**
     * Gets the size of each part, other than the last one.
     */
    static long getPartSize (long length, long minPartSize)
    {
        long size = (length + MAX_PARTS - 1) / MAX_PARTS;
        if (size <= minPartSize)
            return minPartSize;
        // use whole MBs
        return (size + MB - 1) / MB * MB;
    }

    private void uploadParts () throws IOException
    {
        // S3 checks the checksum of each part.
        String uploadId = m_s3.createMultipartUpload (b -> b.bucket (m_bucket).key (m_file).checksumAlgorithm (ChecksumAlgorithm.CRC32)).uploadId ();
        try
        {
            long length = m_tmpFile.length ();
            long partSize = getPartSize (length, m_minPartSize);
            List<CompletedPart> parts = new ArrayList<CompletedPart> ();
            for (long start = 0; start < length; start += partSize)
            {
                parts.add (uploadPart (uploadId, parts.size () + 1, start, Math.min (partSize, length - start)));
            }
            m_s3.completeMultipartUpload (b -> b.bucket (m_bucket).key (m_file).uploadId (uploadId).multipartUpload (m -> m.parts (parts)));
        }
        catch (IOException | RuntimeException ex)
        {
            cancelParts (uploadId, ex);
            throw ex;
        }
    }

    private CompletedPart uploadPart (String uploadId, int partNumber, long start, long length) throws IOException
    {
        try (FilePartProvider provider = new FilePartProvider (m_tmpFile, start, length))
        {
            UploadPartResponse response = m_s3.uploadPart (b -> b.bucket (m_bucket).key (m_file).uploadId (uploadId).partNumber (partNumber).checksumAlgorithm (ChecksumAlgorithm.CRC32),
                                                           RequestBody.fromContentProvider (provider, length, "application/octet-stream"));
            return CompletedPart.builder ().partNumber (partNumber).eTag (response.eTag ()).checksumCRC32 (response.checksumCRC32 ()).build ();
        }
    }

    /**
     * Deletes the parts uploaded, since S3 keeps and charges for them
     * otherwise.
     *
     * @param   error
     *          the error of the upload.
     * @throws  IOException
     *          if the parts cannot be deleted.  It has both errors.
     */
    private void cancelParts (String uploadId, Exception error) throws IOException
    {
        try
        {
            m_s3.abortMultipartUpload (b -> b.bucket (m_bucket).key (m_file).uploadId (uploadId));
        }
        catch (NoSuchUploadException ex)
        {
            // there are no parts to delete
        }
        catch (RuntimeException ex)
        {
            throw new IOException (error.getMessage () + "  The parts uploaded to s3://" + m_bucket + "/" + m_file + " could not be deleted: " + ex.getMessage (), error);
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
