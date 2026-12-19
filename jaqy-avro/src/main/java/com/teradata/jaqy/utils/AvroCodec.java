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
package com.teradata.jaqy.utils;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.CRC32;

import org.apache.avro.file.Codec;
import org.apache.avro.file.CodecFactory;
import org.apache.avro.file.DataFileConstants;

/**
 * AVRO codecs which do not need native libraries.
 *
 * @author  Heng Yuan
 */
public class AvroCodec extends Codec
{
    private final String m_name;

    private AvroCodec (String name)
    {
        m_name = name;
    }

    /**
     * Replaces the codecs of the AVRO library.
     */
    public static void register ()
    {
        // The XZ codec of the AVRO library cannot find the XZ library, since
        // commons-compress is in jaqy rather than in the plugin.
        register (DataFileConstants.XZ_CODEC);
        if (CompressionUtils.PURE_JAVA)
        {
            register (DataFileConstants.SNAPPY_CODEC);
            register (DataFileConstants.ZSTANDARD_CODEC);
        }
    }

    private static void register (final String name)
    {
        CodecFactory.addCodec (name, new CodecFactory ()
        {
            @Override
            protected Codec createInstance ()
            {
                return new AvroCodec (name);
            }
        });
    }

    private static byte[] getBytes (ByteBuffer data)
    {
        byte[] bytes = new byte[data.remaining ()];
        data.duplicate ().get (bytes);
        return bytes;
    }

    private static int getChecksum (byte[] bytes)
    {
        CRC32 crc = new CRC32 ();
        crc.update (bytes, 0, bytes.length);
        return (int)crc.getValue ();
    }

    @Override
    public String getName ()
    {
        return m_name;
    }

    @Override
    public ByteBuffer compress (ByteBuffer data) throws IOException
    {
        byte[] bytes = getBytes (data);
        switch (m_name)
        {
            case DataFileConstants.SNAPPY_CODEC:
            {
                // The data is followed by the checksum of the uncompressed data.
                byte[] compressed = CompressionUtils.compressSnappy (bytes);
                ByteBuffer buffer = ByteBuffer.allocate (compressed.length + 4);
                buffer.put (compressed).putInt (getChecksum (bytes));
                buffer.flip ();
                return buffer;
            }
            case DataFileConstants.ZSTANDARD_CODEC:
                return ByteBuffer.wrap (CompressionUtils.compressZstd (bytes));
            default:
                return ByteBuffer.wrap (CompressionUtils.compressXz (bytes));
        }
    }

    @Override
    public ByteBuffer decompress (ByteBuffer data) throws IOException
    {
        byte[] bytes = getBytes (data);
        switch (m_name)
        {
            case DataFileConstants.SNAPPY_CODEC:
            {
                int length = bytes.length - 4;
                if (length < 0)
                    throw new IOException ("Invalid snappy data.");
                byte[] uncompressed = CompressionUtils.decompressSnappy (Arrays.copyOf (bytes, length));
                if (ByteBuffer.wrap (bytes).getInt (length) != getChecksum (uncompressed))
                    throw new IOException ("Checksum failure");
                return ByteBuffer.wrap (uncompressed);
            }
            case DataFileConstants.ZSTANDARD_CODEC:
                return ByteBuffer.wrap (CompressionUtils.decompressZstd (bytes));
            default:
                return ByteBuffer.wrap (CompressionUtils.decompressXz (bytes));
        }
    }

    @Override
    public int hashCode ()
    {
        return m_name.hashCode ();
    }

    @Override
    public boolean equals (Object o)
    {
        return o instanceof AvroCodec && m_name.equals (((AvroCodec)o).m_name);
    }
}
