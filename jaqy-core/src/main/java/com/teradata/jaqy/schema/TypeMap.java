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
package com.teradata.jaqy.schema;

import java.sql.Types;
import java.util.Map;

import com.teradata.jaqy.PropertyTable;
import com.teradata.jaqy.connection.JaqyDefaultResultSet;
import com.teradata.jaqy.utils.ResultSetUtils;
import com.teradata.jaqy.utils.TypesUtils;

/**
 * @author  Heng Yuan
 */
public class TypeMap
{
    private final static int[] STRING_CAST = { Types.CHAR, Types.VARCHAR, Types.LONGVARCHAR, Types.CLOB };
    private final static int[] NSTRING_CAST = { Types.NCHAR, Types.NVARCHAR, Types.LONGNVARCHAR, Types.NCLOB };
    private final static int[] BINARY_CAST = { Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB };
    /**
     * The DECIMAL size to assume if the driver does not give one.  It is the
     * limit of many databases, such as SQL Server and DuckDB.
     */
    final static int DEFAULT_DECIMAL_PRECISION = 38;

    private final static int[] NUMBER_CAST = { Types.BOOLEAN, Types.TINYINT, Types.SMALLINT, Types.INTEGER, Types.BIGINT, Types.DECIMAL, Types.NUMERIC, Types.FLOAT, Types.REAL, Types.DOUBLE };

    private final static int[] s_typeMapTableList =
    {
        Types.BIT,
        Types.BOOLEAN,

        // numeric types
        Types.TINYINT,
        Types.SMALLINT,
        Types.INTEGER,
        Types.BIGINT,
        Types.REAL,
        Types.FLOAT,
        Types.DOUBLE,
        Types.DECIMAL,
        Types.NUMERIC,

        // binary types
        Types.BINARY,
        Types.VARBINARY,
        Types.LONGVARBINARY,
        Types.BLOB,

        // character types
        Types.CHAR,
        Types.VARCHAR,
        Types.LONGVARCHAR,
        Types.CLOB,

        // unicode character types
        Types.NCHAR,
        Types.NVARCHAR,
        Types.LONGNVARCHAR,
        Types.NCLOB,

        // date time
        Types.DATE,
        Types.TIME,
        Types.TIME_WITH_TIMEZONE,
        Types.TIMESTAMP,
        Types.TIMESTAMP_WITH_TIMEZONE,

        // misc
        Types.DATALINK,
        Types.NULL,
        Types.ROWID,
        Types.SQLXML,

        // The following are not listed because they are usually
        // for multiple types
        // Types.ARRAY
        // Types.DISTINCT
        // Types.JAVA_OBJECT
        // Types.OTHER
        // Types.STRUCT
        // Types.REF,
        // Types.REF_CURSOR
    };

    private final Map<Integer, TypeInfo> m_map;

    public TypeMap (Map<Integer, TypeInfo> map)
    {
        m_map = map;
    }

    private TypeInfo getCast (int target, int precision, int[] castArray)
    {
        int index;
        // First, locate the target type location
        for (index = 0; index < castArray.length; ++index)
        {
            if (castArray[index] == target)
                break;
        }
        // Now for each subsequent cast, check if type info exists.
        TypeInfo bestCandidate = null;
        for (int i = index; i < castArray.length; ++i)
        {
            TypeInfo typeInfo = m_map.get (castArray[i]);
            if (typeInfo != null)
            {
                bestCandidate = typeInfo;
                // check if the candidate has enough precision
                if (typeInfo.maxPrecision != 0 &&
                    typeInfo.maxPrecision < precision)
                    continue;
                return typeInfo;
            }
        }
        if (bestCandidate != null)
            return bestCandidate;
        // Hmm, casting downward didn't find any, try upward.
        // Note that we are not trying to check the precision
        // this time.
        for (int i = index; i >= 0; --i)
        {
            TypeInfo typeInfo = m_map.get (castArray[i]);
            if (typeInfo != null)
            {
                return typeInfo;
            }
        }
        return null;
    }

