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
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Random;

import org.apache.avro.file.Codec;
import org.apache.avro.file.CodecFactory;
import org.apache.parquet.bytes.BytesInput;
import org.apache.parquet.hadoop.metadata.CompressionCodecName;
import org.junit.Assert;
import org.junit.Test;
import org.xerial.snappy.Snappy;

import com.github.luben.zstd.Zstd;
import com.teradata.jaqy.JaqyException;

/**
 * @author  Heng Yuan
 */
public class CompressionTest
{
    private static byte[][] getSamples ()
    {
        byte[] random = new byte[300000];
        new Random (1).nextBytes (random);
        byte[] repeated = new byte[300000];
        for (int i = 0; i < repeated.length; ++i)
            repeated[i] = (byte)("jaqy".charAt (i % 4) + i / 50000);
        return new byte[][] { new byte[0], new byte[] { 1 }, random, repeated };
    }

    @Test
    public void testParquet () throws IOException
    {
        JaqyParquetCodecFactory factory = new JaqyParquetCodecFactory ();
        for (CompressionCodecName name : CompressionCodecName.values ())
        {
            if (name == CompressionCodecName.BROTLI)
                continue;
            for (byte[] sample : getSamples ())
            {
                byte[] compressed = factory.getCompressor (name).compress (BytesInput.from (sample)).toByteArray ();
                byte[] result = factory.getDecompressor (name).decompress (BytesInput.from (compressed), sample.length).toByteArray ();
                Assert.assertArrayEquals (name.name (), sample, result);

                ByteBuffer output = ByteBuffer.allocate (sample.length);
                factory.getDecompressor (name).decompress (ByteBuffer.wrap (compressed), compressed.length, output, sample.length);
                Assert.assertArrayEquals (name.name (), sample, output.array ());
            }
        }
    }

    @Test (expected = JaqyException.class)
    public void testParquetBrotli ()
    {
        new JaqyParquetCodecFactory ().getCompressor (CompressionCodecName.BROTLI);
    }

    @Test (expected = IOException.class)
    public void testParquetWrongSize () throws IOException
    {
        JaqyParquetCodecFactory factory = new JaqyParquetCodecFactory ();
        BytesInput compressed = factory.getCompressor (CompressionCodecName.SNAPPY).compress (BytesInput.from (new byte[100]));
        factory.getDecompressor (CompressionCodecName.SNAPPY).decompress (BytesInput.from (compressed.toByteArray ()), 101);
    }

    /**
     * The pure Java and the native libraries have to understand each other.
     */
    @Test
    public void testNative () throws IOException
    {
        for (byte[] sample : getSamples ())
        {
            Assert.assertArrayEquals (sample, Snappy.uncompress (CompressionUtils.compressSnappy (sample)));
            Assert.assertArrayEquals (sample, CompressionUtils.decompressSnappy (Snappy.compress (sample)));
            Assert.assertArrayEquals (sample, Zstd.decompress (CompressionUtils.compressZstd (sample), sample.length));
            Assert.assertArrayEquals (sample, CompressionUtils.decompressZstd (Zstd.compress (sample)));
            Assert.assertArrayEquals (sample, CompressionUtils.decompressZstd (Zstd.compress (sample, 19), sample.length));
        }
    }

    /**
     * The code used on big endian platforms has to understand the one used on
     * the others, and vice versa.
     */
    @Test
    public void testPortableLz4 () throws IOException
    {
        for (byte[] sample : getSamples ())
        {
            int size = sample.length;
            byte[] compressed = CompressionUtils.compressLz4Portable (sample, 0, size);
            Assert.assertArrayEquals (sample, CompressionUtils.decompressLz4Portable (compressed, 0, compressed.length));
            Assert.assertArrayEquals (sample, CompressionUtils.decompressLz4 (compressed, size));
            compressed = CompressionUtils.compressLz4 (sample);
            Assert.assertArrayEquals (sample, CompressionUtils.decompressLz4Portable (compressed, 0, compressed.length));

            compressed = CompressionUtils.compressLz4HadoopPortable (sample);
            Assert.assertArrayEquals (sample, CompressionUtils.decompressLz4HadoopPortable (compressed, size));
            Assert.assertArrayEquals (sample, CompressionUtils.decompressLz4Hadoop (compressed, size));
            compressed = CompressionUtils.compressLz4Hadoop (sample);
            Assert.assertArrayEquals (sample, CompressionUtils.decompressLz4HadoopPortable (compressed, size));
        }
    }

    @Test (expected = IOException.class)
    public void testPortableLz4Truncated () throws IOException
    {
        byte[] compressed = CompressionUtils.compressLz4HadoopPortable (new byte[1000]);
        CompressionUtils.decompressLz4HadoopPortable (Arrays.copyOf (compressed, compressed.length - 1), 1000);
    }

    private static Codec createCodec (CodecFactory factory) throws Exception
    {
        Method method = CodecFactory.class.getDeclaredMethod ("createInstance");
        method.setAccessible (true);
        return (Codec)method.invoke (factory);
    }

    private static byte[] getBytes (ByteBuffer buffer)
    {
        byte[] bytes = new byte[buffer.remaining ()];
        buffer.get (bytes);
        return bytes;
    }

    @Test
    public void testAvro () throws Exception
    {
        AvroCodec.register ();
        CodecFactory[] originals = { CodecFactory.snappyCodec (), CodecFactory.zstandardCodec (3), CodecFactory.xzCodec (6) };
        for (CodecFactory factory : originals)
        {
            Codec original = createCodec (factory);
            Codec codec = createCodec (CodecFactory.fromString (original.getName ()));
            Assert.assertTrue (codec instanceof AvroCodec);
            Assert.assertEquals (original.getName (), codec.getName ());
            for (byte[] sample : getSamples ())
            {
                Assert.assertArrayEquals (sample, getBytes (original.decompress (codec.compress (ByteBuffer.wrap (sample)))));
                Assert.assertArrayEquals (sample, getBytes (codec.decompress (original.compress (ByteBuffer.wrap (sample)))));
            }
        }
    }

    @Test
    public void testAvroSnappyChecksum () throws Exception
    {
        AvroCodec.register ();
        Codec codec = createCodec (CodecFactory.fromString ("snappy"));
        byte[] bytes = getBytes (codec.compress (ByteBuffer.wrap (new byte[] { 1, 2, 3 })));
        bytes[bytes.length - 1] ^= 1;
        try
        {
            codec.decompress (ByteBuffer.wrap (Arrays.copyOf (bytes, bytes.length)));
            Assert.fail ();
        }
        catch (IOException ex)
        {
            Assert.assertEquals ("Checksum failure", ex.getMessage ());
        }
    }
}
