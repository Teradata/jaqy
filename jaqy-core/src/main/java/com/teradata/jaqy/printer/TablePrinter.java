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
package com.teradata.jaqy.printer;

import java.io.PrintWriter;
import java.sql.ResultSet;

import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.connection.JaqyResultSetMetaData;
import com.teradata.jaqy.interfaces.JaqyHelper;
import com.teradata.jaqy.interfaces.JaqyPrinter;
import com.teradata.jaqy.interfaces.JaqyResultSet;
import com.teradata.jaqy.typehandler.TypeHandler;
import com.teradata.jaqy.utils.ResultSetUtils;
import com.teradata.jaqy.utils.RowCache;
import com.teradata.jaqy.utils.StringUtils;
import com.teradata.jaqy.utils.TypesUtils;

/**
 * @author  Heng Yuan
 */
class TablePrinter implements JaqyPrinter
{
    private boolean m_border;
    private boolean m_autoShrink;
    private long m_scanThreshold;
    private int m_columnThreshold;
    private int m_maxColumnSize;

    public TablePrinter (boolean border, boolean autoShrink, long scanThreshold, int columnThreshold, int maxColumnSize)
    {
        m_border = border;
        m_autoShrink = autoShrink;
        m_scanThreshold = scanThreshold;
        m_columnThreshold = columnThreshold;
        m_maxColumnSize = maxColumnSize;
    }

    private void printBorder (PrintWriter pw, int[] widths)
    {
        pw.print ("+-");
        // print the dashes
        for (int i = 0; i < widths.length; ++i)
        {
            if (i > 0)
                pw.print ("-+-");
            StringUtils.printRepeat (pw, '-', widths[i]);
        }
        pw.print ("-+");
        pw.println ();
    }

    private void printDash (PrintWriter pw, int[] widths)
    {
        for (int i = 0; i < widths.length; ++i)
        {
            if (i > 0)
                pw.print (' ');
            StringUtils.printRepeat (pw, '-', widths[i]);
        }
        pw.println ();
    }

    @Override
    public long print (JaqyResultSet rs, PrintWriter pw, long limit, JaqyInterpreter interpreter) throws Exception
    {
        JaqyHelper helper = rs.getHelper ();
        // If the ResultSet is forward only, the text of the rows scanned for
        // the column widths is kept, and printed after the widths are known.
        // The rest of the rows are printed as they are read.
        boolean forwardOnly = (rs.getType () == ResultSet.TYPE_FORWARD_ONLY);
        RowCache headRows = null;

        JaqyResultSetMetaData metaData = rs.getMetaData ();
        int columns = metaData.getColumnCount ();

        boolean[] leftAligns = new boolean[columns];
        int[] widths = new int[columns];
        TypeHandler[] handlers = new TypeHandler[columns];

        for (int i = 0; i < columns; ++i)
        {
            int columnIndex = i + 1;
            int type = metaData.getColumnType (columnIndex);
            leftAligns[i] = isLeftAlign (type);

            handlers[i] = helper.getTypeHandler (rs, i + 1);
        }

        if (m_autoShrink)
        {
            //
            // If we use auto shrink, we determine the maximum width of a column
            // by scanning all the rows and cols.
            //
            for (int i = 0; i < columns; ++i)
            {
                widths[i] = 0;

                int dispSize = ResultSetUtils.getDisplayWidth (rs, i + 1);
                if (dispSize > 0 && dispSize <= m_columnThreshold)
                {
                    widths[i] = dispSize;
                }
            }
            headRows = shrink (columns, widths, rs, handlers, limit, forwardOnly, interpreter);
        }
        else
        {
            //
            // Without using auto shrink, we rely on the display size reported
            // by the database.  However, a lot of them report values that are
            // simply lies.
            //
            for (int i = 0; i < columns; ++i)
            {
                widths[i] = ResultSetUtils.getDisplayWidth (rs, i + 1);
                if (widths[i] > m_maxColumnSize)
                    widths[i] = m_maxColumnSize;
            }
        }

        // Make sure the title length is considered as well.
        for (int i = 0; i < columns; ++i)
        {
            String title = metaData.getColumnLabel (i + 1);
            if (widths[i] < title.length ())
                widths[i] = title.length ();
        }

        if (m_border)
            printBorder (pw, widths);

        // Print the title
        if (m_border)
            pw.print ("| ");
        for (int i = 0; i < columns; ++i)
        {
            String title = metaData.getColumnLabel (i + 1);
            if (i > 0)
            {
                if (m_border)
                    pw.print (" | ");
                else
                    pw.print (' ');
            }
            StringUtils.print (pw, title, widths[i], leftAligns[i], (i < (columns - 1)) || m_border);
        }
        if (m_border)
            pw.print (" |");
        pw.println ();

        // print the dashes
        if (m_border)
            printBorder (pw, widths);
        else
            printDash (pw, widths);

        long count = 0;
        if (limit == 0)
            limit = Long.MAX_VALUE;
        if (headRows != null)
        {
            try
            {
                String[] row;
                while (count < limit && (row = headRows.next ()) != null)
                {
                    ++count;
                    printRow (pw, row, widths, leftAligns);
                }
            }
            finally
            {
                headRows.close ();
                headRows = null;
            }
        }
        String[] row = new String[columns];
        while (count < limit && rs.next ())
        {
            ++count;
            for (int i = 0; i < columns; ++i)
            {
                row[i] = handlers[i].getString (rs, i + 1, interpreter);
            }
            printRow (pw, row, widths, leftAligns);
        }

        if (m_border)
            printBorder (pw, widths);

        return count;
    }

