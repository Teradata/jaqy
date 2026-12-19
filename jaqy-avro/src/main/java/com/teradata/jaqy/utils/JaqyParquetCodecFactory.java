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

import org.apache.parquet.bytes.BytesInput;
import org.apache.parquet.compression.CompressionCodecFactory;
import org.apache.parquet.hadoop.metadata.CompressionCodecName;

import com.teradata.jaqy.JaqyException;

import io.airlift.compress.lz4.Lz4HadoopStreams;
import io.airlift.compress.lzo.LzoHadoopStreams;

/**
 * Parquet codecs which do not need Hadoop or, on most platforms, native
 * libraries.
 *
 * @author  Heng Yuan
 */
public class JaqyParquetCodecFactory implements CompressionCodecFactory
{
    private static class CompressorImpl implements BytesInputCompressor
    {
        private final CompressionCodecName m_name;

        CompressorImpl (CompressionCodecName name)
        {
            m_name = name;
        }

        @Override
        public BytesInput compress (BytesInput input) throws IOException
        {
            if (m_name == CompressionCodecName.UNCOMPRESSED)
                return input;
            byte[] bytes = input.toByteArray ();
            switch (m_name)
            {
                case SNAPPY:
                    return BytesInput.from (CompressionUtils.compressSnappy (bytes));
                case GZIP:
                    return BytesInput.from (CompressionUtils.compressGzip (bytes));
                case ZSTD:
                    return BytesInput.from (CompressionUtils.compressZstd (bytes));
                case LZ4_RAW:
                    return BytesInput.from (CompressionUtils.compressLz4 (bytes));
                case LZ4:
                    return BytesInput.from (CompressionUtils.compressHadoop (new Lz4HadoopStreams (), bytes));
                case LZO:
                    return BytesInput.from (CompressionUtils.compressHadoop (new LzoHadoopStreams (), bytes));
                default:
                    throw new IOException (m_name + " compression is not supported.");
            }
        }

        @Override
        public CompressionCodecName getCodecName ()
        {
            return m_name;
        }

        @Override
        public void release ()
        {
        }
    }

    private static class DecompressorImpl implements BytesInputDecompressor
    {
        private final CompressionCodecName m_name;

        DecompressorImpl (CompressionCodecName name)
        {
            m_name = name;
        }

        private byte[] decompress (byte[] bytes, int size) throws IOException
        {
            if (size == 0)
                return new byte[0];
            byte[] result;
            switch (m_name)
            {
                case SNAPPY:
                    result = CompressionUtils.decompressSnappy (bytes);
                    break;
                case GZIP:
                    result = CompressionUtils.decompressGzip (bytes, size);
                    break;
                case ZSTD:
                    result = CompressionUtils.decompressZstd (bytes, size);
                    break;
                case LZ4_RAW:
                    result = CompressionUtils.decompressLz4 (bytes, size);
                    break;
                case LZ4:
                    result = CompressionUtils.decompressHadoop (new Lz4HadoopStreams (), bytes, size);
                    break;
                case LZO:
                    result = CompressionUtils.decompressHadoop (new LzoHadoopStreams (), bytes, size);
                    break;
                case BROTLI:
                    result = CompressionUtils.decompressBrotli (bytes, size);
                    break;
                default:
                    throw new IOException (m_name + " compression is not supported.");
            }
            if (result.length != size)
                throw new IOException ("Expected " + size + " bytes after decompression, but got " + result.length + ".");
            return result;
        }

        @Override
        public BytesInput decompress (BytesInput input, int size) throws IOException
        {
            if (m_name == CompressionCodecName.UNCOMPRESSED)
                return input;
            return BytesInput.from (decompress (input.toByteArray (), size));
        }

        @Override
        public void decompress (ByteBuffer input, int compressedSize, ByteBuffer output, int size) throws IOException
        {
            byte[] bytes = new byte[compressedSize];
            input.get (bytes);
            output.put (m_name == CompressionCodecName.UNCOMPRESSED ? bytes : decompress (bytes, size));
        }

        @Override
        public void release ()
        {
        }
    }

    @Override
    public BytesInputCompressor getCompressor (CompressionCodecName name)
    {
        // Fail before anything is written.
        if (name == CompressionCodecName.BROTLI)
            throw new JaqyException ("Exporting with brotli compression is not supported.");
        if (!CompressionUtils.PURE_JAVA &&
            (name == CompressionCodecName.LZ4 || name == CompressionCodecName.LZ4_RAW || name == CompressionCodecName.LZO))
            throw new JaqyException ("LZ4 and LZO compression are not supported on big endian platforms.");
        return new CompressorImpl (name);
    }

    @Override
    public BytesInputDecompressor getDecompressor (CompressionCodecName name)
    {
        return new DecompressorImpl (name);
    }

    @Override
    public void release ()
    {
    }
}
