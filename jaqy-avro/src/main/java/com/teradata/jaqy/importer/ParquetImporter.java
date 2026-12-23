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
package com.teradata.jaqy.importer;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;
import org.apache.parquet.avro.AvroParquetReader;
import org.apache.parquet.hadoop.ParquetFileReader;
import org.apache.parquet.hadoop.ParquetReader;
import org.apache.parquet.schema.MessageType;

import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.connection.JaqyConnection;
import com.teradata.jaqy.connection.JaqyPreparedStatement;
import com.teradata.jaqy.interfaces.JaqyHelper;
import com.teradata.jaqy.interfaces.JaqyImporter;
import com.teradata.jaqy.interfaces.Path;
import com.teradata.jaqy.path.FilePath;
import com.teradata.jaqy.schema.ParameterInfo;
import com.teradata.jaqy.schema.SchemaInfo;
import com.teradata.jaqy.utils.AvroUtils;
import com.teradata.jaqy.utils.ColumnConverter;
import com.teradata.jaqy.utils.JaqyParquetCodecFactory;
import com.teradata.jaqy.utils.JaqyParquetInputFile;
import com.teradata.jaqy.utils.JaqyParquetIterator;

/**
 * @author Heng Yuan
 */
class ParquetImporter implements JaqyImporter
{
    private final Path m_file;
    private final JaqyConnection m_conn;
    private ParquetReader<GenericRecord> m_reader;
    private GenericRecord m_record;
    private MessageType m_parquetSchema;
    private String[] m_exps;
    private ColumnConverter[] m_converters;

    public ParquetImporter (JaqyConnection conn, Path file) throws IOException
    {
        m_conn = conn;
        m_file = file;
        openFile (file);
    }

    private void openFile (Path file) throws IOException
    {
        if (!(file instanceof FilePath))
        {
            throw new IOException (getName () + " only supports file path.");
        }
        JaqyParquetInputFile inputFile = new JaqyParquetInputFile ((FilePath)file);
        if (m_parquetSchema == null)
        {
            try (ParquetFileReader reader = ParquetFileReader.open (inputFile))
            {
                m_parquetSchema = reader.getFileMetaData ().getSchema ();
            }
        }
        m_reader = AvroParquetReader.<GenericRecord>builder (inputFile)
                .withDataModel (GenericData.get ())
                .withCodecFactory (new JaqyParquetCodecFactory ())
                .build ();
    }

    @Override
    public void close () throws IOException
    {
        m_reader.close ();
    }

    @Override
    public String getName ()
    {
        return "pq";
    }

    @Override
    public SchemaInfo getSchema () throws IOException
    {
        GenericRecord record = m_reader.read ();
        if (record == null)
        {
            return null;
        }

        // Start from the beginning again, since the first row needs to be
        // scanned as well.
        m_reader.close ();
        openFile (m_file);
        SchemaInfo schema = AvroUtils.getSchema (record.getSchema (), new JaqyParquetIterator (m_reader), getConverters (record.getSchema ()));
        m_reader.close ();
        openFile (m_file);
        return schema;
    }

    private ColumnConverter[] getConverters (Schema schema)
    {
        List<Schema.Field> fields = schema.getFields ();
        ColumnConverter[] converters = new ColumnConverter[fields.size ()];
        for (int i = 0; i < converters.length; ++i)
        {
            String name = fields.get (i).name ();
            if (m_parquetSchema.containsField (name))
                converters[i] = ColumnConverter.getConverter (m_parquetSchema.getType (name));
        }
        return converters;
    }

    @Override
    public boolean next () throws Exception
    {
        m_record = m_reader.read ();
        if (m_converters == null && m_record != null)
            m_converters = getConverters (m_record.getSchema ());
        return m_record != null;
    }

    @Override
    public void setParameters (String[] exps)
    {
        m_exps = exps;
    }

    @Override
    public Object importColumn (JaqyPreparedStatement stmt, int column, ParameterInfo paramInfo, Collection<Object> freeList, JaqyInterpreter interpreter) throws Exception
    {
        Object obj = getObject (column - 1, paramInfo, interpreter);
        JaqyHelper helper = stmt.getHelper ();
        if (obj == null)
        {
            helper.setCSVNull (stmt, column, paramInfo, interpreter);
        }
        else
        {
            helper.setCSVObject (stmt, column, paramInfo, obj, freeList, interpreter);
        }
        return obj;
    }

    private Object getObject (int index, ParameterInfo paramInfo, JaqyInterpreter interpreter) throws Exception
    {
        Object obj;
        if (m_exps == null)
        {
            obj = m_record.get (index);
        }
        else
        {
            // This has an error if there is no such column.
            obj = m_record.get (m_exps[index]);
            index = m_record.getSchema ().getField (m_exps[index]).pos ();
        }
        ColumnConverter converter = m_converters[index];
        if (converter != null)
            obj = converter.convert (obj, paramInfo);
        return AvroUtils.getDbObject (obj, paramInfo, m_conn.getHelper ());
    }
}
