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
package com.teradata.jaqy.azure;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import com.azure.storage.blob.specialized.BlockBlobClient;
import com.teradata.jaqy.utils.AbortableOutputStream;

/**
 * Writes a block blob, one block at a time.  The blob is created, or replaced,
 * when the stream is closed.
 *
 * The output stream of the Azure library is asynchronous.  It keeps a number
 * of blocks in memory.
 *
 * @author  Heng Yuan
 */
class WasbOutputStream extends AbortableOutputStream
{
    private final static int BLOCK_SIZE = 4 * 1024 * 1024;

    private final BlockBlobClient m_blob;
    private final List<String> m_blockIds = new ArrayList<String> ();
    private final byte[] m_buffer = new byte[BLOCK_SIZE];
    private int m_length;
    private boolean m_closed;
    private IOException m_error;

    public WasbOutputStream (BlockBlobClient blob)
    {
        m_blob = blob;
    }

    private void checkState () throws IOException
    {
        if (m_error != null)
            throw new IOException (m_error.getMessage (), m_error);
        if (m_closed)
            throw new IOException ("The stream is closed.");
    }

    private void writeBlock () throws IOException
    {
        // all the ids of a blob must have the same length
        String id = String.format ("%08d", m_blockIds.size ());
        id = Base64.getEncoder ().encodeToString (id.getBytes (StandardCharsets.US_ASCII));
        try
        {
            m_blob.stageBlock (id, new ByteArrayInputStream (m_buffer, 0, m_length), m_length);
        }
        catch (RuntimeException ex)
        {
            m_error = AzureUtils.getException (ex);
            throw m_error;
        }
        m_blockIds.add (id);
        m_length = 0;
    }

    @Override
    public void write (int b) throws IOException
    {
        checkState ();
        m_buffer[m_length++] = (byte)b;
        if (m_length == BLOCK_SIZE)
            writeBlock ();
    }

    @Override
    public void write (byte[] bytes, int offset, int length) throws IOException
    {
        checkState ();
        while (length > 0)
        {
            int size = Math.min (length, BLOCK_SIZE - m_length);
            System.arraycopy (bytes, offset, m_buffer, m_length, size);
            m_length += size;
            offset += size;
            length -= size;
            if (m_length == BLOCK_SIZE)
                writeBlock ();
        }
    }

    @Override
    public void close () throws IOException
    {
        if (m_closed)
            return;
        m_closed = true;
        // do not create an incomplete blob after an error.
        if (m_error != null)
            return;
        if (m_length > 0)
            writeBlock ();
        try
        {
            m_blob.commitBlockList (m_blockIds, true);
        }
        catch (RuntimeException ex)
        {
            m_error = AzureUtils.getException (ex);
            throw m_error;
        }
    }

    @Override
    public void abort ()
    {
        // The blob is not changed until the blocks are committed.  Azure
        // removes the uncommitted blocks by itself.
        m_closed = true;
    }
}
