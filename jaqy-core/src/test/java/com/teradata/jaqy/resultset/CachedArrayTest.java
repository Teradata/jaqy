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

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author  Heng Yuan
 */
public class CachedArrayTest
{
    private CachedArray createArray ()
    {
        return new CachedArray (Types.VARCHAR, "VARCHAR", new Object[]{ "a", null, "c" });
    }

    @Test
    public void testGetArray () throws SQLException
    {
        CachedArray array = createArray ();
        Assert.assertEquals (Types.VARCHAR, array.getBaseType ());
        Assert.assertEquals ("VARCHAR", array.getBaseTypeName ());
        Assert.assertArrayEquals (new Object[]{ "a", null, "c" }, (Object[])array.getArray ());
        Assert.assertArrayEquals (new Object[]{ null, "c" }, (Object[])array.getArray (2, 2));
        Assert.assertArrayEquals (new Object[]{ "c" }, (Object[])array.getArray (3, 10));

        // changing the result does not change the array
        ((Object[])array.getArray ())[0] = "z";
        Assert.assertEquals ("[a, null, c]", array.toString ());

        // the elements are still there after free
        array.free ();
        Assert.assertArrayEquals (new Object[]{ "a", null, "c" }, (Object[])array.getArray ());
    }

    @Test
    public void testGetResultSet () throws SQLException
    {
        try (ResultSet rs = createArray ().getResultSet (2, 2))
        {
            Assert.assertTrue (rs.next ());
            Assert.assertEquals (2, ((Number)rs.getObject (1)).intValue ());
            Assert.assertNull (rs.getObject (2));
            Assert.assertTrue (rs.next ());
            Assert.assertEquals (3, ((Number)rs.getObject (1)).intValue ());
            Assert.assertEquals ("c", rs.getObject (2));
            Assert.assertFalse (rs.next ());
        }
    }

    @Test (expected = SQLException.class)
    public void testInvalidIndex () throws SQLException
    {
        createArray ().getArray (0, 1);
    }

    @Test
    public void testToString ()
    {
        CachedArray inner = new CachedArray (Types.INTEGER, "INTEGER", new Object[]{ 1, 2 });
        CachedArray array = new CachedArray (Types.ARRAY, "INTEGER ARRAY", new Object[]{ inner, null });
        Assert.assertEquals ("[[1, 2], null]", array.toString ());
        Assert.assertEquals ("[]", new CachedArray (Types.INTEGER, "INTEGER", new Object[0]).toString ());
        Assert.assertEquals ("dead, 1", CachedArray.toString (new Object[]{ new byte[]{ (byte)0xde, (byte)0xad }, 1 }));
    }
}
