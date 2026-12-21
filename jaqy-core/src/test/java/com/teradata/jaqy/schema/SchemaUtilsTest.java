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

import java.math.BigDecimal;
import java.sql.Types;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author  Heng Yuan
 */
public class SchemaUtilsTest
{
    @Test
    public void getQuotedIdentifierTest ()
    {
        Assert.assertEquals ("abc", SchemaUtils.getQuotedIdentifier ("abc", " "));
        Assert.assertEquals ("abc", SchemaUtils.getQuotedIdentifier ("abc", null));
        Assert.assertEquals ("abc", SchemaUtils.getQuotedIdentifier ("abc", ""));

        Assert.assertEquals ("\"abc\"", SchemaUtils.getQuotedIdentifier ("abc", "\""));

        Assert.assertEquals ("\"a\"\"b\"", SchemaUtils.getQuotedIdentifier ("a\"b", "\""));
        Assert.assertEquals ("\"\"\"ab\"\"\"", SchemaUtils.getQuotedIdentifier ("\"ab\"", "\""));
        Assert.assertEquals ("\"\"\"\"", SchemaUtils.getQuotedIdentifier ("\"", "\""));
    }

    private static FullColumnInfo getType (String min, String max)
    {
        FullColumnInfo columnInfo = new FullColumnInfo ();
        SchemaUtils.setWholeNumberType (columnInfo, new BigDecimal (min), new BigDecimal (max));
        return columnInfo;
    }

    @Test
    public void setWholeNumberTypeTest ()
    {
        Assert.assertEquals (Types.INTEGER, getType ("-2147483648", "2147483647").type);
        Assert.assertEquals (Types.BIGINT, getType ("-2147483649", "0").type);
        Assert.assertEquals (Types.BIGINT, getType ("0", "2147483648").type);
        Assert.assertEquals (Types.BIGINT, getType ("-9223372036854775808", "9223372036854775807").type);

        FullColumnInfo columnInfo = getType ("0", "9223372036854775808");
        Assert.assertEquals (Types.DECIMAL, columnInfo.type);
        Assert.assertEquals (19, columnInfo.precision);
        Assert.assertEquals (0, columnInfo.scale);

        // The precision is from the larger of the two.
        columnInfo = getType ("-12345678901234567890123", "1");
        Assert.assertEquals (Types.DECIMAL, columnInfo.type);
        Assert.assertEquals (23, columnInfo.precision);

        // A negative scale, such as 1E+30.
        columnInfo = getType ("0", "1E+30");
        Assert.assertEquals (Types.DECIMAL, columnInfo.type);
        Assert.assertEquals (31, columnInfo.precision);
    }
}
