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

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

import org.apache.avro.Schema;
import org.apache.avro.file.DataFileReader;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;

import com.teradata.jaqy.JaqyException;
import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.connection.JaqyConnection;
import com.teradata.jaqy.connection.JaqyPreparedStatement;
import com.teradata.jaqy.interfaces.JaqyHelper;
import com.teradata.jaqy.interfaces.JaqyImporter;
import com.teradata.jaqy.interfaces.Path;
import com.teradata.jaqy.path.FilePath;
import com.teradata.jaqy.schema.ParameterInfo;
import com.teradata.jaqy.schema.SchemaInfo;
import com.teradata.jaqy.utils.AvroCodec;
import com.teradata.jaqy.utils.AvroUtils;
import com.teradata.jaqy.utils.ColumnConverter;

/**
 * @author Heng Yuan
 */
public class AvroImporter implements JaqyImporter
{
    /**
     * The AVRO library stops at a block that is not complete, as if it is the
     * end of the file.
     */
    private static class RecordIterator implements Iterator<GenericRecord>
    {
        private final DataFileReader<GenericRecord> m_reader;
        private final long m_length;

        RecordIterator (DataFileReader<GenericRecord> reader, long length)
        {
            m_reader = reader;
            m_length = length;
        }

        @Override
        public boolean hasNext ()
        {
            if (m_reader.hasNext ())
                return true;
            // This is the end of the last complete block.
            if (m_reader.previousSync () != m_length)
                throw new JaqyException ("The AVRO file is truncated.");
            return false;
        }

        @Override
        public GenericRecord next ()
        {
            return m_reader.next ();
        }
    }

    private final Path m_file;
    private final JaqyConnection m_conn;
    private DataFileReader<GenericRecord> m_dataFileReader;
    private boolean m_end;
    private Iterator<GenericRecord> m_iter;
    private GenericRecord m_record;
    private String[] m_exps;
    private ColumnConverter[] m_converters;

    public AvroImporter (JaqyConnection conn, Path file) throws IOException
    {
        m_conn = conn;
        m_file = file;
        AvroCodec.register ();
        openFile (file);
    }

    private void openFile (Path file) throws IOException
    {
        DatumReader<GenericRecord> reader = new GenericDatumReader<GenericRecord> ();
        if (!(file instanceof FilePath))
        {
            throw new IOException (getName () + " only supports file path.");
        }
        AvroInputStream is = new AvroInputStream ((FileInputStream)file.getInputStream ());
        m_dataFileReader = new DataFileReader<GenericRecord> (is, reader);
        m_iter = new RecordIterator (m_dataFileReader, is.length ());

        List<Schema.Field> fields = m_dataFileReader.getSchema ().getFields ();
        m_converters = new ColumnConverter[fields.size ()];
        for (int i = 0; i < m_converters.length; ++i)
            m_converters[i] = ColumnConverter.getConverter (fields.get (i).schema ());
    }

    @Override
    public void close () throws IOException
    {
        m_dataFileReader.close ();
    }

    @Override
    public String getName ()
    {
        return "avro";
    }

    @Override
    public SchemaInfo getSchema () throws IOException
    {
        SchemaInfo schema = AvroUtils.getSchema (m_dataFileReader.getSchema (), m_iter, m_converters);
        m_dataFileReader.close ();
        openFile (m_file);
        return schema;
    }

    @Override
    public boolean next () throws Exception
    {
        if (m_end)
            return false;
        if (m_iter.hasNext ())
        {
            m_record = m_iter.next ();
            return true;
        }
        m_end = true;
        m_dataFileReader.close ();
        return false;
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
