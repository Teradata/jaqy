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

import java.io.*;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.SQLException;
import java.sql.SQLXML;

import javax.script.ScriptEngine;

import com.teradata.jaqy.CommandArgumentType;
import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.parser.CommandParser;

/**
 * @author  Heng Yuan
 */
public class StringUtils
{
    /** The text shown in place of a password or a key. */
    public final static String HIDDEN_SECRET = "****";

    private final static char getChar (int v)
    {
        return (char) ((v < 10) ? ('0' + v) : ('a' + v - 10));
    }

    public static String getHexString (byte[] bytes)
    {
        return getHexString (bytes, 0, bytes.length);
    }

    public static String getHexString (byte[] bytes, int start, int end)
    {
        StringBuffer buffer = new StringBuffer ();
        for (int i = start; i < end; ++i)
        {
            byte b = bytes[i];
            buffer.append (getChar ((b >> 4) & 0xf));
            buffer.append (getChar (b & 0xf));
        }
        return buffer.toString ();
    }

    private static int getIntValue (byte b) throws IOException
    {
        if (b >= '0' && b <= '9')
            return b - '0';
        if (b >= 'a' && b <= 'f')
            return 10 + b - 'a';
        if (b >= 'A' && b <= 'F')
            return 10 + b - 'A';
        throw new IOException ("invalid binary hex string");
    }

    public static byte[] getBytesFromHexString (String str) throws IOException
    {
        if ((str.length () & 1) != 0)
            throw new IOException ("invalid binary hex string.");
        byte[] charBytes = str.getBytes ();
        byte[] bytes = new byte[charBytes.length / 2];
        int srcPos = 0;
        for (int i = 0; i < bytes.length; ++i)
        {
            byte b1 = charBytes[srcPos++];
            byte b2 = charBytes[srcPos++];
            bytes[i] = (byte) (getIntValue (b1) << 4 | getIntValue (b2));
        }
        return bytes;
    }

    public static String repeat (char c, int n)
    {
        char[] chars = new char[n];
        for (int i = 0; i < chars.length; ++i)
            chars[i] = c;
        return new String (chars);
    }

    public static void printRepeat (PrintWriter pw, char c, int width)
    {
        for (int i = 0; i < width; ++i)
            pw.print (c);
    }

    public static void print (PrintWriter pw, String s, int width, boolean leftAlign, boolean pad)
    {
        if (s == null)
            s = "?";
        if (leftAlign)
        {
            if (s.length () <= width)
            {
                pw.print (s);
                if (pad)
                {
                    for (int i = s.length (); i < width; ++i)
                        pw.print (' ');
                }
            }
            else
            {
                pw.print (s.substring (0, width));
            }
        }
        else
        {
            if (s.length () <= width)
            {
                for (int i = s.length (); i < width; ++i)
                    pw.print (' ');
            }
            // A part of a number would look like a different number, so it is
            // printed in full, even if the columns do not line up.
            pw.print (s);
        }
    }

    public static String getStringFromStream (InputStream is) throws IOException
    {
        return getStringFromReader (new InputStreamReader (is, "utf-8"));
    }

    public static String getStringFromReader (Reader reader) throws IOException
    {
        char[] buffer = new char[4096];
        int len;
        StringBuilder strBuf = new StringBuilder ();
        while ((len = reader.read (buffer)) > 0)
        {
            strBuf.append (buffer, 0, len);
        }
        return strBuf.toString ();
    }

    public static String[] shiftArgs (String[] args)
    {
        return shiftArgs (args, 1);
    }

    public static String[] shiftArgs (String[] args, int num)
    {
        if (args.length <= num)
        {
            return new String[0];
        }
        int len = args.length - num;
        String[] newArgs = new String[len];
        for (int i = 0; i < len; ++i)
            newArgs[i] = args[i + num];
        return newArgs;
    }

    /**
     * Removes the quotes of an argument from the file argument parser, such
     * as <code>"my file.csv"</code>.  In a name with quotes, <code>\"</code>
     * and <code>\'</code> become the quote.  Other <code>\</code> are kept,
     * so that Windows paths such as <code>\\server\share</code> work.
     *
     * @param   str
     *          the argument.
     * @return  the argument without the quotes.
     */
    public static String unquote (String str)
    {
        if (str.indexOf ('"') < 0 && str.indexOf ('\'') < 0)
            return str;
        StringBuilder builder = new StringBuilder (str.length ());
        char inQuote = 0;
        for (int i = 0; i < str.length (); ++i)
        {
            char ch = str.charAt (i);
            if (ch == '\\' && i < (str.length () - 1))
            {
                char next = str.charAt (i + 1);
                if (next == '"' || next == '\'')
                {
                    builder.append (next);
                    ++i;
                    continue;
                }
            }
            if ((ch == '"' || ch == '\'') && (inQuote == 0 || inQuote == ch))
            {
                inQuote = (inQuote == 0) ? ch : 0;
                continue;
            }
            builder.append (ch);
        }
        return builder.toString ();
    }

