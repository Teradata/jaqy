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

import java.io.File;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Random;
import java.util.UUID;

import javax.sql.rowset.serial.SerialBlob;
import javax.sql.rowset.serial.SerialClob;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author  Heng Yuan
 */
public class RowStoreTest
{
    private static class Subclass extends Timestamp
    {
        private static final long serialVersionUID = 1L;

        Subclass (long time)
        {
            super (time);
        }
    }

    /** An object that loses a part of its value when it is serialized. */
    private static class Lossy implements Serializable
    {
        private static final long serialVersionUID = 1L;
        private final transient String m_value = String.valueOf ("abc");

        @Override
        public String toString ()
        {
            return m_value + hashCode ();
        }
    }

    /** An object that loses a part of its value, which its text does not show. */
    private static class HiddenLossy implements Serializable
    {
        private static final long serialVersionUID = 1L;
        @SuppressWarnings ("unused")
        private final transient String m_value = String.valueOf ("abc");

        @Override
        public String toString ()
        {
            return "text";
        }
    }

    private static class NotSerializable
    {
    }

    private static Object roundTrip (Object o)
    {
        RowStore rows = new RowStore (0);
        try
        {
            rows.add (new Object[]{ o });
            Assert.assertTrue (rows.isSpilled ());
            return rows.get (0)[0];
        }
        finally
        {
            rows.close ();
        }
    }

    @Test
    public void valueTest ()
    {
        StringBuilder builder = new StringBuilder ();
        for (int i = 0; i < 200000; ++i)
            builder.append ((char)(i % 1000));
        Timestamp ts = Timestamp.valueOf ("2001-02-03 04:05:06.123456789");
        Object[] values =
        {
            null, "", "abc", "caf\u00e9", "\u4e2d\u6587", "\ud83d\ude00", "\ud83d", builder.toString (),
            1, -1, Integer.MIN_VALUE, 1L, Long.MIN_VALUE, (short)-2, (byte)-3, true, false,
            1.5, -0.0, Double.NaN, Double.NEGATIVE_INFINITY, 1.5f, Float.NaN,
            new BigDecimal ("1.50"), new BigDecimal ("-12345678901234567890.123456789"), new BigDecimal ("1E+10"),
            new BigInteger ("-123456789012345678901234567890"),
            Date.valueOf ("2001-02-03"), new Time (12345678), new TextTime (12345678, "03:25:45.678901"), ts, new Subclass (5),
            UUID.fromString ("00112233-4455-6677-8899-aabbccddeeff"), java.time.LocalDateTime.of (2001, 2, 3, 4, 5, 6, 7), 'c'
        };
        for (Object value : values)
        {
            Object copy = roundTrip (value);
            Assert.assertEquals (value, copy);
            if (value != null)
                Assert.assertSame (value.getClass (), copy.getClass ());
        }
        Assert.assertArrayEquals (new byte[]{ 1, -1, 0 }, (byte[])roundTrip (new byte[]{ 1, -1, 0 }));
    }

    /**
     * The objects that cannot be read back are kept in memory.
     */
    @Test
    public void objectTest ()
    {
        Object[] values = { new Lossy (), new HiddenLossy (), new NotSerializable (), new Object[]{ new NotSerializable () } };
        for (Object value : values)
            Assert.assertSame (value, roundTrip (value));
    }

    @Test
    public void arrayTest () throws Exception
    {
        NotSerializable o = new NotSerializable ();
        CachedArray inner = new CachedArray (Types.INTEGER, "INTEGER", new Object[]{ 1, null });
        CachedArray copy = (CachedArray)roundTrip (new CachedArray (Types.ARRAY, null, new Object[]{ inner, "a", o }));
        Assert.assertEquals (Types.ARRAY, copy.getBaseType ());
        Assert.assertNull (copy.getBaseTypeName ());
        Object[] elements = (Object[])copy.getArray ();
        Assert.assertEquals ("[1, null]", elements[0].toString ());
        Assert.assertEquals ("INTEGER", ((CachedArray)elements[0]).getBaseTypeName ());
        Assert.assertEquals ("a", elements[1]);
        Assert.assertSame (o, elements[2]);
    }

