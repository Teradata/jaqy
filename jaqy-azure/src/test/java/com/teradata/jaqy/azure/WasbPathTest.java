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

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import com.teradata.jaqy.Globals;
import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.interfaces.Path;
import com.teradata.jaqy.utils.AbortableOutputStream;

/**
 * @author  Heng Yuan
 */
public class WasbPathTest
{
    @Test
    public void testPath () throws Exception
    {
        Globals globals = new Globals (null, null);
        JaqyInterpreter interpreter = new JaqyInterpreter (globals, null, null);
        AzurePathHandler handler = new AzurePathHandler ();
        AzureUtils.setAccount ("devstoreaccount1", interpreter);
        AzureUtils.setKey ("Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==", interpreter);
        AzureUtils.setEndPoint ("http://127.0.0.1:10000/devstoreaccount1", interpreter);

        AzureUtils.createContainer ("testcontainer", interpreter);

        Path path = handler.getPath ("wasb://testcontainer@/abc/test.txt", interpreter);
        Assert.assertNotNull (path);
        Assert.assertEquals ("wasb://testcontainer@devstoreaccount1/abc/test.txt", path.getPath ());

        path = handler.getPath ("wasbs://testcontainer@/abc/test.txt", interpreter);
        Assert.assertNotNull (path);

        Path parent = path.getParent ();
        Assert.assertNotNull (parent);
        Assert.assertFalse (parent.exists ());
        Assert.assertEquals ("wasb://testcontainer@devstoreaccount1/abc", parent.getPath ());

        Path relative = path.getRelativePath ("def.txt");
        Assert.assertEquals (0L, relative.length ());
        Assert.assertFalse (relative.exists ());
        Assert.assertEquals ("wasb://testcontainer@devstoreaccount1/abc/def.txt", relative.getPath ());
        Assert.assertEquals ("wasb://testcontainer@devstoreaccount1/abc/def.txt", relative.getCanonicalPath ());

        AzureUtils.deleteContainer ("testcontainer", interpreter);
    }

    @Test
    public void testNames () throws Exception
    {
        Globals globals = new Globals (null, null);
        JaqyInterpreter interpreter = new JaqyInterpreter (globals, null, null);
        AzurePathHandler handler = new AzurePathHandler ();
        AzureUtils.setAccount ("devstoreaccount1", interpreter);
        AzureUtils.setKey ("Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==", interpreter);
        AzureUtils.setEndPoint ("http://127.0.0.1:10000/devstoreaccount1", interpreter);

        AzureUtils.createContainer ("testnames", interpreter);
        try
        {
            String[] names = { "a%20b+c.txt", "dir/a b.txt", "\u65e5\u672c#x?y.txt", "100%" };
            for (String name : names)
            {
                Path path = handler.getPath ("wasb://testnames@/" + name, interpreter);
                // the second write replaces the first one.
                write (path, "long text");
                write (path, name);

                path = handler.getPath ("wasb://testnames@/" + name, interpreter);
                byte[] bytes = name.getBytes ("utf-8");
                Assert.assertEquals (bytes.length, path.length ());
                byte[] buffer = new byte[bytes.length];
                try (InputStream is = path.getInputStream ())
                {
                    new DataInputStream (is).readFully (buffer);
                    Assert.assertEquals (-1, is.read ());
                }
                Assert.assertArrayEquals (bytes, buffer);
                Assert.assertNotNull (AzureUtils.getContainer (null, "testnames", interpreter).listBlobs ().stream ()
                                                .filter (item -> name.equals (item.getName ())).findAny ().orElse (null));
            }
        }
        finally
        {
            AzureUtils.deleteContainer ("testnames", interpreter);
        }
    }

    @Test
    public void testErrors () throws Exception
    {
        Globals globals = new Globals (null, null);
        JaqyInterpreter interpreter = new JaqyInterpreter (globals, null, null);
        AzurePathHandler handler = new AzurePathHandler ();
        AzureUtils.setAccount ("devstoreaccount1", interpreter);
        AzureUtils.setKey ("Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==", interpreter);
        AzureUtils.setEndPoint ("http://127.0.0.1:10000/devstoreaccount1", interpreter);

        AzureUtils.createContainer ("testerrors", interpreter);
        try
        {
            Path path = handler.getPath ("wasb://testerrors@/missing.txt", interpreter);
            // nothing is changed if it is canceled.
            Path canceled = handler.getPath ("wasb://testerrors@/canceled.txt", interpreter);
            OutputStream os = canceled.getOutputStream ();
            os.write (new byte[5 * 1024 * 1024]);
            AbortableOutputStream.abort (os);
            os.close ();
            Assert.assertFalse (canceled.exists ());

            try
            {
                path.getInputStream ();
                Assert.fail ();
            }
            catch (IOException ex)
            {
                Assert.assertEquals ("The specified blob does not exist.", ex.getMessage ());
            }

            AzureUtils.setKey ("AAAA", interpreter);
            try
            {
                handler.getPath ("wasb://testerrors@/missing.txt", interpreter);
                Assert.fail ();
            }
            catch (IOException ex)
            {
                Assert.assertTrue (ex.getMessage (), ex.getMessage ().startsWith ("Server failed to authenticate the request."));
            }
        }
        finally
        {
            AzureUtils.setKey ("Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==", interpreter);
            AzureUtils.deleteContainer ("testerrors", interpreter);
        }
    }

    @Test
    public void testOutputStream () throws Exception
    {
        Globals globals = new Globals (null, null);
        JaqyInterpreter interpreter = new JaqyInterpreter (globals, null, null);
        AzurePathHandler handler = new AzurePathHandler ();
        AzureUtils.setAccount ("devstoreaccount1", interpreter);
        AzureUtils.setKey ("Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==", interpreter);
        AzureUtils.setEndPoint ("http://127.0.0.1:10000/devstoreaccount1", interpreter);

        AzureUtils.createContainer ("testoutput", interpreter);
        try
        {
            int block = 4 * 1024 * 1024;
            for (int size : new int[]{ 0, 1, block - 1, block, block + 1, 2 * block + 5 })
            {
                byte[] bytes = new byte[size];
                new Random (size).nextBytes (bytes);

                Path path = handler.getPath ("wasb://testoutput@/file", interpreter);
                OutputStream os = path.getOutputStream ();
                if (size > 0)
                {
                    os.write (bytes[0]);
                    os.write (bytes, 1, size - 1);
                }
                os.close ();
                // closing again does nothing
                os.close ();

                Assert.assertEquals (size, path.length ());
                byte[] buffer = new byte[size];
                try (InputStream is = path.getInputStream ())
                {
                    new DataInputStream (is).readFully (buffer);
                    Assert.assertEquals (-1, is.read ());
                }
                Assert.assertArrayEquals (bytes, buffer);
            }

            // a failed write is reported, and close () does not create the blob.
            Path path = handler.getPath ("wasb://testoutput@/failed", interpreter);
            OutputStream os = path.getOutputStream ();
            AzureUtils.deleteContainer ("testoutput", interpreter);
            try
            {
                os.write (new byte[block]);
                Assert.fail ();
            }
            catch (IOException ex)
            {
                Assert.assertEquals ("The specified container does not exist.", ex.getMessage ());
            }
            AzureUtils.createContainer ("testoutput", interpreter);
            os.close ();
            Assert.assertFalse (path.exists ());
        }
        finally
        {
            AzureUtils.deleteContainer ("testoutput", interpreter);
        }
    }

    private static void write (Path path, String text) throws IOException
    {
        try (OutputStream os = path.getOutputStream ())
        {
            os.write (text.getBytes ("utf-8"));
        }
    }
}