    private void printRow (PrintWriter pw, String[] row, int[] widths, boolean[] leftAligns)
    {
        int columns = widths.length;
        if (m_border)
            pw.print ("| ");
        for (int i = 0; i < columns; ++i)
        {
            if (i > 0)
            {
                if (m_border)
                    pw.print (" | ");
                else
                    pw.print (' ');
            }
            StringUtils.print (pw, row[i], widths[i], leftAligns[i], (i < (columns - 1)) || m_border);
        }
        if (m_border)
            pw.print (" |");
        pw.println ();
    }

    private boolean isLeftAlign (int type)
    {
        return !TypesUtils.isNumber (type);
    }

    /**
     * Finds the column widths from the first rows.
     *
     * @return  the text of the rows scanned, if the ResultSet is forward
     *          only, since they cannot be read again.  Otherwise null.
     */
    private RowCache shrink (int columns, int[] widths, JaqyResultSet rs, TypeHandler[] handlers, long limit, boolean forwardOnly, JaqyInterpreter interpreter) throws Exception
    {
        boolean[] skipShrink = new boolean[columns];
        boolean doScan = false;
        for (int i = 0; i < columns; ++i)
        {
            skipShrink[i] = (widths[i] != 0);
            if (!skipShrink[i])
                doScan = true;
        }
        if (!doScan)
            return null;
        long threshold = m_scanThreshold;
        if (limit != 0 && threshold > limit)
            threshold = limit;

        // The rows go to a file if they use a lot of memory, such as
        // with -r 0, which scans all the rows.
        RowCache rows = forwardOnly ? new RowCache () : null;
        long lineCount = 0;
        try
        {
            while (lineCount < threshold && rs.next ())
            {
                // A forward only ResultSet may not let a value, such as a LOB,
                // be read twice, so the length is that of the text kept.
                String[] row = (rows == null) ? null : new String[columns];
                for (int i = 0; i < columns; ++i)
                {
                    int len;
                    if (row != null)
                    {
                        row[i] = handlers[i].getString (rs, i + 1, interpreter);
                        if (skipShrink[i])
                            continue;
                        len = (row[i] == null) ? -1 : row[i].length ();
                    }
                    else
                    {
                        if (skipShrink[i])
                            continue;
                        len = handlers[i].getLength (rs, i + 1, interpreter);
                    }
                    if (len == -1)
                    {
                        len = 4;
                    }
                    widths[i] = Math.max (widths[i], len);
                }
                if (row != null)
                    rows.add (row);
                ++lineCount;
            }
        }
        catch (Exception ex)
        {
            if (rows != null)
                rows.close ();
            throw ex;
        }
        if (rows == null)
            rs.beforeFirst ();
        return rows;
    }

    @Override
    public String getName ()
    {
        return "table";
    }

    @Override
    public boolean isForwardOnly ()
    {
        // Only the rows scanned for the column widths are kept in memory.
        return true;
    }
}
