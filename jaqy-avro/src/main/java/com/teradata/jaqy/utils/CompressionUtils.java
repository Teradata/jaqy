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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import org.brotli.dec.BrotliInputStream;
import org.tukaani.xz.LZMA2Options;
import org.tukaani.xz.XZInputStream;
import org.tukaani.xz.XZOutputStream;
import org.xerial.snappy.Snappy;

import com.github.luben.zstd.Zstd;

import io.airlift.compress.Compressor;
import io.airlift.compress.Decompressor;
import io.airlift.compress.hadoop.HadoopStreams;
import io.airlift.compress.lz4.Lz4Compressor;
import io.airlift.compress.lz4.Lz4Decompressor;
import io.airlift.compress.snappy.SnappyCompressor;
import io.airlift.compress.snappy.SnappyDecompressor;
import io.airlift.compress.zstd.ZstdCompressor;
import io.airlift.compress.zstd.ZstdDecompressor;
import io.airlift.compress.zstd.ZstdInputStream;

/**
 * Compression functions used by AVRO and Parquet.
 *
 * The pure Java library is used where possible, so that the native libraries
 * for most platforms do not have to be in the plugin.  It only works on little
 * endian platforms.  The native libraries are used for the others.
 *
 * @author  Heng Yuan
 */
public class CompressionUtils
{
    public final static boolean PURE_JAVA = ByteOrder.nativeOrder () == ByteOrder.LITTLE_ENDIAN;

    /**
     * LZ4 and LZO do not have native libraries to fall back on.
     */
    private static void checkPureJava () throws IOException
    {
        if (!PURE_JAVA)
            throw new IOException ("LZ4 and LZO compression are not supported on big endian platforms.");
    }

    private static byte[] compress (Compressor compressor, byte[] bytes)
    {
        byte[] buffer = new byte[compressor.maxCompressedLength (bytes.length)];
        int length = compressor.compress (bytes, 0, bytes.length, buffer, 0, buffer.length);
        return Arrays.copyOf (buffer, length);
    }

    private static byte[] decompress (Decompressor decompressor, byte[] bytes, int size) throws IOException
    {
        byte[] buffer = new byte[size];
        int length = decompressor.decompress (bytes, 0, bytes.length, buffer, 0, size);
        if (length != size)
            throw new IOException ("Expected " + size + " bytes after decompression, but got " + length + ".");
        return buffer;
    }

    private static byte[] readFully (InputStream is) throws IOException
    {
        ByteArrayOutputStream os = new ByteArrayOutputStream ();
        byte[] buffer = new byte[8192];
        int length;
        while ((length = is.read (buffer)) >= 0)
            os.write (buffer, 0, length);
        return os.toByteArray ();
    }

    private static byte[] readFully (InputStream is, int size) throws IOException
    {
        byte[] buffer = new byte[size];
        int offset = 0;
        while (offset < size)
        {
            int length = is.read (buffer, offset, size - offset);
            if (length < 0)
                throw new EOFException ("Expected " + size + " bytes after decompression, but got " + offset + ".");
            offset += length;
        }
        return buffer;
    }

    public static byte[] compressSnappy (byte[] bytes) throws IOException
    {
        if (PURE_JAVA)
            return compress (new SnappyCompressor (), bytes);
        return Snappy.compress (bytes);
    }

    public static byte[] decompressSnappy (byte[] bytes) throws IOException
    {
        if (PURE_JAVA)
            return decompress (new SnappyDecompressor (), bytes, SnappyDecompressor.getUncompressedLength (bytes, 0));
        return Snappy.uncompress (bytes);
    }

    public static byte[] compressZstd (byte[] bytes)
    {
        if (PURE_JAVA)
            return compress (new ZstdCompressor (), bytes);
        return Zstd.compress (bytes);
    }

    public static byte[] decompressZstd (byte[] bytes) throws IOException
    {
        // The uncompressed size may not be in the data.
        InputStream is = new ByteArrayInputStream (bytes);
        try (InputStream zis = PURE_JAVA ? new ZstdInputStream (is) : new com.github.luben.zstd.ZstdInputStream (is))
        {
            return readFully (zis);
        }
    }

    public static byte[] decompressZstd (byte[] bytes, int size) throws IOException
    {
        if (PURE_JAVA)
            return decompress (new ZstdDecompressor (), bytes, size);
        return Zstd.decompress (bytes, size);
    }

    public static byte[] compressLz4 (byte[] bytes) throws IOException
    {
        checkPureJava ();
        return compress (new Lz4Compressor (), bytes);
    }

    public static byte[] decompressLz4 (byte[] bytes, int size) throws IOException
    {
        checkPureJava ();
        return decompress (new Lz4Decompressor (), bytes, size);
    }

    /**
     * Compresses the data in the block format of Hadoop.
     */
    public static byte[] compressHadoop (HadoopStreams streams, byte[] bytes) throws IOException
    {
        checkPureJava ();
        ByteArrayOutputStream bos = new ByteArrayOutputStream ();
        try (OutputStream os = streams.createOutputStream (bos))
        {
            os.write (bytes, 0, bytes.length);
        }
        return bos.toByteArray ();
    }

    public static byte[] decompressHadoop (HadoopStreams streams, byte[] bytes, int size) throws IOException
    {
        checkPureJava ();
        try (InputStream is = streams.createInputStream (new ByteArrayInputStream (bytes)))
        {
            return readFully (is, size);
        }
    }

    public static byte[] compressGzip (byte[] bytes) throws IOException
    {
        ByteArrayOutputStream bos = new ByteArrayOutputStream ();
        try (OutputStream os = new GZIPOutputStream (bos))
        {
            os.write (bytes);
        }
        return bos.toByteArray ();
    }

    public static byte[] decompressGzip (byte[] bytes, int size) throws IOException
    {
        try (InputStream is = new GZIPInputStream (new ByteArrayInputStream (bytes)))
        {
            return readFully (is, size);
        }
    }

    public static byte[] decompressBrotli (byte[] bytes, int size) throws IOException
    {
        try (InputStream is = new BrotliInputStream (new ByteArrayInputStream (bytes)))
        {
            return readFully (is, size);
        }
    }

    public static byte[] compressXz (byte[] bytes) throws IOException
    {
        ByteArrayOutputStream bos = new ByteArrayOutputStream ();
        try (OutputStream os = new XZOutputStream (bos, new LZMA2Options ()))
        {
            os.write (bytes);
        }
        return bos.toByteArray ();
    }

    public static byte[] decompressXz (byte[] bytes) throws IOException
    {
        try (InputStream is = new XZInputStream (new ByteArrayInputStream (bytes)))
        {
            return readFully (is);
        }
    }
}
