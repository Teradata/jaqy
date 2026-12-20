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
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import com.teradata.jaqy.utils.FileUtils;

import software.amazon.awssdk.services.s3.S3Client;

/**
 * @author  Heng Yuan
 */
public class S3UploadStreamTest
{
    private final List<String> m_uploads = new ArrayList<String> ();
    private RuntimeException m_error;

    private S3Client getClient ()
    {
        return (S3Client)Proxy.newProxyInstance (getClass ().getClassLoader (), new Class<?>[] { S3Client.class }, (proxy, method, args) -> {
            Assert.assertEquals ("putObject", method.getName ());
            if (m_error != null)
                throw m_error;
            m_uploads.add (new String (Files.readAllBytes ((Path)args[1]), "utf-8"));
            return null;
        });
    }

    private Set<String> getTempFiles ()
    {
        String[] names = new File (System.getProperty ("java.io.tmpdir")).list ((dir, name) -> name.startsWith (FileUtils.TEMPFILE_PREFIX) && name.endsWith (FileUtils.TEMPFILE_SUFFIX));
        return new HashSet<String> (Arrays.asList (names));
    }

    @Test
    public void test () throws IOException
    {
        Set<String> tempFiles = getTempFiles ();

        S3UploadStream os = new S3UploadStream ("bucket", "file", getClient ());
        os.write ('a');
        os.write ("bcd".getBytes ("utf-8"), 1, 2);
        os.close ();
        os.close ();
        os.abort ();
        Assert.assertEquals (Arrays.asList ("acd"), m_uploads);

        // nothing is uploaded if it is canceled.
        os = new S3UploadStream ("bucket", "file", getClient ());
        os.write ('a');
        os.abort ();
        os.close ();
        Assert.assertEquals (1, m_uploads.size ());

        // it cannot be used after it is canceled.
        os = new S3UploadStream ("bucket", "file", getClient ());
        os.abort ();
        try
        {
            os.write ('a');
            Assert.fail ();
        }
        catch (IOException ex)
        {
        }

        m_error = new IllegalStateException ("test");
        os = new S3UploadStream ("bucket", "file", getClient ());
        try
        {
            os.close ();
            Assert.fail ();
        }
        catch (IllegalStateException ex)
        {
        }

        Assert.assertEquals (tempFiles, getTempFiles ());
    }
}
