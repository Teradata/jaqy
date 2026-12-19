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

import org.junit.Assert;
import org.junit.Test;

import com.teradata.jaqy.Globals;
import com.teradata.jaqy.JaqyInterpreter;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * @author  Heng Yuan
 */
public class S3UtilsTest
{
    @Test
    public void testSettings ()
    {
        Globals globals = new Globals (null, null);
        JaqyInterpreter interpreter = new JaqyInterpreter (globals, null, null);

        S3Utils.setRegion ("us-west-2", interpreter);
        S3Client client = S3Utils.getS3Client (interpreter);
        Assert.assertEquals (Region.US_WEST_2, client.serviceClientConfiguration ().region ());
        Assert.assertSame (client, S3Utils.getS3Client (interpreter));

        // changing the settings should take effect on the next use
        S3Utils.setRegion ("eu-west-1", interpreter);
        S3Client client2 = S3Utils.getS3Client (interpreter);
        Assert.assertNotSame (client, client2);
        Assert.assertEquals (Region.EU_WEST_1, client2.serviceClientConfiguration ().region ());

        S3Utils.setAccess ("foo", interpreter);
        S3Utils.setSecret ("bar", interpreter);
        Assert.assertNotSame (client2, S3Utils.getS3Client (interpreter));
    }
}
