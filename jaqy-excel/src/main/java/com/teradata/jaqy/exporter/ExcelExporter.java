/*
 * Copyright (c) 2021 Teradata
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
package com.teradata.jaqy.exporter;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;

import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.interfaces.JaqyExporter;
import com.teradata.jaqy.interfaces.JaqyHelper;
import com.teradata.jaqy.interfaces.JaqyResultSet;
import com.teradata.jaqy.interfaces.Path;
import com.teradata.jaqy.schema.SchemaInfo;
import com.teradata.jaqy.typehandler.TypeHandler;
import com.teradata.jaqy.utils.AbortableOutputStream;
import com.teradata.jaqy.utils.ResultSetMetaDataUtils;

/**
 * @author  Heng Yuan
 */
class ExcelExporter implements JaqyExporter
{
    private final static int WIDTH_ADJUST = 2;
    /**
     * The number of rows kept in memory before they are written to the file.
     * The column widths are set from these rows.
     */
    private final static int FLUSH_ROWS = 1000;
    /** The longest name of a worksheet in Excel. */
    private final static int MAX_NAME_LENGTH = 31;

    private final ExcelExporterOptions m_options;
    private final Workbook m_wb;
    private OutputStream m_os;
    /** Whether the ResultSet is at a row that is not written yet. */
    private boolean m_hasRow;

    public ExcelExporter (Path file, ExcelExporterOptions options, JaqyInterpreter interpreter) throws IOException
    {
        m_options = options;

        String name = interpreter.getGlobals ().getName ();

        // convert Jaqy version in XX.XX.XX format to Excel compatible version
        // which is in XX.XXXX format.
        String version = interpreter.getGlobals ().getVersion ();
        String[] versions = version.split ("[.]");
        int sub1 = Integer.parseInt (versions[1]);
        int sub2 = Integer.parseInt (versions[2]);
        StringWriter sw = new StringWriter ();
        PrintWriter pw = new PrintWriter (sw);
        pw.printf ("%s.%02d%02d", versions[0], sub1, sub2);
        pw.flush ();
        pw.close ();
        m_os = file.getOutputStream ();
        m_wb = new Workbook (m_os, name, sw.toString ());
    }

    @Override
    public String getName ()
    {
        return "excel";
    }

    /**
     * Gets the name of a worksheet, such as "Sheet (2)" for the second one.
     */
    static String getSheetName (String name, int sheetId)
    {
        if (sheetId == 1)
            return name;
        String suffix = " (" + sheetId + ")";
        int length = Math.min (name.length (), MAX_NAME_LENGTH - suffix.length ());
        return name.substring (0, length) + suffix;
    }

    private void writeHeader (Worksheet ws, SchemaInfo schemaInfo) throws SQLException
    {
        int row = 0;
        int col = 0;

        int numColumns = schemaInfo.getNumColumns ();

        for (int i = 0; i < numColumns; ++i)
        {
            ws.value (row, col, schemaInfo.getLabel (i + 1));

            if (m_options.swap)
            {
                ++row;
            }
            else
            {
                ++col;
            }
        }

        if (m_options.swap)
        {
            ws.freezePane (1, 0);
        }
        else
        {
            ws.freezePane (0, 1);
        }
    }

    /**
     * Writes the current row and the rows after it, until the worksheet is
     * full.
     *
     * @return  the number of rows written.
     */
    private int writeData (Worksheet ws, JaqyResultSet rs, SchemaInfo schemaInfo, int[] headerTypes, JaqyInterpreter interpreter) throws Exception
    {
        int numColumns = schemaInfo.getNumColumns ();

        // Without swap, each row is written to the file once FLUSH_ROWS rows
        // are done, so the formats are set on each cell as it is written.
        // With swap, each row is a column, so the whole sheet is kept and the
        // formats are set at the end.
        boolean stream = !m_options.swap;
        boolean flushed = false;
        String[] dateFormats = new String[numColumns];
        String[] decimalFormats = new String[numColumns];
        for (int i = 0; i < numColumns; ++i)
        {
            dateFormats[i] = getDateFormat (schemaInfo.getType (i + 1));
            decimalFormats[i] = getDecimalFormat (schemaInfo, i + 1);
        }

        JaqyHelper helper = rs.getHelper ();
        TypeHandler[] handlers = new TypeHandler[numColumns];
        for (int i = 0; i < numColumns; ++i)
        {
            handlers[i] = helper.getTypeHandler (rs, i + 1);
        }

        int row = 0;
        int col = 0;
        if (m_options.swap)
            ++col;
        else
            ++row;

        int max = Worksheet.MAX_ROWS - 1;
        if (m_options.swap)
            max = Worksheet.MAX_COLS - 1;

        int count = 0;
        while (m_hasRow && count < max)
        {
            ++count;
            for (int i = 0; i < numColumns; ++i)
            {
                Object obj = rs.getObject (i + 1);
                if (obj instanceof Number)
                {
                    ws.value (row, col, (Number)obj);
                    if (stream && decimalFormats[i] != null && headerTypes[i] != Types.TIMESTAMP)
                        ws.style (row, col).format (decimalFormats[i]).set ();
                }
                else if (obj instanceof Date)
                {
                    headerTypes[i] = Types.TIMESTAMP;
                    // java.sql.Date and java.sql.Time do not support toInstant (),
                    // which is used by fastexcel.
                    ws.value (row, col, new Date (((Date)obj).getTime ()));
                    if (stream)
                        ws.style (row, col).format (dateFormats[i]).set ();
                }
                else if (obj instanceof LocalDate)
                {
                    headerTypes[i] = Types.TIMESTAMP;
                    ws.value (row, col, (LocalDate)obj);
                    if (stream)
                        ws.style (row, col).format (dateFormats[i]).set ();
                }
                else if (obj instanceof LocalDateTime)
                {
                    headerTypes[i] = Types.TIMESTAMP;
                    ws.value (row, col, (LocalDateTime)obj);
                    if (stream)
                        ws.style (row, col).format (dateFormats[i]).set ();
                }
                else if (obj instanceof Boolean)
                {
                    ws.value (row, col, (Boolean)obj);
                }
                else if (obj != null)
                {
                    String str = handlers[i].getString (rs, i + 1, interpreter);
                    // The shared strings are kept in memory until the end,
                    // so the streamed rows keep their strings in the cell.
                    if (stream)
                        ws.inlineString (row, col, str);
                    else
                        ws.value (row, col, str);
                }

                if (m_options.swap)
                {
                    ++row;
                }
                else
                {
                    ++col;
                }
            }

            if (m_options.swap)
            {
                ++col;
                row = 0;
            }
            else
            {
                ++row;
                col = 0;
            }

            if (stream && (count % FLUSH_ROWS) == 0)
            {
                if (!flushed)
                {
                    // The widths are written with the first rows.
                    writeWidths (ws, schemaInfo, headerTypes);
                    flushed = true;
                }
                ws.flush ();
            }
            m_hasRow = rs.next ();
        }
        if (stream && !flushed)
        {
            writeWidths (ws, schemaInfo, headerTypes);
        }
        return count;
    }

