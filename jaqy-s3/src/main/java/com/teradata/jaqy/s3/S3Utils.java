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
package com.teradata.jaqy.s3;

import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.interfaces.Variable;

import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

/**
 * @author  Heng Yuan
 */
public class S3Utils
{
    public final static String S3BUILDER_VAR = "s3builder";
    public final static String S3CLIENT_VAR = "s3client";
    public final static String S3ACCESS_VAR = "s3access";
    public final static String S3SECRET_VAR = "s3secret";

    public static void setAccess (String access, JaqyInterpreter interpreter)
    {
        interpreter.setVariableValue (S3ACCESS_VAR, access);

        // clear the current s3 client
        interpreter.setVariableValue (S3CLIENT_VAR, null);
    }

    public static void setSecret (String secret, JaqyInterpreter interpreter)
    {
        interpreter.setVariableValue (S3SECRET_VAR, secret);

        // clear the current s3 client
        interpreter.setVariableValue (S3CLIENT_VAR, null);
    }

    public static void setRegion (String region, JaqyInterpreter interpreter)
    {
        // an empty region means using the default one
        getS3Builder (interpreter).region (region.length () == 0 ? null : Region.of (region));

        // clear the current s3 client
        interpreter.setVariableValue (S3CLIENT_VAR, null);
    }

    /**
     * Use the default credentials.  If there are none, use the anonymous
     * access, so that publicly accessible buckets can be used without any
     * settings.
     */
    private static AwsCredentialsProvider getDefaultCredentialsProvider ()
    {
        AwsCredentialsProvider provider = DefaultCredentialsProvider.builder ().build ();
        return () ->
        {
            try
            {
                return provider.resolveCredentials ();
            }
            catch (SdkClientException ex)
            {
                return AnonymousCredentialsProvider.create ().resolveCredentials ();
            }
        };
    }

    public static S3ClientBuilder getS3Builder (JaqyInterpreter interpreter)
    {
        Object o = interpreter.getVariableValue (S3BUILDER_VAR);
        if (o instanceof S3ClientBuilder)
            return (S3ClientBuilder)o;
        S3ClientBuilder builder = S3Client.builder ();
        // Specify the HTTP client, since the SDK cannot look it up from
        // the plugin class loader.
        builder.httpClientBuilder (UrlConnectionHttpClient.builder ());
        builder.forcePathStyle (true);
        builder.credentialsProvider (getDefaultCredentialsProvider ());
        // allow buckets that are not in the configured region
        builder.crossRegionAccessEnabled (true);
        interpreter.setVariableValue (S3BUILDER_VAR, builder);
        return builder;
    }

    public static S3Client getS3Client (JaqyInterpreter interpreter)
    {
        {
            Object o = interpreter.getVariableValue (S3CLIENT_VAR);
            if (o instanceof S3Client)
                return (S3Client)o;
        }

        // now we need to setup a new client.
        S3ClientBuilder builder = getS3Builder (interpreter);

        // check if we need to set up the access / secret key
        String access = null;
        String secret = null;
        {
            Object o = interpreter.getVariableValue (S3ACCESS_VAR);
            if (o != null)
                access = o.toString ();
        }
        {
            Object o = interpreter.getVariableValue (S3SECRET_VAR);
            if (o != null)
                secret = o.toString ();
        }
        if (access != null &&
            secret != null)
        {
            /*
             * When both access and secret are null, we are using the default
             * values (i.e. from credential file or env variables etc).
             *
             * When both are set, then we override the default settings (and
             * subsequent uses).
             */
            if (access.length () == 0 &&
                secret.length () == 0)
            {
                /*
                 * This is for accessing publicly accessible buckets.
                 */
                builder.credentialsProvider (AnonymousCredentialsProvider.create ());
            }
            else
            {
                builder.credentialsProvider (StaticCredentialsProvider.create (AwsBasicCredentials.create (access, secret)));
            }
        }

        S3Client client = builder.build ();

        // now save the client to s3client variable
        Variable clientVar = interpreter.getVariable (S3CLIENT_VAR);
        if (clientVar == null)
        {
            clientVar = new Variable ()
            {
                private S3Client m_client;

                @Override
                public Object get ()
                {
                    return m_client;
                }

                @Override
                public boolean set (Object value)
                {
                    if (value != null && !(value instanceof S3Client))
                        return false;
                    m_client = (S3Client) value;
                    return true;
                }

                @Override
                public String getName ()
                {
                    return S3CLIENT_VAR;
                }
            };
        }
        clientVar.set (client);
        interpreter.registerVariable (clientVar);
        return client;
    }
}
