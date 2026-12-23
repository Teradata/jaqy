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
import java.sql.Time;

/**
 * A TIME value that keeps the text the JDBC driver has for it.
 * {@link Time#toString} does not have the fraction of a second or the time
 * zone.
 *
 * @author  Heng Yuan
 */
public class TextTime extends Time
{
    private static final long serialVersionUID = 1L;

    private final String m_text;

    public TextTime (long time, String text)
    {
        super (time);
        m_text = text;
    }

    /**
     * Gets a value with the text if it is a TIME.
     *
     * @param   o
     *          the value of the column.
     * @param   rs
     *          the ResultSet the value is from.
     * @param   column
     *          the column index.
     * @return  the value.
     * @throws  SQLException
     *          in case of error.
     */
    public static Object convert (Object o, ResultSet rs, int column) throws SQLException
    {
        if (!(o instanceof Time) || o instanceof TextTime)
            return o;
        String text = rs.getString (column);
        if (text == null)
            return o;
        return new TextTime (((Time)o).getTime (), text);
    }

    /**
     * The text has the digits after the milliseconds.
     */
    @Override
    public int compareTo (java.util.Date date)
    {
        int v = super.compareTo (date);
        if (v == 0 && date instanceof TextTime)
            return m_text.compareTo (((TextTime)date).m_text);
        return v;
    }

    @Override
    public String toString ()
    {
        return m_text;
    }
}
