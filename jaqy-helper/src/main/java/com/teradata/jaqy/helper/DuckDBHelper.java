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

import java.sql.Array;
import java.sql.SQLException;
import java.sql.Struct;
import java.sql.Types;

import com.teradata.jaqy.Globals;
import com.teradata.jaqy.connection.JaqyConnection;
import com.teradata.jaqy.connection.JdbcFeatures;
import com.teradata.jaqy.interfaces.JaqyResultSet;
import com.teradata.jaqy.schema.BasicColumnInfo;
import com.teradata.jaqy.schema.FullColumnInfo;
import com.teradata.jaqy.schema.ParameterInfo;

/**
 * @author  Heng Yuan
 */
class DuckDBHelper extends ArrayHelper
{
    public DuckDBHelper (JdbcFeatures features, JaqyConnection conn, Globals globals)
    {
        super (features, conn, globals);
    }

    /**
     * The type is either a list, such as INTEGER[], or an array, such as
     * INTEGER[3].
     */
    @Override
    protected String getElementTypeName (String typeName)
    {
        if (typeName == null || !typeName.endsWith ("]"))
            return null;
        return typeName.substring (0, typeName.lastIndexOf ('['));
    }

    @Override
    protected int getElementType (String typeName)
    {
        if (typeName.startsWith ("DECIMAL(") && typeName.endsWith (")"))
            return Types.DECIMAL;
        switch (typeName)
        {
            case "BOOLEAN":
                return Types.BOOLEAN;
            case "TINYINT":
            case "SMALLINT":
            case "INTEGER":
            case "UTINYINT":
            case "USMALLINT":
                return Types.INTEGER;
            case "BIGINT":
            case "UINTEGER":
                return Types.BIGINT;
            case "FLOAT":
                return Types.REAL;
            case "DOUBLE":
                return Types.DOUBLE;
            case "BLOB":
            case "GEOMETRY":
                return Types.VARBINARY;
            default:
                return Types.VARCHAR;
        }
    }

    @Override
    protected Object convertElement (Object o) throws SQLException
    {
        if (o instanceof Struct)
            return o.toString ();
        return super.convertElement (o);
    }

    @Override
    public Object getObject (JaqyResultSet rs, int index) throws SQLException
    {
        Object o = super.getObject (rs, index);
        // Unlike the string from the object, DuckDB can convert the string
        // from the result back to the structured type.
        if (o instanceof Struct)
            return rs.getString (index);
        return o;
    }

    @Override
    public Array createArrayOf (ParameterInfo paramInfo, Object[] elements) throws SQLException
    {
        return getConnection ().createArrayOf (getElementTypeName (paramInfo.typeName), elements);
    }

    @Override
    public String getTypeName (BasicColumnInfo columnInfo, boolean forImport) throws SQLException
    {
        // The name is complete, such as DECIMAL(10,2).
        if (columnInfo.typeName != null)
            return columnInfo.typeName;
        return super.getTypeName (columnInfo, forImport);
    }

    /**
     * Structured types are written and read as strings.
     */
    @Override
    public void fixParameterInfo (ParameterInfo info)
    {
        if (info.type == Types.STRUCT)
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
        // BIT is a string of any number of bits, not a boolean.
        if (info.type == Types.STRUCT ||
            info.type == Types.BIT)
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
