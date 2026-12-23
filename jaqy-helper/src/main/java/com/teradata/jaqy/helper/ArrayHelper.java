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
import java.sql.Blob;
import java.sql.Clob;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Types;
import java.util.UUID;

import com.teradata.jaqy.Globals;
import com.teradata.jaqy.connection.JaqyConnection;
import com.teradata.jaqy.connection.JdbcFeatures;
import com.teradata.jaqy.interfaces.JaqyResultSet;
import com.teradata.jaqy.resultset.CachedArray;
import com.teradata.jaqy.resultset.TextTime;
import com.teradata.jaqy.schema.FullColumnInfo;

/**
 * The common code for databases where an array can have any type of elements,
 * including other arrays and structured types.
 *
 * @author  Heng Yuan
 */
abstract class ArrayHelper extends DefaultHelper
{
    protected ArrayHelper (JdbcFeatures features, JaqyConnection conn, Globals globals)
    {
        super (features, conn, globals);
    }

    /**
     * Gets the type name of the elements.
     *
     * @param   typeName
     *          the type name of an array.
     * @return  the type name of the elements.  null if it is not an array.
     */
    protected abstract String getElementTypeName (String typeName);

    /**
     * Gets the type of the elements from the type name.
     *
     * @param   typeName
     *          the type name.
     * @return  See {@link Types}.  Types.VARCHAR is used for the ones that
     *          are written as strings.
     */
    protected abstract int getElementType (String typeName);

    /**
     * Converts an array element, or a field of a structured type, to an
     * object that does not depend on the JDBC driver.
     *
     * @param   o
     *          the object, which is not null.
     * @return  the converted object
     * @throws  SQLException
     *          in case of error.
     */
    protected Object convertElement (Object o) throws SQLException
    {
        if (o instanceof Array)
        {
            return convertArray ((Array)o);
        }
        if (o instanceof Blob)
        {
            Blob blob = (Blob)o;
            return blob.getBytes (1, (int)blob.length ());
        }
        if (o instanceof Clob)
        {
            Clob clob = (Clob)o;
            return clob.getSubString (1, (int)clob.length ());
        }
        if (o instanceof UUID)
        {
            return o.toString ();
        }
        return o;
    }

    /**
     * Time does not have the fraction of a second, so get the text.
     */
    private static void setTimeText (Array array, Object[] elements) throws SQLException
    {
        boolean hasTime = false;
        for (Object element : elements)
            hasTime |= element instanceof Time;
        if (!hasTime)
            return;
        try (ResultSet rs = array.getResultSet ())
        {
            for (int i = 0; i < elements.length && rs.next (); ++i)
                elements[i] = TextTime.convert (elements[i], rs, 2);
        }
    }

    protected CachedArray convertArray (Array array) throws SQLException
    {
        Object[] src = (Object[])array.getArray ();
        Object[] elements = new Object[src.length];
        for (int i = 0; i < src.length; ++i)
        {
            if (src[i] != null)
                elements[i] = convertElement (src[i]);
        }
        setTimeText (array, elements);
        CachedArray newArray = new CachedArray (array.getBaseType (), array.getBaseTypeName (), elements);
        array.free ();
        return newArray;
    }

    @Override
    public Object getObject (JaqyResultSet rs, int index) throws SQLException
    {
        Object o = super.getObject (rs, index);
        if (o instanceof Array)
            return convertArray ((Array)o);
        return o;
    }

    @Override
    public void fixColumnInfo (FullColumnInfo info)
    {
        String elementTypeName = null;
        if (info.type == Types.ARRAY)
            elementTypeName = getElementTypeName (info.typeName);

        if (elementTypeName != null)
            info.children = createElementType (getElementType (elementTypeName), elementTypeName);
        else
            super.fixColumnInfo (info);
    }
}
