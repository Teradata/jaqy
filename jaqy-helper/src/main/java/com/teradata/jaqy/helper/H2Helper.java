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

import java.nio.charset.StandardCharsets;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Collection;

import com.teradata.jaqy.Globals;
import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.connection.JaqyConnection;
import com.teradata.jaqy.connection.JaqyPreparedStatement;
import com.teradata.jaqy.connection.JdbcFeatures;
import com.teradata.jaqy.interfaces.JaqyResultSet;
import com.teradata.jaqy.resultset.CachedArray;
import com.teradata.jaqy.resultset.TextTime;
import com.teradata.jaqy.schema.BasicColumnInfo;
import com.teradata.jaqy.schema.FullColumnInfo;
import com.teradata.jaqy.schema.ParameterInfo;
import com.teradata.jaqy.typehandler.StringTypeHandler;
import com.teradata.jaqy.typehandler.TypeHandler;
import com.teradata.jaqy.typehandler.TypeHandlerRegistry;

/**
 * @author  Heng Yuan
 */
class H2Helper extends ArrayHelper
{
    private final static String ARRAY_SUFFIX = " ARRAY";
    private final static int UUID_LENGTH = 36;
    /** The size of VARCHAR and VARBINARY if it is not specified. */
    private final static int MAX_LENGTH = 1048576;

    public H2Helper (JdbcFeatures features, JaqyConnection conn, Globals globals)
    {
        super (features, conn, globals);
    }

    private static boolean isUUID (String typeName)
    {
        return "UUID".equals (typeName);
    }

    private static boolean isGeometry (String typeName)
    {
        return typeName != null &&
               typeName.startsWith ("GEOMETRY") &&
               !typeName.endsWith (ARRAY_SUFFIX);
    }

    private static boolean isRow (String typeName)
    {
        return typeName != null && typeName.startsWith ("ROW(");
    }

    @Override
    protected String getElementTypeName (String typeName)
    {
        if (typeName == null || !typeName.endsWith (ARRAY_SUFFIX))
            return null;
        return typeName.substring (0, typeName.length () - ARRAY_SUFFIX.length ());
    }

    @Override
    protected int getElementType (String typeName)
    {
        if (typeName.startsWith ("NUMERIC") || typeName.startsWith ("DECFLOAT"))
            return Types.NUMERIC;
        if (typeName.startsWith ("BINARY"))
            return typeName.endsWith (ARRAY_SUFFIX) ? Types.VARCHAR : Types.VARBINARY;
        switch (typeName)
        {
            case "BOOLEAN":
                return Types.BOOLEAN;
            case "TINYINT":
            case "SMALLINT":
            case "INTEGER":
                return Types.INTEGER;
            case "BIGINT":
                return Types.BIGINT;
            case "REAL":
                return Types.REAL;
            case "DOUBLE PRECISION":
                return Types.DOUBLE;
            default:
                return Types.VARCHAR;
        }
    }

    /**
     * H2 returns a row value as a ResultSet that has a single row.
     */
    private Object convertRow (ResultSet rs) throws SQLException
    {
        try
        {
            Object[] values = new Object[rs.getMetaData ().getColumnCount ()];
            rs.next ();
            for (int i = 0; i < values.length; ++i)
            {
                Object o = TextTime.convert (rs.getObject (i + 1), rs, i + 1);
                if (o != null)
                    values[i] = convertElement (o);
            }
            return "ROW (" + CachedArray.toString (values) + ")";
        }
        finally
        {
            rs.close ();
        }
    }

    @Override
    protected Object convertElement (Object o) throws SQLException
    {
        if (o instanceof ResultSet)
            return convertRow ((ResultSet)o);
        return super.convertElement (o);
    }

    @Override
    public Object getObject (JaqyResultSet rs, int index) throws SQLException
    {
        // H2 returns a JTS object if JTS is in the class path, such as with
        // the avro plugin, and its string does not have the SRID.
        if (isGeometry (rs.getMetaData ().getColumnTypeName (index)))
            return rs.getString (index);
        Object o = super.getObject (rs, index);
        if (o instanceof ResultSet)
            return convertRow ((ResultSet)o);
        if (o instanceof byte[] &&
            rs.getMetaData ().isJson (index))
            return new String ((byte[])o, StandardCharsets.UTF_8);
        if (o instanceof java.util.UUID)
            return o.toString ();
        return o;
    }

    @Override
    public TypeHandler getTypeHandler (JaqyResultSet rs, int column) throws SQLException
    {
        // The JDBC type of UUID is BINARY.
        if (isUUID (rs.getMetaData ().getColumnTypeName (column)))
            return StringTypeHandler.getInstance ();
        switch (rs.getMetaData ().getColumnType (column))
        {
            // H2 cannot convert JAVA_OBJECT to a string, and its string of
            // an array is wrong for binary elements.
            case Types.ARRAY:
            case Types.JAVA_OBJECT:
                return TypeHandlerRegistry.getTypeHandler (Types.OTHER);
            default:
                return super.getTypeHandler (rs, column);
        }
    }

    @Override
    public void fixParameterInfo (ParameterInfo info)
    {
        if (isUUID (info.typeName))
        {
            info.type = Types.CHAR;
            info.className = "java.lang.String";
        }
        else
        {
            super.fixParameterInfo (info);
        }
    }

    /**
     * H2 makes a JSON string from a string, and only parses the JSON text in
     * bytes.
     */
    private static Object getJsonText (ParameterInfo paramInfo, Object o)
    {
        if (o instanceof CharSequence &&
            "JSON".equals (paramInfo.typeName))
            return o.toString ().getBytes (StandardCharsets.UTF_8);
        return o;
    }

    @Override
    public void setObject (JaqyPreparedStatement stmt, int columnIndex, ParameterInfo paramInfo, Object o, Collection<Object> freeList, JaqyInterpreter interpreter) throws Exception
    {
        super.setObject (stmt, columnIndex, paramInfo, getJsonText (paramInfo, o), freeList, interpreter);
    }

    @Override
    public void setCSVObject (JaqyPreparedStatement stmt, int columnIndex, ParameterInfo paramInfo, Object o, Collection<Object> freeList, JaqyInterpreter interpreter) throws Exception
    {
        super.setCSVObject (stmt, columnIndex, paramInfo, getJsonText (paramInfo, o), freeList, interpreter);
    }

    @Override
    public Array createArrayOf (ParameterInfo paramInfo, Object[] elements) throws SQLException
    {
        return getConnection ().createArrayOf (getElementTypeName (paramInfo.typeName), elements);
    }

    @Override
    public String getTypeName (BasicColumnInfo columnInfo, boolean forImport) throws SQLException
    {
        if (columnInfo.typeName != null)
        {
            switch (columnInfo.typeName)
            {
                case "UUID":
                    return columnInfo.typeName;
                case "DECFLOAT":
                    return columnInfo.typeName + "(" + columnInfo.precision + ")";
                case "CHARACTER VARYING":
                case "BINARY VARYING":
                    if (columnInfo.precision >= MAX_LENGTH)
                        return columnInfo.typeName;
                    return columnInfo.typeName + "(" + columnInfo.precision + ")";
            }
        }
        return super.getTypeName (columnInfo, forImport);
    }

    @Override
    public void fixColumnInfo (FullColumnInfo info)
    {
        if (isUUID (info.typeName))
        {
            info.type = Types.CHAR;
            info.className = "java.lang.String";
            info.precision = UUID_LENGTH;
            info.displaySize = UUID_LENGTH;
        }
        else if (isRow (info.typeName))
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
