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
package com.teradata.jaqy.utils;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.sql.Types;

import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.parquet.schema.LogicalTypeAnnotation;
import org.apache.parquet.schema.LogicalTypeAnnotation.TimeUnit;
import org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName;
import org.junit.Assert;
import org.junit.Test;

import com.teradata.jaqy.schema.ParameterInfo;

/**
 * @author  Heng Yuan
 */
public class ColumnConverterTest
{
    private static ParameterInfo getParam (int type, String typeName)
    {
        ParameterInfo info = new ParameterInfo ();
        info.type = type;
        info.typeName = typeName;
        return info;
    }

    private static final ParameterInfo TEXT = getParam (Types.TIMESTAMP, "timestamp");

    private static Schema getSchema (String type, String logicalType)
    {
        return new Schema.Parser ().parse ("[\"null\",{\"type\":\"" + type + "\",\"logicalType\":\"" + logicalType + "\"}]");
    }

    private static Object convert (String type, String logicalType, Object value)
    {
        return ColumnConverter.getConverter (getSchema (type, logicalType)).convert (value, TEXT);
    }

    @Test
    public void avroTimeTest ()
    {
        Assert.assertEquals ("2001-02-03", convert ("int", "date", 11356));
        Assert.assertEquals ("1899-12-31", convert ("int", "date", -25568));
        Assert.assertEquals ("12:34:56.789", convert ("int", "time-millis", 45296789));
        Assert.assertEquals ("00:00:00", convert ("int", "time-millis", 0));
        Assert.assertEquals ("24:00:00", convert ("int", "time-millis", 86400000));
        Assert.assertEquals ("23:59:59.999999", convert ("long", "time-micros", 86399999999L));
        Assert.assertEquals ("1969-12-31 23:59:59.999", convert ("long", "timestamp-millis", -1L));
        Assert.assertEquals ("1970-01-01 00:00:00.000001", convert ("long", "timestamp-micros", 1L));
        Assert.assertEquals ("1969-12-31 23:59:59.999999999", convert ("long", "timestamp-nanos", -1L));
        Assert.assertEquals ("1970-01-01 00:00:01", convert ("long", "local-timestamp-millis", 1000L));
        Assert.assertEquals ("1970-01-01 00:00:01", convert ("long", "local-timestamp-micros", 1000000L));
        Assert.assertNull (convert ("int", "date", null));
    }

    @Test
    public void timeZoneTest ()
    {
        ParameterInfo[] params = { getParam (Types.TIMESTAMP_WITH_TIMEZONE, null), getParam (Types.TIMESTAMP, "timestamptz"), getParam (Types.OTHER, "TIMESTAMP WITH TIME ZONE") };
        for (ParameterInfo param : params)
        {
            Assert.assertEquals ("1970-01-01 00:00:00+00:00", ColumnConverter.getConverter (getSchema ("long", "timestamp-millis")).convert (0L, param));
            Assert.assertEquals ("1970-01-01 00:00:00", ColumnConverter.getConverter (getSchema ("long", "local-timestamp-millis")).convert (0L, param));
        }
        // A number column gets the number.
        Assert.assertEquals (5L, ColumnConverter.getConverter (getSchema ("long", "timestamp-millis")).convert (5L, getParam (Types.BIGINT, "BIGINT")));
    }

    @Test
    public void avroDecimalTest ()
    {
        Schema schema = new Schema.Parser ().parse ("{\"type\":\"bytes\",\"logicalType\":\"decimal\",\"precision\":9,\"scale\":2}");
        ColumnConverter converter = ColumnConverter.getConverter (schema);
        Assert.assertEquals (Types.DECIMAL, converter.getType ());
        Assert.assertEquals (9, converter.getPrecision ());
        Assert.assertEquals (2, converter.getScale ());
        ByteBuffer bytes = ByteBuffer.wrap (BigInteger.valueOf (-12345).toByteArray ());
        // The same value can be used twice.
        Assert.assertEquals (new BigDecimal ("-123.45"), converter.convert (bytes, TEXT));
        Assert.assertEquals (new BigDecimal ("-123.45"), converter.convert (bytes, TEXT));

        schema = new Schema.Parser ().parse ("{\"type\":\"fixed\",\"name\":\"d\",\"size\":4,\"logicalType\":\"decimal\",\"precision\":9,\"scale\":2}");
        Assert.assertEquals (new BigDecimal ("2.56"), ColumnConverter.getConverter (schema).convert (new GenericData.Fixed (schema, new byte[]{ 0, 0, 1, 0 }), TEXT));
    }

    @Test
    public void noConverterTest ()
    {
        Assert.assertNull (ColumnConverter.getConverter (Schema.create (Schema.Type.INT)));
        Assert.assertNull (ColumnConverter.getConverter (getSchema ("string", "uuid")));
        Assert.assertNull (ColumnConverter.getConverter (getSchema ("string", "date")));
        Assert.assertNull (ColumnConverter.getConverter (Schema.createArray (Schema.create (Schema.Type.INT))));
        Assert.assertNull (getParquet (PrimitiveTypeName.INT32, null));
        Assert.assertNull (getParquet (PrimitiveTypeName.INT32, LogicalTypeAnnotation.intType (16, false)));
        Assert.assertNull (getParquet (PrimitiveTypeName.INT64, LogicalTypeAnnotation.intType (64, true)));
        Assert.assertNull (ColumnConverter.getConverter (org.apache.parquet.schema.Types.repeated (PrimitiveTypeName.INT32).as (LogicalTypeAnnotation.dateType ()).named ("a")));
    }

    private static ColumnConverter getParquet (PrimitiveTypeName type, LogicalTypeAnnotation annotation)
    {
        return ColumnConverter.getConverter (org.apache.parquet.schema.Types.optional (type).as (annotation).named ("a"));
    }

    @Test
    public void parquetTest ()
    {
        Assert.assertEquals (new BigDecimal ("123.45"), getParquet (PrimitiveTypeName.INT32, LogicalTypeAnnotation.decimalType (2, 9)).convert (12345, TEXT));
        Assert.assertEquals (new BigDecimal ("-0.01"), getParquet (PrimitiveTypeName.INT64, LogicalTypeAnnotation.decimalType (2, 18)).convert (-1L, TEXT));
        Assert.assertEquals ("2001-02-03", getParquet (PrimitiveTypeName.INT32, LogicalTypeAnnotation.dateType ()).convert (11356, TEXT));
        Assert.assertEquals ("00:00:00.001", getParquet (PrimitiveTypeName.INT32, LogicalTypeAnnotation.timeType (true, TimeUnit.MILLIS)).convert (1, TEXT));
        Assert.assertEquals ("00:00:00.000000001", getParquet (PrimitiveTypeName.INT64, LogicalTypeAnnotation.timeType (false, TimeUnit.NANOS)).convert (1L, TEXT));
        Assert.assertEquals ("1970-01-01 00:00:00.000001", getParquet (PrimitiveTypeName.INT64, LogicalTypeAnnotation.timestampType (false, TimeUnit.MICROS)).convert (1L, TEXT));
        Assert.assertEquals (4294967295L, getParquet (PrimitiveTypeName.INT32, LogicalTypeAnnotation.intType (32, false)).convert (-1, TEXT));
        Assert.assertEquals (new BigDecimal ("18446744073709551615"), getParquet (PrimitiveTypeName.INT64, LogicalTypeAnnotation.intType (64, false)).convert (-1L, TEXT));
    }
}
