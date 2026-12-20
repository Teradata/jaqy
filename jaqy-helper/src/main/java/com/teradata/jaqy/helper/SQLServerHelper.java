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
package com.teradata.jaqy.helper;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.SQLException;
import java.sql.Types;

import com.teradata.jaqy.Globals;
import com.teradata.jaqy.connection.JaqyConnection;
import com.teradata.jaqy.connection.JdbcFeatures;
import com.teradata.jaqy.interfaces.JaqyResultSet;
import com.teradata.jaqy.schema.BasicColumnInfo;
import com.teradata.jaqy.schema.FullColumnInfo;
import com.teradata.jaqy.schema.ParameterInfo;
import com.teradata.jaqy.typehandler.TypeHandler;
import com.teradata.jaqy.typehandler.TypeHandlerRegistry;
import com.teradata.jaqy.utils.StringUtils;

/**
 * @author  Heng Yuan
 */
class SQLServerHelper extends DefaultHelper
{
    /** The size of the header before the values of a vector. */
    private final static int VECTOR_HEADER = 8;
    /** The position of the element type in the header. */
    private final static int VECTOR_TYPE = 4;
    private final static int VECTOR_FLOAT32 = 0;

    public SQLServerHelper (JdbcFeatures features, JaqyConnection conn, Globals globals)
    {
        super (features, conn, globals);
    }

    private static boolean isVector (String typeName)
    {
        return "vector".equals (typeName);
    }

    /**
     * The JDBC driver returns a vector in its binary format, and cannot
     * convert it to a string.  Convert it to the format that SQL Server
     * uses, such as [1.0, 2.0].  Other element types are in hex.
     */
    private static String getVector (byte[] bytes)
    {
        if (bytes.length < VECTOR_HEADER ||
            bytes[VECTOR_TYPE] != VECTOR_FLOAT32)
            return StringUtils.getHexString (bytes);
        ByteBuffer buffer = ByteBuffer.wrap (bytes).order (ByteOrder.LITTLE_ENDIAN);
        buffer.position (VECTOR_HEADER);
        StringBuilder builder = new StringBuilder ("[");
        while (buffer.remaining () >= Float.BYTES)
        {
            if (builder.length () > 1)
                builder.append (", ");
            builder.append (buffer.getFloat ());
        }
        return builder.append (']').toString ();
    }

    @Override
    public Object getObject (JaqyResultSet rs, int index) throws SQLException
    {
        Object o = super.getObject (rs, index);
        if (o instanceof byte[] &&
            isVector (rs.getMetaData ().getColumnTypeName (index)))
            return getVector ((byte[])o);
        return o;
    }

    @Override
    public TypeHandler getTypeHandler (JaqyResultSet rs, int column) throws SQLException
    {
        if (isVector (rs.getMetaData ().getColumnTypeName (column)))
            return TypeHandlerRegistry.getTypeHandler (Types.OTHER);
        return super.getTypeHandler (rs, column);
    }

    @Override
    public String getTypeName (BasicColumnInfo columnInfo, boolean forImport) throws SQLException
    {
        if (isVector (columnInfo.typeName))
            return columnInfo.typeName + "(" + columnInfo.precision + ")";
        return super.getTypeName (columnInfo, forImport);
    }

    @Override
    public void fixParameterInfo (ParameterInfo info)
    {
        if (isVector (info.typeName))
        {
            info.type = Types.VARCHAR;
            info.className = "java.lang.String";
        }
        else
        {
            super.fixParameterInfo (info);
        }
    }

    @Override
    public void fixColumnInfo (FullColumnInfo info)
    {
        if (isVector (info.typeName))
        {
            info.type = Types.VARCHAR;
            info.className = "java.lang.String";
        }
        else
        {
            super.fixColumnInfo (info);
        }
    }
}
