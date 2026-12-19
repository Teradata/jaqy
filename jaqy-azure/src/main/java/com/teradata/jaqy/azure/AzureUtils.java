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
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.azure.core.http.HttpClient;
import com.azure.core.http.okhttp.OkHttpAsyncHttpClientBuilder;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobStorageException;
import com.teradata.jaqy.JaqyException;
import com.teradata.jaqy.JaqyInterpreter;

import okhttp3.Dispatcher;
import okhttp3.OkHttpClient;

/**
 * @author  Heng Yuan
 */
class AzureUtils
{
    public final static String WASB_CLIENT_VAR = "WasbClient";
    public final static String WASB_ACCOUNT_VAR = "WasbAccountName";
    public final static String WASB_CONTAINER_VAR = "WasbContainerName";
    public final static String WASB_KEY_VAR = "WasbKey";
    public final static String WASB_ENDPOINT_VAR = "WasbEndpoint";
    private final static String BLOB_SERVER = ".blob.core.windows.net";

    private final static Pattern s_pattern = Pattern.compile ("(http|https|wasb|wasbs|adl)://([^/@]+@)?([^/]+)?(/.*)?");
    /** The first line of the message in an error response. */
    private final static Pattern s_messagePattern = Pattern.compile ("<Message>([^<\\r\\n]+)");

    /**
     * Creates an HTTP client which does not delay the exit of the program.
     * By default, OkHttp keeps its idle threads, which are not daemon threads,
     * for a minute.
     */
    private static HttpClient createHttpClient ()
    {
        ThreadPoolExecutor executor = new ThreadPoolExecutor (0, Integer.MAX_VALUE, 60, TimeUnit.SECONDS, new SynchronousQueue<Runnable> (), r -> {
            Thread t = new Thread (r, "jaqy-azure");
            t.setDaemon (true);
            return t;
        });
        OkHttpClient client = new OkHttpClient.Builder ().dispatcher (new Dispatcher (executor)).build ();
        return new OkHttpAsyncHttpClientBuilder (client).build ();
    }

    /**
     * Converts an exception from the Azure library to an IOException with a
     * short error message.
     */
    public static IOException getException (Exception ex)
    {
        if (ex instanceof JaqyException)
        {
            throw (JaqyException)ex;
        }
        String msg = ex.getMessage ();
        if (msg != null)
        {
            Matcher m = s_messagePattern.matcher (msg);
            if (m.find ())
            {
                msg = m.group (1);
            }
            else if (ex instanceof BlobStorageException)
            {
                // there is no message in the response.
                BlobStorageException e = (BlobStorageException)ex;
                msg = "Status code " + e.getStatusCode ();
                if (e.getErrorCode () != null)
                {
                    msg = msg + ", " + e.getErrorCode ();
                }
            }
        }
        return new IOException (msg, ex);
    }

    public static void setAccount (String account, JaqyInterpreter interpreter)
    {
        interpreter.setVariableValue (WASB_ACCOUNT_VAR, account);

        // clear the current client
        interpreter.setVariableValue (WASB_CLIENT_VAR, null);
    }

    public static void setContainer (String container, JaqyInterpreter interpreter)
    {
        interpreter.setVariableValue (WASB_CONTAINER_VAR, container);

        // clear the current client
        interpreter.setVariableValue (WASB_CLIENT_VAR, null);
    }

    public static void setKey (String key, JaqyInterpreter interpreter)
    {
        interpreter.setVariableValue (WASB_KEY_VAR, key);

        // clear the current client
        interpreter.setVariableValue (WASB_CLIENT_VAR, null);
    }

    public static void setEndPoint (String endPoint, JaqyInterpreter interpreter)
    {
        interpreter.setVariableValue (WASB_ENDPOINT_VAR, endPoint);

        // clear the current client
        interpreter.setVariableValue (WASB_CLIENT_VAR, null);
    }

    private static String getAccountString (JaqyInterpreter interpreter, String account)
    {
        StringBuilder sb = new StringBuilder ();
        String o;
        if (account.length () > 0)
        {
            sb.append ("AccountName=").append (account);
        }
        o = interpreter.getVariableString (WASB_KEY_VAR);
        if (o.length () > 0)
        {
            if (sb.length () > 0)
            {
                sb.append (';');
            }
            sb.append ("AccountKey=").append (o.toString ());
        }
        o = interpreter.getVariableString (WASB_ENDPOINT_VAR);
        if (o.length () > 0)
        {
            if (sb.length () > 0)
            {
                sb.append (';');
            }
            sb.append ("BlobEndpoint=").append (o.toString ());
        }
        return sb.toString ();
    }

    public static WasbClient getBlobClient (JaqyInterpreter interpreter, String account) throws IOException
    {
        Object o = interpreter.getVariableValue (WASB_CLIENT_VAR);
        if (o instanceof WasbClient)
        {
            WasbClient client = (WasbClient)o;
            if (account == null ||
                account.equals (client.account))
            {
                return client;
            }
        }
        if (account == null)
        {
            account = interpreter.getVariableString (WASB_ACCOUNT_VAR);
        }

        try
        {
            BlobServiceClient serviceClient = new BlobServiceClientBuilder ()
                .connectionString (getAccountString (interpreter, account))
                .httpClient (createHttpClient ())
                .buildClient ();
            WasbClient client = new WasbClient (serviceClient, account);
            interpreter.setVariableValue (WASB_CLIENT_VAR, client);
            return client;
        }
        catch (Exception ex)
        {
            throw getException (ex);
        }
    }

    public static AzurePathInfo getPathInfo (String path)
    {
        Matcher m = s_pattern.matcher (path);
        if (!m.find ())
            throw new IllegalArgumentException ("Invalid Azure path: " + path);
        AzurePathInfo info = new AzurePathInfo ();
        info.protocol = m.group (1);
        info.container = m.group (2);
        if (info.container != null)
        {
            // remove @ at then end
            info.container = info.container.substring (0, info.container.length () - 1);
        }
        info.account = m.group (3);
        if (info.account != null)
        {
            info.account = info.account.toLowerCase ();
            if (info.account.endsWith (BLOB_SERVER))
            {
                info.account = info.account.substring (0, info.account.length () - BLOB_SERVER.length ());
            }
        }
        info.file = m.group (4);
        if (info.file != null)
        {
            // remove leading /
            info.file = info.file.substring (1);
        }

        return info;
    }

    public static BlobContainerClient getContainer (String account, String container, JaqyInterpreter interpreter) throws IOException
    {
        BlobServiceClient client = getBlobClient (interpreter, account).client;
        try
        {
            if (container == null ||
                container.length () == 0)
            {
                container = interpreter.getVariableString (WASB_CONTAINER_VAR);
            }
            return client.getBlobContainerClient (container);
        }
        catch (Exception ex)
        {
            throw getException (ex);
        }
    }

    public static void createContainer (String container, JaqyInterpreter interpreter) throws IOException
    {
        BlobServiceClient client = getBlobClient (interpreter, null).client;
        try
        {
            client.getBlobContainerClient (container).createIfNotExists ();
        }
        catch (Exception ex)
        {
            throw getException (ex);
        }
    }

    public static void deleteContainer (String container, JaqyInterpreter interpreter) throws IOException
    {
        BlobServiceClient client = getBlobClient (interpreter, null).client;
        try
        {
            client.getBlobContainerClient (container).deleteIfExists ();
        }
        catch (Exception ex)
        {
            throw getException (ex);
        }
    }
}
