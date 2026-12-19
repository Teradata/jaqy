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

import com.azure.storage.blob.BlobServiceClient;

/**
 * A blob client and the name of the account it is for.
 *
 * BlobServiceClient.getAccountName () guesses the name from the end point,
 * which can be wrong for a custom end point.
 *
 * @author  Heng Yuan
 */
class WasbClient
{
    public final BlobServiceClient client;
    public final String account;

    public WasbClient (BlobServiceClient client, String account)
    {
        this.client = client;
        this.account = account;
    }
}