    /**
     * Checks if a string has only white spaces.
     *
     * @param   str
     *          the string to check.
     * @return  true if the string is empty or only has white spaces.
     */
    public static boolean isBlank (String str)
    {
        return str.trim ().length () == 0;
    }

    public static String trimEnd (String str)
    {
        if (str == null ||
            str.length () == 0)
            return str;
        if (str.charAt (str.length () - 1) > ' ')
            return str;
        char[] chars = str.toCharArray ();
        int i;
        for (i = chars.length - 1; i >= 0; --i)
        {
            if (chars[i] > ' ')
            {
                break;
            }
        }
        if (i == -1)
            return "";
        return new String (chars, 0, i + 1);
    }

    public static String quoteJavaString (String str)
    {
        StringBuilder builder = new StringBuilder (str.length () + 2);
        builder.append ('"');
        for (int i = 0; i < str.length (); ++i)
        {
            char ch = str.charAt (i);
            switch (ch)
            {
                case '"':
                    builder.append ("\\\"");
                    break;
                case '\\':
                    builder.append ("\\\\");
                    break;
                case '\n':
                    builder.append ("\\n");
                    break;
                case '\r':
                    builder.append ("\\r");
                    break;
                case '\t':
                    builder.append ("\\t");
                    break;
                default:
                    builder.append (ch);
                    break;
            }
        }
        builder.append ('"');
        return builder.toString ();
    }

    /**
     * Evaluate a string using the default script engine.
     *
     * @param   str
     *          the string to be evaluated.
     * @param   interpreter
     *          the interpreter.
     * @param   display
     *          the display object
     * @return  the evaluation result.
     */
    public static String eval (String str, JaqyInterpreter interpreter)
    {
        ScriptEngine engine = interpreter.getScriptEngine ();
        try
        {
            Object value = engine.eval (str);
            if (value == null)
                return "";
            return value.toString ();
        }
        catch (Throwable t)
        {
            interpreter.handleError (t);
        }
        return "";
    }

    public static boolean getOnOffState (String state, String field)
    {
        if ("on".equals (state))
            return true;
        else if ("off".equals (state))
            return false;
        else
            throw new IllegalArgumentException ("invalid value for " + field + ": " + state);
    }

    public static String stripQuote (String str, char quoteChar)
    {
        if (str.length () < 2)
            return str;
        if (str.charAt (0) != quoteChar)
            return str;
        int len = str.length ();
        if (str.charAt (len - 1) != quoteChar)
            return str;

        char[] chars = new char[str.length () - 2];
        int pos = 0;

        for (int i = 1; i < len - 1; ++i)
        {
            char ch = str.charAt (i);
            if (ch != quoteChar)
                chars[pos++] = ch;
            else
                chars[pos++] = str.charAt (++i);
        }
        return new String (chars, 0, pos);
    }

    public static String[] parseArgs (CommandArgumentType argType, String arguments, JaqyInterpreter interpreter)
    {
        String[] args = null;
        switch (argType)
        {
            case none:
                args = new String[1];
                args[0] = arguments;
                break;
            case file:
            {
                CommandParser parser = CommandParser.getFileParser ();
                args = parser.parse (arguments);
                break;
            }
            case sql:
            {
                CommandParser parser = CommandParser.getSQLParser ();
                args = parser.parse (arguments);
                break;
            }
        }
        return args;
    }

    public static boolean isAscii (String str)
    {
        char[] chars = str.toCharArray ();
        for (int i = 0; i < chars.length; ++i)
        {
            if (chars[i] > 127)
                return false;
        }
        return true;
    }

    /**
     * Get the string representation of a database object.
     *
     * Note that it frees the object if applicable.
     *
     * @param  o
     *         The database object for a particular column.
     * @return The length of the string representation of the object.
     *         -1 if the object is null.
     * @throws SQLException
     *         In case of error.
     */
    public static String getDbObjectString (Object o) throws SQLException
    {
        if (o == null)
        {
            return null;
        }
        if (o instanceof Clob)
        {
            Clob c = (Clob)o;
            String str = c.getSubString (1, (int)c.length ());
            c.free ();
            return str;
        }
        if (o instanceof Blob)
        {
            Blob b = (Blob)o;
            byte[] bytes = b.getBytes (1, (int)b.length ());
            b.free ();
            return getHexString (bytes);
        }
        if (o instanceof SQLXML)
        {
            String value = ((SQLXML)o).getString ();
            ((SQLXML)o).free ();
            return value;
        }
        return o.toString ();
    }

    /**
     * Get the length of the string representation of a database object.
     *
     * Note that it does not free the object.
     *
     * @param  o
     *         The database object for a particular column.
     * @return The length of the string representation of the object.
     *         -1 if the object is null.
     * @throws SQLException
     *         In case of error.
     */
    public static long getDbObjectStringLength (Object o) throws SQLException
    {
        if (o == null)
        {
            return -1;
        }
        if (o instanceof Clob)
        {
            return ((Clob)o).length ();
        }
        if (o instanceof Blob)
        {
            return ((Blob)o).length () * 2;
        }
        if (o instanceof SQLXML)
        {
            return ((SQLXML)o).getString ().length ();
        }
        return o.toString ().length ();
    }
}
