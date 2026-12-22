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
package com.teradata.jaqy.resultset;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;

import com.teradata.jaqy.schema.FullColumnInfo;
import com.teradata.jaqy.utils.StringUtils;

/**
 * An array whose elements are in memory.  It does not need the database
 * connection.
 *
 * @author  Heng Yuan
 */
public class CachedArray implements Array
{
    private final int m_baseType;
    private final String m_baseTypeName;
    private final Object[] m_elements;

    public CachedArray (int baseType, String baseTypeName, Object[] elements)
    {
        m_baseType = baseType;
        m_baseTypeName = baseTypeName;
        m_elements = elements;
    }

    Object[] getElements ()
    {
        return m_elements;
    }

    private Object[] getElements (long index, int count) throws SQLException
    {
        Object[] elements = m_elements;
        if (index < 1 || count < 0 || index - 1 > elements.length)
            throw new SQLException ("Invalid array range.");
        int start = (int)(index - 1);
        int end = (int)Math.min ((long)start + count, elements.length);
        return Arrays.copyOfRange (elements, start, end);
    }

    @Override
    public String getBaseTypeName ()
    {
        return m_baseTypeName;
    }

    @Override
    public int getBaseType ()
    {
        return m_baseType;
    }

    @Override
    public Object getArray () throws SQLException
    {
        return m_elements.clone ();
    }

    @Override
    public Object getArray (Map<String, Class<?>> map) throws SQLException
    {
        throw new SQLFeatureNotSupportedException ();
    }

    @Override
    public Object getArray (long index, int count) throws SQLException
    {
        return getElements (index, count);
    }

    @Override
    public Object getArray (long index, int count, Map<String, Class<?>> map) throws SQLException
    {
        throw new SQLFeatureNotSupportedException ();
    }

    private static FullColumnInfo getColumn (String name, int type, String typeName)
    {
        FullColumnInfo info = new FullColumnInfo ();
        info.name = name;
        info.label = name;
        info.type = type;
        info.typeName = typeName;
        info.nullable = ResultSetMetaData.columnNullableUnknown;
        return info;
    }

    private ResultSet getResultSet (Object[] elements, long index)
    {
        ArrayList<Object[]> rows = new ArrayList<Object[]> (elements.length);
        for (Object element : elements)
            rows.add (new Object[]{ index++, element });
        FullColumnInfo[] columns = new FullColumnInfo[]
        {
            getColumn ("INDEX", Types.BIGINT, "BIGINT"),
            getColumn ("VALUE", m_baseType, m_baseTypeName)
        };
        return new InMemoryResultSet (rows, new InMemoryResultSetMetaData (columns), null);
    }

    @Override
    public ResultSet getResultSet () throws SQLException
    {
        return getResultSet (m_elements, 1);
    }

    @Override
    public ResultSet getResultSet (Map<String, Class<?>> map) throws SQLException
    {
        throw new SQLFeatureNotSupportedException ();
    }

    @Override
    public ResultSet getResultSet (long index, int count) throws SQLException
    {
        return getResultSet (getElements (index, count), index);
    }

    @Override
    public ResultSet getResultSet (long index, int count, Map<String, Class<?>> map) throws SQLException
    {
        throw new SQLFeatureNotSupportedException ();
    }

    /**
     * There is nothing to free, since the elements are only in memory.
     */
    @Override
    public void free () throws SQLException
    {
    }

    @Override
    public String toString ()
    {
        return "[" + toString (m_elements) + "]";
    }

    /**
     * Gets the text of a list of values, separated by commas.
     *
     * @param   values
     *          the values.
     * @return  the text.
     */
    public static String toString (Object[] values)
    {
        StringBuilder builder = new StringBuilder ();
        for (Object value : values)
        {
            if (builder.length () > 0)
                builder.append (", ");
            if (value instanceof byte[])
                builder.append (StringUtils.getHexString ((byte[])value));
            else
                builder.append (value);
        }
        return builder.toString ();
    }
}
