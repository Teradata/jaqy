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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Locale;

import org.apache.avro.LogicalType;
import org.apache.avro.LogicalTypes;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericFixed;
import org.apache.parquet.schema.LogicalTypeAnnotation;
import org.apache.parquet.schema.LogicalTypeAnnotation.DateLogicalTypeAnnotation;
import org.apache.parquet.schema.LogicalTypeAnnotation.DecimalLogicalTypeAnnotation;
import org.apache.parquet.schema.LogicalTypeAnnotation.IntLogicalTypeAnnotation;
import org.apache.parquet.schema.LogicalTypeAnnotation.TimeLogicalTypeAnnotation;
import org.apache.parquet.schema.LogicalTypeAnnotation.TimeUnit;
import org.apache.parquet.schema.LogicalTypeAnnotation.TimestampLogicalTypeAnnotation;
import org.apache.parquet.schema.Type;

import com.teradata.jaqy.schema.ParameterInfo;

/**
 * Converts the values of a column that has a logical type.  In the file they
 * are numbers or bytes, such as the number of days for a date.
 * <p>
 * Dates and times are converted to text, which is how they are imported from
 * the other formats.
 *
 * @author  Heng Yuan
 */
public class ColumnConverter
{
    private final static int SECONDS_PER_DAY = 24 * 60 * 60;
    private final static int NANOS_PER_SECOND = 1000000000;

    private final static DateTimeFormatter TIME_FORMAT = new DateTimeFormatterBuilder ()
            .appendPattern ("HH:mm:ss")
            .appendFraction (ChronoField.NANO_OF_SECOND, 0, 9, true)
            .toFormatter (Locale.ROOT);
    private final static DateTimeFormatter TIMESTAMP_FORMAT = new DateTimeFormatterBuilder ()
            .append (DateTimeFormatter.ISO_LOCAL_DATE)
            .appendLiteral (' ')
            .append (TIME_FORMAT)
            .toFormatter (Locale.ROOT);

    /** The type of the values.  See {@link Types}. */
    private final int m_type;
    private final int m_precision;
    private final int m_scale;
    /** The number of units in a second. */
    private final int m_units;
    private final boolean m_utc;
    private final boolean m_unsigned;

    private ColumnConverter (int type, int precision, int scale, int units, boolean utc)
    {
        this (type, precision, scale, units, utc, false);
    }

    private ColumnConverter (int type, int precision, int scale, int units, boolean utc, boolean unsigned)
    {
        m_type = type;
        m_precision = precision;
        m_scale = scale;
        m_units = units;
        m_utc = utc;
        m_unsigned = unsigned;
    }

    /**
     * Gets the converter of a column in an AVRO file.
     *
     * @param   schema
     *          the schema of the column.
     * @return  the converter.  null if it is not necessary.
     */
    public static ColumnConverter getConverter (Schema schema)
    {
        if (schema.getType () == Schema.Type.UNION &&
            schema.getTypes ().size () == 2)
        {
            for (Schema s : schema.getTypes ())
            {
                if (s.getType () != Schema.Type.NULL)
                    schema = s;
            }
        }

        LogicalType logicalType = schema.getLogicalType ();
        if (logicalType instanceof LogicalTypes.Decimal)
        {
            LogicalTypes.Decimal decimal = (LogicalTypes.Decimal)logicalType;
            return new ColumnConverter (Types.DECIMAL, decimal.getPrecision (), decimal.getScale (), 0, false);
        }
        // The library does not know all of them, such as timestamp-nanos.
        String name = schema.getProp (LogicalType.LOGICAL_TYPE_PROP);
        if (name == null ||
            (schema.getType () != Schema.Type.INT &&
             schema.getType () != Schema.Type.LONG))
            return null;
        switch (name)
        {
            case "date":
                return new ColumnConverter (Types.DATE, 0, 0, 0, false);
            case "time-millis":
                return new ColumnConverter (Types.TIME, 0, 0, 1000, false);
            case "time-micros":
                return new ColumnConverter (Types.TIME, 0, 0, 1000000, false);
            case "timestamp-millis":
                return new ColumnConverter (Types.TIMESTAMP, 0, 0, 1000, true);
            case "timestamp-micros":
                return new ColumnConverter (Types.TIMESTAMP, 0, 0, 1000000, true);
            case "timestamp-nanos":
                return new ColumnConverter (Types.TIMESTAMP, 0, 0, NANOS_PER_SECOND, true);
            case "local-timestamp-millis":
                return new ColumnConverter (Types.TIMESTAMP, 0, 0, 1000, false);
            case "local-timestamp-micros":
                return new ColumnConverter (Types.TIMESTAMP, 0, 0, 1000000, false);
            case "local-timestamp-nanos":
                return new ColumnConverter (Types.TIMESTAMP, 0, 0, NANOS_PER_SECOND, false);
            default:
                return null;
        }
    }

