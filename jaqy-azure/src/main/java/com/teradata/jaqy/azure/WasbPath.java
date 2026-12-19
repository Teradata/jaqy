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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.logging.Level;

import com.azure.storage.blob.BlobContainerClient;
import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.interfaces.Path;

/**
 * @author Heng Yuan
 */
class WasbPath implements Path
{
    private final BlobContainerClient m_container;
    private final String m_account;
    private final String m_blobName;
    private final JaqyInterpreter m_interpreter;

    private long m_length;

    public WasbPath (BlobContainerClient container, String account, String blobName, JaqyInterpreter interpreter)
    {
        m_container = container;
        m_account = account;
        m_blobName = blobName;
        m_length = -1;
        m_interpreter = interpreter;
    }

    private void getLength ()
    {
        try
        {
            m_length = m_container.getBlobClient (m_blobName).getProperties ().getBlobSize ();
        }
        catch (Exception ex)
        {
            m_interpreter.getGlobals ().log (Level.INFO, ex);
            m_length = Long.MIN_VALUE;
        }
    }

    private String getParentFile (String file)
    {
        int index = file.lastIndexOf ('/');
        if (index < 0)
            return "";
        else if (index < (file.length () - 1))
            return file.substring (0, index);
        else
        {
            index = file.lastIndexOf ('/', index);
            if (index < 0)
                return "";
            else
                return file.substring (0, index);
        }
    }

    @Override
    public Path getParent ()
    {
        return new WasbPath (m_container, m_account, getParentFile (m_blobName), m_interpreter);
    }

    @Override
    public Path getRelativePath (String name)
    {
        String file;
        if (name.startsWith ("/"))
            file = name.substring (1);
        else
        {
            file = getParentFile (m_blobName);
            while (name.startsWith ("../"))
            {
                name = name.substring (3);
                file = getParentFile (file);
            }
    
            if (file.endsWith ("/"))
                file = file + name;
            else if (file.length () > 0)
                file = file + "/" + name;
            else
                file = name;
        }

        return new WasbPath (m_container, m_account, file, m_interpreter);
    }

    @Override
    public String getPath ()
    {
        return "wasb://" + m_container.getBlobContainerName () + '@' + m_account + '/' + m_blobName;
    }

    @Override
    public String getCanonicalPath ()
    {
        return getPath ();
    }

    @Override
    public boolean isFile ()
    {
        return exists ();
    }

    @Override
    public long length ()
    {
        if (m_length >= 0)
            return m_length;
        if (m_length == Long.MIN_VALUE)
            return 0L;
        getLength ();
        if (m_length >= 0)
            return m_length;
        return 0L;
    }

    @Override
    public boolean exists ()
    {
        if (m_length >= 0)
            return true;
        if (m_length == Long.MIN_VALUE)
            return false;
        getLength ();
        return m_length >= 0;
    }

    @Override
    public InputStream getInputStream () throws IOException
    {
        try
        {
            return m_container.getBlobClient (m_blobName).openInputStream ();
        }
        catch (Exception ex)
        {
            throw AzureUtils.getException (ex);
        }
    }

    @Override
    public OutputStream getOutputStream () throws IOException
    {
        try
        {
            return new WasbOutputStream (m_container.getBlobClient (m_blobName).getBlockBlobClient ());
        }
        catch (Exception ex)
        {
            throw AzureUtils.getException (ex);
        }
    }
}