    private static String getDateFormat (int type)
    {
        switch (type)
        {
            case Types.DATE:
                return "yyyy-MM-dd";
            case Types.TIME:
            case Types.TIME_WITH_TIMEZONE:
                return "hh:mm:ss";
            default:
                return "yyyy-MM-dd hh:mm:ss";
        }
    }

    /**
     * Gets the format of a DECIMAL or NUMERIC column with a scale.
     *
     * @return  the format, or null if the column does not need one.
     */
    private static String getDecimalFormat (SchemaInfo schemaInfo, int column) throws SQLException
    {
        int type = schemaInfo.getType (column);
        if (type != Types.DECIMAL && type != Types.NUMERIC)
            return null;
        int scale = schemaInfo.getScale (column);
        if (scale <= 0)
            return null;
        StringBuilder builder = new StringBuilder (scale + 2);
        builder.append ("0.");
        for (int j = 0; j < scale; ++j)
        {
            builder.append ('0');
        }
        return builder.toString ();
    }

    /**
     * Sets the widths of date and decimal columns, when the rows are not
     * swapped.
     */
    private void writeWidths (Worksheet ws, SchemaInfo schemaInfo, int[] headerTypes) throws SQLException
    {
        for (int i = 0; i < headerTypes.length; ++i)
        {
            if (headerTypes[i] == Types.TIMESTAMP)
            {
                ws.width (i, getDateFormat (schemaInfo.getType (i + 1)).length () + WIDTH_ADJUST);
            }
            else if (getDecimalFormat (schemaInfo, i + 1) != null)
            {
                ws.width (i, schemaInfo.getPrecision (i + 1) + WIDTH_ADJUST);
            }
        }
    }

    /**
     * Sets the formats of the date and decimal rows, when the rows are
     * swapped into columns.
     */
    private void writeFormat (Worksheet ws, SchemaInfo schemaInfo, int count, int[] headerTypes) throws SQLException
    {
        // The data are in columns 1 to count.
        if (count == 0)
            return;
        int colMin = 1;
        int colMax = count;

        int numColumns = headerTypes.length;
        for (int i = 0; i < numColumns; ++i)
        {
            String format;
            if (headerTypes[i] == Types.TIMESTAMP)
                format = getDateFormat (schemaInfo.getType (i + 1));
            else
                format = getDecimalFormat (schemaInfo, i + 1);
            if (format != null)
            {
                ws.range (i, colMin, i, colMax).style ().format (format).set ();
            }
        }
    }

    @Override
    public long export (JaqyResultSet rs, JaqyInterpreter interpreter) throws Exception
    {
        if (m_options.sheetName == null)
        {
            m_options.sheetName = "sheet 1";
        }
        JaqyHelper helper = rs.getHelper ();
        SchemaInfo schemaInfo = ResultSetMetaDataUtils.getColumnInfo (rs.getMetaData (), helper);

        int numColumns = schemaInfo.getNumColumns ();
        int[] headerTypes = new int[numColumns];

        long total = 0;
        int sheetId = 0;
        m_hasRow = rs.next ();
        // The rows that do not fit in a worksheet go to the next one.
        do
        {
            Worksheet ws = m_wb.newWorksheet (getSheetName (m_options.sheetName, ++sheetId));
            writeHeader (ws, schemaInfo);
            // These are written with the first rows, so they are set first.
            ws.setFitToPage (Boolean.TRUE);
            ws.fitToWidth ((short)2);
            ws.fitToHeight ((short)999);
            int count = writeData (ws, rs, schemaInfo, headerTypes, interpreter);
            if (m_options.swap)
            {
                writeFormat (ws, schemaInfo, count, headerTypes);
            }
            // A worksheet has to be complete before the next one.
            ws.finish ();
            total += count;
        }
        while (m_hasRow);

        m_wb.finish ();
        m_os.close ();
        m_os = null;
        return total;
    }

    @Override
    public void close () throws IOException
    {
        AbortableOutputStream.abort (m_os);
        m_os = null;
    }
}