    /**
     * Gets the converter of a column in a Parquet file.  The AVRO schema
     * the Parquet library has for the file does not have all the types.
     *
     * @param   type
     *          the type of the column.
     * @return  the converter.  null if it is not necessary.
     */
    public static ColumnConverter getConverter (Type type)
    {
        // The value is a list.
        if (type.isRepetition (Type.Repetition.REPEATED))
            return null;
        LogicalTypeAnnotation annotation = type.getLogicalTypeAnnotation ();
        if (annotation instanceof DecimalLogicalTypeAnnotation)
        {
            DecimalLogicalTypeAnnotation decimal = (DecimalLogicalTypeAnnotation)annotation;
            return new ColumnConverter (Types.DECIMAL, decimal.getPrecision (), decimal.getScale (), 0, false);
        }
        if (annotation instanceof DateLogicalTypeAnnotation)
        {
            return new ColumnConverter (Types.DATE, 0, 0, 0, false);
        }
        if (annotation instanceof TimeLogicalTypeAnnotation)
        {
            return new ColumnConverter (Types.TIME, 0, 0, getUnits (((TimeLogicalTypeAnnotation)annotation).getUnit ()), false);
        }
        if (annotation instanceof TimestampLogicalTypeAnnotation)
        {
            TimestampLogicalTypeAnnotation timestamp = (TimestampLogicalTypeAnnotation)annotation;
            return new ColumnConverter (Types.TIMESTAMP, 0, 0, getUnits (timestamp.getUnit ()), timestamp.isAdjustedToUTC ());
        }
        if (annotation instanceof IntLogicalTypeAnnotation &&
            !((IntLogicalTypeAnnotation)annotation).isSigned ())
        {
            // The smaller ones do not use the sign bit.
            switch (((IntLogicalTypeAnnotation)annotation).getBitWidth ())
            {
                case 32:
                    return new ColumnConverter (Types.BIGINT, 0, 0, 0, false, true);
                case 64:
                    return new ColumnConverter (Types.DECIMAL, 20, 0, 0, false, true);
            }
        }
        return null;
    }

    private static int getUnits (TimeUnit unit)
    {
        switch (unit)
        {
            case MILLIS:
                return 1000;
            case MICROS:
                return 1000000;
            default:
                return NANOS_PER_SECOND;
        }
    }

    public int getType ()
    {
        return m_type;
    }

    public int getPrecision ()
    {
        return m_precision;
    }

    public int getScale ()
    {
        return m_scale;
    }

    /**
     * Converts a value of the column.
     *
     * @param   v
     *          the value in the file.
     * @param   paramInfo
     *          the parameter the value is for.
     * @return  the converted value.
     */
    public Object convert (Object v, ParameterInfo paramInfo)
    {
        if (v == null)
            return null;
        switch (m_type)
        {
            case Types.BIGINT:
                return v instanceof Integer ? (Object)Integer.toUnsignedLong ((Integer)v) : v;
            case Types.DECIMAL:
                return getDecimal (v);
        }
        // A number column gets the number in the file.
        if (!(v instanceof Number) ||
            TypesUtils.isNumber (paramInfo.type))
            return v;
        long n = ((Number)v).longValue ();
        if (m_type == Types.DATE)
            return LocalDate.ofEpochDay (n).toString ();
        long seconds = Math.floorDiv (n, (long)m_units);
        int nanos = (int)Math.floorMod (n, (long)m_units) * (NANOS_PER_SECOND / m_units);
        if (m_type == Types.TIME)
        {
            // 24:00:00 is valid in some databases.
            if (seconds == SECONDS_PER_DAY && nanos == 0)
                return "24:00:00";
            return TIME_FORMAT.format (LocalTime.ofSecondOfDay (seconds).withNano (nanos));
        }
        String str = TIMESTAMP_FORMAT.format (LocalDateTime.ofEpochSecond (seconds, nanos, ZoneOffset.UTC));
        return m_utc && hasTimeZone (paramInfo) ? str + "+00:00" : str;
    }

    private Object getDecimal (Object v)
    {
        BigInteger n;
        if (v instanceof ByteBuffer)
        {
            // Do not change the position, since a column can be used twice.
            ByteBuffer bb = ((ByteBuffer)v).duplicate ();
            byte[] bytes = new byte[bb.remaining ()];
            bb.get (bytes);
            n = new BigInteger (bytes);
        }
        else if (v instanceof GenericFixed)
        {
            n = new BigInteger (((GenericFixed)v).bytes ());
        }
        else if (v instanceof Integer || v instanceof Long)
        {
            long l = ((Number)v).longValue ();
            n = m_unsigned ? new BigInteger (Long.toUnsignedString (l)) : BigInteger.valueOf (l);
        }
        else
        {
            return v;
        }
        return new BigDecimal (n, m_scale);
    }

    /**
     * Without the time zone, these columns use the one of the session.
     */
    private static boolean hasTimeZone (ParameterInfo paramInfo)
    {
        if (paramInfo.type == Types.TIMESTAMP_WITH_TIMEZONE)
            return true;
        if (paramInfo.typeName == null)
            return false;
        String name = paramInfo.typeName.toLowerCase (Locale.ROOT);
        return name.endsWith ("timestamptz") || name.contains ("with time zone");
    }
}
