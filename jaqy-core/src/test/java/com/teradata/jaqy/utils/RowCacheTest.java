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

import org.junit.Assert;
import org.junit.Test;

/**
 * @author  Heng Yuan
 */
public class RowCacheTest
{
    private static String[][] getRows (int count)
    {
        String[][] rows = new String[count][];
        for (int i = 0; i < count; ++i)
        {
            rows[i] = new String[] { "row " + i, (i % 3 == 0) ? null : "\u4e2d\u6587 " + i, "" };
        }
        return rows;
    }

    private static void check (long memoryLimit, int count, boolean spilled) throws Exception
    {
        String[][] rows = getRows (count);
        RowCache cache = new RowCache (memoryLimit);
        try
        {
            for (String[] row : rows)
            {
                cache.add (row);
            }
            Assert.assertEquals (spilled, cache.isSpilled ());
            for (String[] row : rows)
            {
                Assert.assertArrayEquals (row, cache.next ());
            }
            Assert.assertNull (cache.next ());
            Assert.assertNull (cache.next ());
        }
        finally
        {
            cache.close ();
        }
        Assert.assertFalse (cache.isSpilled ());
    }

    @Test
    public void memoryTest () throws Exception
    {
        check (Long.MAX_VALUE, 100, false);
        check (Long.MAX_VALUE, 0, false);
    }

    @Test
    public void spillTest () throws Exception
    {
        // The first row is over the limit.
        check (0, 100, true);
        // Some rows fit before the cache spills.
        check (2000, 100, true);
    }
}