    static int switchCharType (int type)
    {
        switch (type)
        {
            case Types.CHAR:
                return Types.NCHAR;
            case Types.VARCHAR:
                return Types.NVARCHAR;
            case Types.LONGVARCHAR:
                return Types.LONGNVARCHAR;
            case Types.CLOB:
                return Types.NCLOB;
            case Types.NCHAR:
                return Types.CHAR;
            case Types.NVARCHAR:
                return Types.VARCHAR;
            case Types.LONGNVARCHAR:
                return Types.LONGVARCHAR;
            case Types.NCLOB:
                return Types.CLOB;
        }
        return type;
    }

    public TypeInfo getType (int type, int precision, boolean exact)
    {
        TypeInfo typeInfo = m_map.get (type);
        if (exact || typeInfo != null)
            return typeInfo;

        switch (type)
        {
            case Types.BINARY:
            case Types.VARBINARY:
            case Types.LONGVARBINARY:
            case Types.BLOB:
                return getCast (type, precision, BINARY_CAST);
            case Types.CHAR:
            case Types.VARCHAR:
            case Types.LONGVARCHAR:
            case Types.CLOB:
            {
                typeInfo = getCast (type, precision, STRING_CAST);
                if (typeInfo == null)
                    typeInfo = getCast (switchCharType (type), precision, NSTRING_CAST);
                if (typeInfo != null)
                    m_map.put (type, typeInfo);
                return typeInfo;
            }
            case Types.NCHAR:
            case Types.NVARCHAR:
            case Types.LONGNVARCHAR:
            case Types.NCLOB:
            {
                typeInfo = getCast (type, precision, NSTRING_CAST);
                if (typeInfo == null)
                    typeInfo = getCast (switchCharType (type), precision, STRING_CAST);
                if (typeInfo != null)
                    m_map.put (type, typeInfo);
                return typeInfo;
            }
            case Types.BOOLEAN:
            case Types.TINYINT:
            case Types.SMALLINT:
            case Types.INTEGER:
            case Types.BIGINT:
            case Types.REAL:
            case Types.FLOAT:
            case Types.DOUBLE:
            case Types.DECIMAL:
            case Types.NUMERIC:
            {
                // for numeric types, we ignore the precision (set it to 0)
                return getCast (type, 0, NUMBER_CAST);
            }
        }
        return null;
    }

    /**
     * Sets the custom type map for a database.  It overrides the type info
     * obtained from database.
     *
     * @param   customMap
     *          sets the custom type map for a database.
     */
    public void setCustomMap (Map<Integer, TypeInfo> customMap)
    {
        synchronized (this)
        {
            m_map.putAll (customMap);
        }
    }

    /**
     * Given the type, precision, and scale, return the type name that matches
     * the need.
     *
     * @param   type
     *          See {@link Types}.
     * @param   precision
     *          the precision for the type.
     * @param   scale
     *          the scale for the type.
     * @param   exact
     *          if exact is false, the closest type (based on casting rule)
     *          is used.
     * @return  a type name.
     */
    public String getTypeName (int type, int precision, int scale, boolean exact)
    {
        TypeInfo typeInfo = getType (type, precision, exact);
        if (typeInfo == null)
            return null;
        if (typeInfo.type == Types.DECIMAL || typeInfo.type == Types.NUMERIC)
        {
            // Use DOUBLE if the DECIMAL of the database is too small.
            long maxPrecision = typeInfo.maxPrecision > 0 ? typeInfo.maxPrecision : DEFAULT_DECIMAL_PRECISION;
            if (precision > maxPrecision)
            {
                String doubleName = getTypeName (Types.DOUBLE, 0, 0, exact);
                if (doubleName != null)
                    return doubleName;
            }
        }
        if (typeInfo.typeFormat != null)
        {
            // A large object without a size, such as a CLOB from a file,
            // gets the largest size the type allows.
            if ((type == Types.CLOB || type == Types.NCLOB || type == Types.BLOB) &&
                typeInfo.maxPrecision > 0 &&
                precision > typeInfo.maxPrecision)
            {
                precision = (int)typeInfo.maxPrecision;
            }
            return typeInfo.typeFormat.format (new Object[]{ precision, scale });
        }

        String typeName = typeInfo.typeName;
        boolean varType = (typeInfo.maxPrecision > 0);

        switch (type)
        {
            case Types.VARCHAR:
            case Types.CHAR:
            case Types.NVARCHAR:
            case Types.NCHAR:
            case Types.BINARY:
            case Types.VARBINARY:
            case Types.CLOB:
            case Types.NCLOB:
            case Types.BLOB:
                /* Prevent the case of VARCHAR(0)
                 */
                if (precision == 0)
                {
                    precision = 1;
                }
                /* If the size is quite big, it may be the default size.
                 * In that case, just return the type name itself.
                 */
                if (varType &&
                    precision < 0x7fff0000)
                    return typeName + "(" + precision + ")";
                return typeName;
            case Types.DECIMAL:
            case Types.NUMERIC:
                return typeName + "(" + precision + "," + scale + ")";
            default:
                return typeName;
        }
    }

