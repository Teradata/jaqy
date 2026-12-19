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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.net.URL;

import org.junit.Assert;
import org.junit.Test;

import com.sun.net.httpserver.HttpServer;
import com.teradata.jaqy.interfaces.Path;
import com.teradata.jaqy.utils.FileUtils;

/**
 * @author  Heng Yuan
 */
public class URLPathTest
{
    @Test
    public void test1 () throws Exception
    {
        HttpPathHandler handler = new HttpPathHandler ();

        String url = "https://introcs.cs.princeton.edu/java/data/DJIA.csv";
        String parent = "https://introcs.cs.princeton.edu/java/data";
        Path path = handler.getPath (url, null);
        Assert.assertNotNull (path);
        Assert.assertEquals (url, path.getPath ());
        Assert.assertEquals (url, path.getCanonicalPath ());
        Assert.assertTrue (path.exists ());
        Assert.assertEquals (1071673, path.length ());
        Assert.assertEquals (1071673, path.length ());
        Assert.assertTrue (path.isFile ());

        path = path.getParent ();
        Assert.assertEquals (parent, path.getPath ());
        path = path.getRelativePath ("elements.csv");
        Assert.assertTrue (path.isFile ());

        path = path.getParent ();
        path = path.getRelativePath ("/java/data/DJIA.csv");
        Assert.assertEquals (url, path.getPath ());

        path = path.getParent ();
        path = path.getRelativePath ("../../java/data/DJIA.csv");
        Assert.assertEquals (url, path.getPath ());

        path = path.getParent ();
        path = path.getRelativePath ("../../java/data/abcdefghijklmnopqrstuvw.csv");
        Assert.assertFalse (path.exists ());
        Assert.assertFalse (path.exists ());
    }

    @Test (expected = IOException.class)
    public void test2 () throws Exception
    {
        HttpPathHandler handler = new HttpPathHandler ();

        String url = "https://www.example.com/test.csv";
        Path path = handler.getPath (url, null);
        path.getOutputStream ();
    }

    @Test
    public void test3 () throws Exception
    {
        String link = "https://github.com/Teradata/jaqy/raw/master/tests/unittests/url/data/dir1/script1.sql";
        String relink = "https://github.com/";
        String relink2 = "https://github.com/Teradata/";
        String relink3 = "https://github.com/Teradata/jaqy";
        URL url = new URL (link);

        URLPath path = new URLPath (new URL (link));
        Assert.assertEquals (url, path.getURL ());
        Assert.assertEquals (70, path.length ());

        URLPath relPath = (URLPath) path.getRelativePath ("../../../../../../../../../../");
        Assert.assertEquals (new URL (relink), relPath.getURL ());

        URLPath relPath2 = (URLPath) path.getRelativePath ("../../../../../../../../../");
        Assert.assertEquals (new URL (relink2), relPath2.getURL ());

        URLPath relPath3 = (URLPath) relPath2.getRelativePath ("jaqy");
        Assert.assertEquals (new URL (relink3), relPath3.getURL ());
}

    /**
     * Some servers respond with 403 to the default Accept header of Java 8.
     */
    @Test
    public void testAcceptHeader () throws Exception
    {
        byte[] data = "a,b,c".getBytes ("UTF-8");
        HttpServer server = HttpServer.create (new InetSocketAddress (InetAddress.getLoopbackAddress (), 0), 0);
        server.createContext ("/", exchange -> {
            boolean head = "HEAD".equals (exchange.getRequestMethod ());
            if (!"*/*".equals (exchange.getRequestHeaders ().getFirst ("Accept")))
            {
                exchange.sendResponseHeaders (403, -1);
            }
            else if (head)
            {
                exchange.getResponseHeaders ().set ("Content-Length", String.valueOf (data.length));
                exchange.sendResponseHeaders (200, -1);
            }
            else
            {
                exchange.sendResponseHeaders (200, data.length);
                exchange.getResponseBody ().write (data);
            }
            exchange.close ();
        });
        server.start ();
        try
        {
            URLPath path = new URLPath (new URL ("http", server.getAddress ().getAddress ().getHostAddress (), server.getAddress ().getPort (), "/test.csv"));
            try (InputStream is = path.getInputStream ())
            {
                Assert.assertEquals (0, FileUtils.compare (new ByteArrayInputStream (data), is));
            }
            Assert.assertTrue (path.exists ());
            Assert.assertEquals (data.length, path.length ());
        }
        finally
        {
            server.stop (0);
        }
    }

    /**
     * A server that accepts the connection but never responds should not
     * block forever.
     */
    @Test (timeout = 10000)
    public void testReadTimeout () throws Exception
    {
        try (ServerSocket server = new ServerSocket (0, 10, InetAddress.getLoopbackAddress ()))
        {
            URL url = new URL ("http", server.getInetAddress ().getHostAddress (), server.getLocalPort (), "/test.csv");
            URLPath path = new URLPath (url, 200);
            Assert.assertFalse (path.exists ());
            try
            {
                path.getInputStream ();
                Assert.fail ("SocketTimeoutException expected.");
            }
            catch (SocketTimeoutException ex)
            {
                // expected
            }
        }
    }
}