    @Test
    public void lobTest () throws Exception
    {
        // The first LOBs are cached before the rows go to the file.
        for (long limit : new long[]{ 0, 1000, Long.MAX_VALUE })
        {
            RowStore rows = new RowStore (limit);
            CachedClob original = null;
            for (int i = 0; i < 20; ++i)
            {
                CachedClob clob = new CachedClob (new SerialClob (("\u4e2d234567890" + i).toCharArray ()), 5, new char[4]);
                CachedClob small = new CachedClob (new SerialClob (("" + i).toCharArray ()), 5, new char[4]);
                CachedBlob blob = new CachedBlob (new SerialBlob (new byte[]{ 1, 2, 3, 4, (byte)i }), 2, new byte[4]);
                if (i == 0)
                    original = clob;
                rows.add (new Object[]{ clob, small, blob });
            }
            Assert.assertEquals (limit != Long.MAX_VALUE, rows.isSpilled ());
            // The rows have to keep the files, even if these are freed.
            if (rows.isSpilled ())
                original.finalize ();

            rows.sort (new Comparator<Object[]> ()
            {
                @Override
                public int compare (Object[] row1, Object[] row2)
                {
                    return ((CachedBlob)row2[2]).compareTo ((CachedBlob)row1[2]);
                }
            });

            for (int j = 0; j < 2; ++j)
            {
                for (int i = 0; i < 20; ++i)
                {
                    int n = 19 - i;
                    Object[] row = rows.get (i);
                    CachedClob clob = (CachedClob)row[0];
                    String str = "\u4e2d234567890" + n;
                    Assert.assertEquals (str.length (), clob.length ());
                    Assert.assertEquals (str, clob.getSubString (1, str.length ()));
                    Assert.assertEquals ("" + n, ((CachedClob)row[1]).getSubString (1, ("" + n).length ()));
                    Assert.assertArrayEquals (new byte[]{ 1, 2, 3, 4, (byte)n }, ((CachedBlob)row[2]).getBytes (1, 5));
                    if (rows.isSpilled ())
                    {
                        // Freeing a copy does not affect the rows.
                        clob.free ();
                        ((CachedBlob)row[2]).free ();
                    }
                }
            }
            CachedClob last = (CachedClob)rows.get (0)[0];
            File file = last.releaseFile ().getFile ();
            Assert.assertTrue (file.exists ());
            if (!rows.isSpilled ())
                file.delete ();
            rows.close ();
            Assert.assertFalse (file.exists ());
        }
    }

    @Test
    public void rowsTest ()
    {
        RowStore rows = new RowStore (2000);
        // A few rows are larger than a block.
        int count = 20000;
        for (int i = 0; i < count; ++i)
        {
            rows.add (new Object[]{ i, (i % 5000 == 7) ? new String (new char[100000]) : "row " + i });
            Assert.assertEquals (i + 1, rows.size ());
            // The rows can be read before all of them are added.
            if (i % 1000 == 0)
                Assert.assertEquals (i, rows.get (i)[0]);
        }
        Assert.assertTrue (rows.isSpilled ());
        for (int i = 0; i < count; ++i)
            Assert.assertEquals (i, rows.get (i)[0]);
        Random random = new Random (1);
        for (int i = 0; i < 1000; ++i)
        {
            int n = random.nextInt (count);
            Assert.assertEquals (n, rows.get (n)[0]);
        }
        Assert.assertEquals (100000, ((String)rows.get (5007)[1]).length ());
        for (int index : new int[]{ -1, count })
        {
            try
            {
                rows.get (index);
                Assert.fail ();
            }
            catch (IndexOutOfBoundsException ex)
            {
            }
        }
        rows.close ();
    }

    @Test
    public void sortTest ()
    {
        Comparator<Object[]> comparator = new Comparator<Object[]> ()
        {
            @Override
            public int compare (Object[] row1, Object[] row2)
            {
                return ((Integer)row1[0]).compareTo ((Integer)row2[0]);
            }
        };
        // 0 makes a run of each row, and merges two runs at a time.
        // 1000000 makes a few runs, and merges them at once.
        long[] limits = { 0, 5000, 1000000 };
        int[] counts = { 1, 2, 1000, 50000 };
        for (long limit : limits)
        {
            for (int count : counts)
            {
                Random random = new Random (count);
                RowStore rows = new RowStore (limit);
                ArrayList<Object[]> expected = new ArrayList<Object[]> ();
                for (int i = 0; i < count; ++i)
                {
                    // Many rows are equal, to check that they stay in order.
                    Object[] row = { random.nextInt (count / 10 + 1), i };
                    rows.add (row);
                    expected.add (row);
                }
                expected.sort (comparator);
                rows.sort (comparator);
                Assert.assertEquals (count, rows.size ());
                for (int i = 0; i < count; ++i)
                    Assert.assertArrayEquals (expected.get (i), rows.get (i));
                rows.close ();
            }
        }
    }

    @Test
    public void emptyTest ()
    {
        RowStore rows = new RowStore (0);
        rows.sort (null);
        Assert.assertEquals (0, rows.size ());
        rows.close ();
    }
}