    Map<Integer, TypeInfo> getMap ()
    {
        return m_map;
    }

    /**
     * Check if a string refers to the same type as the other string.
     * <p>
     * For example, the following two are the same type.
     * VARCHAR CHARACTER SET LATIN vs VARCHAR(1000) CHARACTER SET LATIN
     * <p>
     * Likewise, VARCHAR(1000) CHARACTER SET LATIN is the same as VARCHAR.
     * <p>
     * The purpose of this function is to detect if a name obtained from
     * TypeMap matches the name obtained from ResultSetMetaData.
     *
     * @param   src
     *          src type string
     * @param   sub
     *          the string to check.  It needs to be a sub common string
     *          of src.
     * @return  true if sub is a substring of src.
     */
    public static boolean isSameType (String src, String sub)
    {
        if (src.length () < sub.length ())
            return false;
        if (src.length () == sub.length ())
            return src.equalsIgnoreCase (sub);

        src = src.toLowerCase ();
        sub = sub.toLowerCase ();

        // check the simple case where sub is a substring of src.
        if (src.indexOf (sub) >= 0)
            return true;

        // we now have to deal with more complicated cases such as
        // VARCHAR CHARACTER SET LATIN vs VARCHAR(1000) CHARACTER SET LATIN
        // we make a major assumption that at least beginning part of
        // src and sub are the same.
        int i;
        for (i = 0; i < sub.length (); ++i)
        {
            if (src.charAt (i) != sub.charAt (i))
                break;
        }
        if (i == 0)
            return false;
        return src.substring (i).indexOf (sub.substring (i)) >= 0;
    }

    private static void addTypeMapTableEntry (PropertyTable pt, Map<Integer, TypeInfo> map, int type)
    {
        String jdbcTypeName = TypesUtils.getTypeName (type);
        TypeInfo typeInfo = map.get (type);
        String sqlTypeName = "";
        String maxPrecision = "";
        if (typeInfo != null)
        {
            sqlTypeName = typeInfo.typeName;
            if (sqlTypeName.indexOf ('{') >= 0)
            {
                maxPrecision = Long.toString (typeInfo.maxPrecision);
            }
        }
        pt.addRow (new String[] { jdbcTypeName, sqlTypeName, maxPrecision });
    }

    public static JaqyDefaultResultSet getTypeMapTable (TypeMap typeMap)
    {
        PropertyTable pt = new PropertyTable (new String[]{ "JDBC Type", "SQL Type", "Max Precision" });
        Map<Integer, TypeInfo> map = typeMap.getMap ();
        for (int i = 0; i < s_typeMapTableList.length; ++i)
        {
            addTypeMapTableEntry (pt, map, s_typeMapTableList[i]);
        }

        return ResultSetUtils.getResultSet (pt);
    }
}
