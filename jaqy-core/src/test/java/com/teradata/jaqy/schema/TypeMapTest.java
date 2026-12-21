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
import java.text.MessageFormat;
import java.util.HashMap;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author  Heng Yuan
 */
public class TypeMapTest
{
    @Test
    public void switchCharTypeTest ()
    {
        Assert.assertEquals (Types.CHAR, TypeMap.switchCharType (Types.NCHAR));
        Assert.assertEquals (Types.NCHAR, TypeMap.switchCharType (Types.CHAR));

        Assert.assertEquals (Types.VARCHAR, TypeMap.switchCharType (Types.NVARCHAR));
        Assert.assertEquals (Types.NVARCHAR, TypeMap.switchCharType (Types.VARCHAR));

        Assert.assertEquals (Types.LONGVARCHAR, TypeMap.switchCharType (Types.LONGNVARCHAR));
        Assert.assertEquals (Types.LONGNVARCHAR, TypeMap.switchCharType (Types.LONGVARCHAR));

        Assert.assertEquals (Types.CLOB, TypeMap.switchCharType (Types.NCLOB));
        Assert.assertEquals (Types.NCLOB, TypeMap.switchCharType (Types.CLOB));

        Assert.assertEquals (Types.BLOB, TypeMap.switchCharType (Types.BLOB));
    }

    @Test
    public void isSameTypeTest ()
    {
        Assert.assertTrue (TypeMap.isSameType ("CHAR", "char"));

        Assert.assertFalse (TypeMap.isSameType ("CHAR", "VARCHAR"));
        Assert.assertTrue (TypeMap.isSameType ("VARCHAR", "CHAR"));

        Assert.assertTrue (TypeMap.isSameType ("VARCHAR(100)", "VARCHAR"));
        Assert.assertTrue (TypeMap.isSameType ("VARCHAR(100) CHARACTER SET LATIN", "VARCHAR"));
        Assert.assertTrue (TypeMap.isSameType ("VARCHAR(100) CHARACTER SET LATIN", "VARCHAR CHARACTER SET LATIN"));
        Assert.assertTrue (TypeMap.isSameType ("CHAR(100) FOR BIT DATA", "CHAR() FOR BIT DATA"));
    }

    private static TypeInfo getTypeInfo (int type, String name, long maxPrecision)
    {
        TypeInfo info = new TypeInfo ();
        info.type = type;
        info.typeName = name;
        info.maxPrecision = maxPrecision;
        if (name.indexOf ('{') >= 0)
            info.typeFormat = new MessageFormat (name);
        return info;
    }

    @Test
    public void lobSizeTest ()
    {
        HashMap<Integer, TypeInfo> map = new HashMap<Integer, TypeInfo> ();
        map.put (Types.VARCHAR, getTypeInfo (Types.VARCHAR, "VARCHAR({0,number,#})", 64000));
        map.put (Types.CLOB, getTypeInfo (Types.CLOB, "CLOB({0,number,#})", 2097088000));
        map.put (Types.BLOB, getTypeInfo (Types.BLOB, "varbinary(max)", 0));
        TypeMap typeMap = new TypeMap (map);

        // A large object without a size gets the largest size.
        Assert.assertEquals ("CLOB(2097088000)", typeMap.getTypeName (Types.CLOB, Integer.MAX_VALUE, 0, false));
        Assert.assertEquals ("CLOB(100)", typeMap.getTypeName (Types.CLOB, 100, 0, false));
        Assert.assertEquals ("varbinary(max)", typeMap.getTypeName (Types.BLOB, Integer.MAX_VALUE, 0, false));
        // Other types keep their sizes.
        Assert.assertEquals ("VARCHAR(70000)", typeMap.getTypeName (Types.VARCHAR, 70000, 0, false));
    }

    @Test
    public void decimalSizeTest ()
    {
        HashMap<Integer, TypeInfo> map = new HashMap<Integer, TypeInfo> ();
        map.put (Types.DECIMAL, getTypeInfo (Types.DECIMAL, "DECIMAL", 38));
        map.put (Types.DOUBLE, getTypeInfo (Types.DOUBLE, "DOUBLE", 0));
        TypeMap typeMap = new TypeMap (map);
        Assert.assertEquals ("DECIMAL(38,0)", typeMap.getTypeName (Types.DECIMAL, 38, 0, false));
        Assert.assertEquals ("DECIMAL(20,2)", typeMap.getTypeName (Types.DECIMAL, 20, 2, false));
        // Too large for the DECIMAL of the database.
        Assert.assertEquals ("DOUBLE", typeMap.getTypeName (Types.DECIMAL, 39, 0, false));

        // A driver that does not give the size.
        map.put (Types.DECIMAL, getTypeInfo (Types.DECIMAL, "DECIMAL", 0));
        Assert.assertEquals ("DECIMAL(38,0)", typeMap.getTypeName (Types.DECIMAL, 38, 0, false));
        Assert.assertEquals ("DOUBLE", typeMap.getTypeName (Types.DECIMAL, 39, 0, false));

        // A database that allows more.
        map.put (Types.DECIMAL, getTypeInfo (Types.DECIMAL, "NUMERIC", 1000));
        Assert.assertEquals ("NUMERIC(70,0)", typeMap.getTypeName (Types.DECIMAL, 70, 0, false));
    }
}
