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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import com.sun.net.httpserver.HttpServer;
import com.teradata.jaqy.utils.FileUtils;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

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

    /**
     * A S3 server for a single multipart upload.
     */
    private static class Server implements AutoCloseable
    {
        final HttpServer server = HttpServer.create (new InetSocketAddress ("127.0.0.1", 0), 0);
        final List<String> requests = new ArrayList<String> ();
        final List<String> bodies = new ArrayList<String> ();
        /** The part that fails, and how many times. */
        int errorPart;
        int errorCount;
        int errorCode;
        /** The errors of the last two requests. */
        String completeError;
        String abortError;
        /** The checksum type of the upload, and of each part. */
        final List<String> checksums = new ArrayList<String> ();

        Server () throws IOException
        {
            server.createContext ("/", exchange -> {
                String request = exchange.getRequestMethod () + " " + exchange.getRequestURI ();
                String body = read (exchange.getRequestBody ());
                requests.add (request);
                int code = 200;
                String response = "";
                if (request.equals ("POST /bucket/file?uploads"))
                {
                    checksums.add (exchange.getRequestHeaders ().getFirst ("x-amz-checksum-algorithm"));
                    response = "<InitiateMultipartUploadResult><UploadId>id</UploadId></InitiateMultipartUploadResult>";
                }
                else if (request.startsWith ("PUT /bucket/file?partNumber="))
                {
                    int part = Integer.parseInt (request.replaceAll (".*partNumber=([0-9]+).*", "$1"));
                    if (part == errorPart && errorCount-- > 0)
                        code = errorCode;
                    else
                        bodies.add (body);
                    checksums.add (exchange.getRequestHeaders ().getFirst ("x-amz-trailer"));
                    exchange.getResponseHeaders ().set ("ETag", "\"etag" + part + "\"");
                    exchange.getResponseHeaders ().set ("x-amz-checksum-crc32", "crc" + part);
                }
                else if (request.equals ("POST /bucket/file?uploadId=id"))
                {
                    bodies.add (body);
                    // S3 can give an error after it sends code 200.
                    response = completeError != null ? getError (completeError) : "<CompleteMultipartUploadResult></CompleteMultipartUploadResult>";
                }
                else if (request.startsWith ("DELETE"))
                {
                    code = 204;
                    if (abortError != null)
                    {
                        code = 403;
                        response = getError (abortError);
                    }
                }
                byte[] bytes = response.getBytes ("utf-8");
                exchange.sendResponseHeaders (code, bytes.length == 0 ? -1 : bytes.length);
                if (bytes.length > 0)
                    exchange.getResponseBody ().write (bytes);
                exchange.close ();
            });
            server.start ();
        }

        private static String getError (String code)
        {
            return "<Error><Code>" + code + "</Code><Message>" + code + " message</Message></Error>";
        }

        private static String read (InputStream is) throws IOException
        {
            ByteArrayOutputStream os = new ByteArrayOutputStream ();
            byte[] buffer = new byte[1000];
            int len;
            while ((len = is.read (buffer)) >= 0)
                os.write (buffer, 0, len);
            return os.toString ("utf-8");
        }

        S3Client getClient ()
        {
            return S3Client.builder ()
                           .endpointOverride (URI.create ("http://127.0.0.1:" + server.getAddress ().getPort ()))
                           .region (Region.US_WEST_2)
                           .forcePathStyle (true)
                           .httpClientBuilder (UrlConnectionHttpClient.builder ())
                           .credentialsProvider (StaticCredentialsProvider.create (AwsBasicCredentials.create ("a", "b")))
                           .build ();
        }

        @Override
        public void close ()
        {
            server.stop (0);
        }
    }

    private void write (Server server) throws IOException
    {
        try (S3Client client = server.getClient ())
        {
            S3UploadStream os = new S3UploadStream ("bucket", "file", client, 9, 4);
            os.write ("abcdefghij".getBytes ("utf-8"));
            os.close ();
        }
    }

    @Test
    public void multipartTest () throws IOException
    {
        Set<String> tempFiles = getTempFiles ();
        List<String> parts = Arrays.asList (
                "POST /bucket/file?uploads",
                "PUT /bucket/file?partNumber=1&uploadId=id",
                "PUT /bucket/file?partNumber=2&uploadId=id",
                "PUT /bucket/file?partNumber=3&uploadId=id",
                "POST /bucket/file?uploadId=id");
        try (Server server = new Server ())
        {
            write (server);
            Assert.assertEquals (parts, server.requests);
            Assert.assertEquals (Arrays.asList ("CRC32", "x-amz-checksum-crc32", "x-amz-checksum-crc32", "x-amz-checksum-crc32"), server.checksums);
            // Each part has a chunk with its data.
            Assert.assertTrue (server.bodies.get (0).contains ("\r\nabcd\r\n"));
            Assert.assertTrue (server.bodies.get (1).contains ("\r\nefgh\r\n"));
            Assert.assertTrue (server.bodies.get (2).contains ("\r\nij\r\n"));
            for (int i = 1; i <= 3; ++i)
                Assert.assertTrue (server.bodies.get (3).contains ("<Part><ETag>&quot;etag" + i + "&quot;</ETag><ChecksumCRC32>crc" + i + "</ChecksumCRC32><PartNumber>" + i + "</PartNumber></Part>"));
        }
        // The same part is read again after an error.
        try (Server server = new Server ())
        {
            server.errorPart = 2;
            server.errorCount = 1;
            server.errorCode = 500;
            write (server);
            Assert.assertEquals (6, server.requests.size ());
            Assert.assertEquals (4, server.bodies.size ());
            Assert.assertTrue (server.bodies.get (1).contains ("\r\nefgh\r\n"));
        }
        // The parts are deleted if one cannot be uploaded.  It is fine if there
        // are none.
        String delete = "DELETE /bucket/file?uploadId=id";
        for (String abortError : new String[]{ null, "NoSuchUpload", "AccessDenied" })
        {
            try (Server server = new Server ())
            {
                server.errorPart = 2;
                server.errorCount = 100;
                server.errorCode = 400;
                server.abortError = abortError;
                try
                {
                    write (server);
                    Assert.fail ();
                }
                catch (S3Exception ex)
                {
                    Assert.assertNotEquals ("AccessDenied", abortError);
                    Assert.assertEquals (400, ex.statusCode ());
                }
                catch (IOException ex)
                {
                    // Both errors are reported.
                    Assert.assertEquals ("AccessDenied", abortError);
                    Assert.assertEquals (400, ((S3Exception)ex.getCause ()).statusCode ());
                    Assert.assertTrue (ex.getMessage ().startsWith (ex.getCause ().getMessage ()));
                    Assert.assertTrue (ex.getMessage ().contains ("s3://bucket/file could not be deleted: AccessDenied message"));
                }
                Assert.assertEquals (Arrays.asList (parts.get (0), parts.get (1), parts.get (2), delete), server.requests);
            }
        }
        // They are also deleted if the file cannot be created from them.
        try (Server server = new Server ())
        {
            server.completeError = "InvalidPart";
            try
            {
                write (server);
                Assert.fail ();
            }
            catch (S3Exception ex)
            {
                Assert.assertEquals ("InvalidPart", ex.awsErrorDetails ().errorCode ());
            }
            Assert.assertEquals (delete, server.requests.get (server.requests.size () - 1));
        }
        Assert.assertEquals (tempFiles, getTempFiles ());
    }

    @Test
    public void singleTest () throws IOException
    {
        // A file of exactly the limit is still a single upload.
        S3UploadStream os = new S3UploadStream ("bucket", "file", getClient (), 3, 1);
        os.write ("abc".getBytes ("utf-8"));
        os.close ();
        Assert.assertEquals (Arrays.asList ("abc"), m_uploads);
    }

    @Test
    public void partSizeTest ()
    {
        long mb = 1024 * 1024;
        Assert.assertEquals (64 * mb, S3UploadStream.getPartSize (6 * 1024 * mb, 64 * mb));
        Assert.assertEquals (64 * mb, S3UploadStream.getPartSize (640000 * mb, 64 * mb));
        Assert.assertEquals (65 * mb, S3UploadStream.getPartSize (640000 * mb + 1, 64 * mb));
        // The largest file S3 allows, which is 10000 parts of 5 GB.
        long length = 10000 * 5 * 1024 * mb;
        long size = S3UploadStream.getPartSize (length, 64 * mb);
        Assert.assertEquals (5 * 1024 * mb, size);
        length -= mb / 2;
        size = S3UploadStream.getPartSize (length, 64 * mb);
        Assert.assertEquals (5 * 1024 * mb, size);
        Assert.assertEquals (10000, (length + size - 1) / size);
    }
}
