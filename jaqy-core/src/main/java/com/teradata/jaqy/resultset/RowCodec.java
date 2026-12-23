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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.sql.Array;
import java.sql.Date;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.Struct;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;

import com.teradata.jaqy.path.FilePath;

/**
 * Converts rows to bytes and back, so that each value read has the same
 * class and value as the one written.
 * <p>
 * An object that cannot be written, such as an array that belongs to a JDBC
 * driver, is kept in memory, and only its number is written.
 *
 * @author  Heng Yuan
 */
class RowCodec
{
    private final static int NULL = 0;
    private final static int STRING_8 = 1;
    private final static int STRING_16 = 2;
    private final static int INTEGER = 3;
    private final static int LONG = 4;
    private final static int DOUBLE = 5;
    private final static int FLOAT = 6;
    private final static int SHORT = 7;
    private final static int BYTE = 8;
    private final static int TRUE = 9;
    private final static int FALSE = 10;
    private final static int BIGDECIMAL = 11;
    private final static int BIGINTEGER = 12;
    private final static int BYTES = 13;
    private final static int DATE = 14;
    private final static int TIME = 15;
    private final static int TIMESTAMP = 16;
    private final static int CLOB = 17;
    private final static int NCLOB = 18;
    private final static int BLOB = 19;
    private final static int SQLXML = 20;
    private final static int ARRAY = 21;
    private final static int SERIALIZED = 22;
    private final static int OBJECT = 23;
    private final static int TEXTTIME = 24;

    private static class Buffer extends ByteArrayOutputStream
    {
        byte[] getBuffer ()
        {
            return buf;
        }

        @Override
        public void reset ()
        {
            super.reset ();
            // Do not keep the memory of a very large row.
            if (buf.length > RowFile.BLOCK_SIZE)
                buf = new byte[RowFile.BLOCK_SIZE];
        }
    }

    /**
     * Finds the classes of a JDBC driver, which has its own class loader.
     */
    private static class ClassInputStream extends ObjectInputStream
    {
        private final ClassLoader m_loader;

        ClassInputStream (InputStream is, ClassLoader loader) throws IOException
        {
            super (is);
            m_loader = loader;
        }

        @Override
        protected Class<?> resolveClass (ObjectStreamClass desc) throws IOException, ClassNotFoundException
        {
            try
            {
                return Class.forName (desc.getName (), false, m_loader);
            }
            catch (ClassNotFoundException ex)
            {
                return super.resolveClass (desc);
            }
        }
    }

    private final int m_columns;
    private final Buffer m_buffer = new Buffer ();
    private final DataOutputStream m_os = new DataOutputStream (m_buffer);

    /** The objects that are not written, and the files of large LOBs. */
    private final ArrayList<Object> m_objects = new ArrayList<Object> ();
    private final IdentityHashMap<Object, Integer> m_objectIds = new IdentityHashMap<Object, Integer> ();

    /** The classes that can be serialized. */
    private final ArrayList<Class<?>> m_classes = new ArrayList<Class<?>> ();
    /** The number of each class, or -1 if it cannot be serialized. */
    private final HashMap<Class<?>, Integer> m_classIds = new HashMap<Class<?>, Integer> ();

    RowCodec (int columns)
    {
        m_columns = columns;
    }

    /**
     * Estimates the memory a row uses.
     */
    static long getSize (Object[] row)
    {
        long size = 16 + 8L * row.length;
        for (Object o : row)
            size += getSize (o);
        return size;
    }

    private static long getSize (Object o)
    {
        if (o == null || o instanceof Boolean)
            return 0;
        if (o instanceof String)
            return 40 + 2L * ((String)o).length ();
        if (o instanceof BigDecimal)
            return 40 + ((BigDecimal)o).precision ();
        if (o instanceof Number)
            return 24;
        if (o instanceof java.util.Date)
            return 40;
        if (o instanceof byte[])
            return 16 + ((byte[])o).length;
        if (o instanceof CachedClob)
            return 100 + 2L * ((CachedClob)o).getCache ().length ();
        if (o instanceof CachedBlob)
            return 100 + ((CachedBlob)o).getCache ().length;
        if (o instanceof CachedSQLXML)
            return 100 + 2L * ((CachedSQLXML)o).getCache ().length ();
        if (o instanceof CachedArray)
            return 40 + getSize (((CachedArray)o).getElements ());
        // The size of other objects, such as JSON, is only known from the text.
        String str = o.toString ();
        return 100 + (str == null ? 0 : 2L * str.length ());
    }

    /**
     * Converts a row to bytes.  They are in {@link #getBytes} until the next
     * row.
     *
     * @return  the number of bytes
     */
    int encode (Object[] row) throws IOException
    {
        m_buffer.reset ();
        for (Object o : row)
            write (o);
        return m_buffer.size ();
    }

    byte[] getBytes ()
    {
        return m_buffer.getBuffer ();
    }

    Object[] decode (byte[] bytes, int start, int length) throws IOException
    {
        DataInputStream is = new DataInputStream (new ByteArrayInputStream (bytes, start, length));
        Object[] row = new Object[m_columns];
        for (int i = 0; i < row.length; ++i)
            row[i] = read (is);
        return row;
    }

    private void write (Object o) throws IOException
    {
        if (o == null)
        {
            m_os.writeByte (NULL);
            return;
        }
        // The class has to be the same, since a JDBC driver can have its own
        // subclass.
        Class<?> c = o.getClass ();
        if (c == String.class)
        {
            writeString ((String)o);
        }
        else if (c == Integer.class)
        {
            m_os.writeByte (INTEGER);
            m_os.writeInt ((Integer)o);
        }
        else if (c == Long.class)
        {
            m_os.writeByte (LONG);
            m_os.writeLong ((Long)o);
        }
        else if (c == Double.class)
        {
            m_os.writeByte (DOUBLE);
            m_os.writeDouble ((Double)o);
        }
        else if (c == Float.class)
        {
            m_os.writeByte (FLOAT);
            m_os.writeFloat ((Float)o);
        }
        else if (c == Short.class)
        {
            m_os.writeByte (SHORT);
            m_os.writeShort ((Short)o);
        }
        else if (c == Byte.class)
        {
            m_os.writeByte (BYTE);
            m_os.writeByte ((Byte)o);
        }
        else if (c == Boolean.class)
        {
            m_os.writeByte ((Boolean)o ? TRUE : FALSE);
        }
        else if (c == BigDecimal.class)
        {
            BigDecimal d = (BigDecimal)o;
            m_os.writeByte (BIGDECIMAL);
            m_os.writeInt (d.scale ());
            writeBytes (d.unscaledValue ().toByteArray ());
        }
        else if (c == BigInteger.class)
        {
            m_os.writeByte (BIGINTEGER);
            writeBytes (((BigInteger)o).toByteArray ());
        }
        else if (c == byte[].class)
        {
            m_os.writeByte (BYTES);
            writeBytes ((byte[])o);
        }
        else if (c == Date.class)
        {
            m_os.writeByte (DATE);
            m_os.writeLong (((Date)o).getTime ());
        }
        else if (c == Time.class)
        {
            m_os.writeByte (TIME);
            m_os.writeLong (((Time)o).getTime ());
        }
        else if (c == TextTime.class)
        {
            m_os.writeByte (TEXTTIME);
            m_os.writeLong (((Time)o).getTime ());
            writeString (o.toString ());
        }
        else if (c == Timestamp.class)
        {
            m_os.writeByte (TIMESTAMP);
            m_os.writeLong (((Timestamp)o).getTime ());
            m_os.writeInt (((Timestamp)o).getNanos ());
        }
        else if (o instanceof CachedClob)
        {
            CachedClob clob = (CachedClob)o;
            m_os.writeByte (o instanceof CachedNClob ? NCLOB : CLOB);
            m_os.writeLong (clob.getLength ());
            writeString (clob.getCache ());
            writeFile (clob.releaseFile ());
        }
        else if (o instanceof CachedBlob)
        {
            CachedBlob blob = (CachedBlob)o;
            m_os.writeByte (BLOB);
            m_os.writeLong (blob.length ());
            writeBytes (blob.getCache ());
            writeFile (blob.releaseFile ());
        }
        else if (o instanceof CachedSQLXML)
        {
            CachedSQLXML xml = (CachedSQLXML)o;
            m_os.writeByte (SQLXML);
            m_os.writeInt (xml.getLength ());
            writeString (xml.getCache ());
            writeFile (xml.releaseFile ());
        }
        else if (o instanceof CachedArray)
        {
            CachedArray array = (CachedArray)o;
            Object[] elements = array.getElements ();
            m_os.writeByte (ARRAY);
            m_os.writeInt (array.getBaseType ());
            write (array.getBaseTypeName ());
            m_os.writeInt (elements.length);
            for (Object element : elements)
                write (element);
        }
        else
        {
            writeObject (o);
        }
    }

    private Object read (DataInputStream is) throws IOException
    {
        int type = is.readByte ();
        switch (type)
        {
            case NULL:
                return null;
            case STRING_8:
            case STRING_16:
                return readString (is, type);
            case INTEGER:
                return is.readInt ();
            case LONG:
                return is.readLong ();
            case DOUBLE:
                return is.readDouble ();
            case FLOAT:
                return is.readFloat ();
            case SHORT:
                return is.readShort ();
            case BYTE:
                return is.readByte ();
            case TRUE:
                return Boolean.TRUE;
            case FALSE:
                return Boolean.FALSE;
            case BIGDECIMAL:
            {
                int scale = is.readInt ();
                return new BigDecimal (new BigInteger (readBytes (is)), scale);
            }
            case BIGINTEGER:
                return new BigInteger (readBytes (is));
            case BYTES:
                return readBytes (is);
            case DATE:
                return new Date (is.readLong ());
            case TIME:
                return new Time (is.readLong ());
            case TEXTTIME:
                return new TextTime (is.readLong (), readString (is, is.readByte ()));
            case TIMESTAMP:
            {
                Timestamp ts = new Timestamp (is.readLong ());
                ts.setNanos (is.readInt ());
                return ts;
            }
            case CLOB:
            case NCLOB:
            {
                long length = is.readLong ();
                String str = readString (is, is.readByte ());
                FilePath file = readFile (is);
                if (type == NCLOB)
                    return new CachedNClob (length, str, file);
                return new CachedClob (length, str, file);
            }
            case BLOB:
            {
                long length = is.readLong ();
                byte[] bytes = readBytes (is);
                return new CachedBlob (length, bytes, readFile (is));
            }
            case SQLXML:
            {
                int length = is.readInt ();
                String str = readString (is, is.readByte ());
                return new CachedSQLXML (length, str, readFile (is));
            }
            case ARRAY:
            {
                int baseType = is.readInt ();
                String baseTypeName = (String)read (is);
                Object[] elements = new Object[is.readInt ()];
                for (int i = 0; i < elements.length; ++i)
                    elements[i] = read (is);
                return new CachedArray (baseType, baseTypeName, elements);
            }
            case SERIALIZED:
            {
                ClassLoader loader = m_classes.get (is.readInt ()).getClassLoader ();
                return deserialize (readBytes (is), loader);
            }
            case OBJECT:
                return m_objects.get (is.readInt ());
            default:
                throw new IOException ("Invalid row data.");
        }
    }

    /**
     * Writes the characters as they are, since a string from a database is
     * not always valid Unicode.
     */
    private void writeString (String str) throws IOException
    {
        int length = str.length ();
        boolean wide = false;
        for (int i = 0; i < length && !wide; ++i)
            wide = str.charAt (i) > 0xff;
        m_os.writeByte (wide ? STRING_16 : STRING_8);
        m_os.writeInt (length);
        if (wide)
            m_os.writeChars (str);
        else
            m_os.write (str.getBytes (StandardCharsets.ISO_8859_1));
    }

    private static String readString (DataInputStream is, int type) throws IOException
    {
        if (type == STRING_8)
            return new String (readBytes (is), StandardCharsets.ISO_8859_1);
        char[] chars = new char[is.readInt ()];
        for (int i = 0; i < chars.length; ++i)
            chars[i] = is.readChar ();
        return new String (chars);
    }

    private void writeBytes (byte[] bytes) throws IOException
    {
        m_os.writeInt (bytes.length);
        m_os.write (bytes);
    }

    private static byte[] readBytes (DataInputStream is) throws IOException
    {
        byte[] bytes = new byte[is.readInt ()];
        is.readFully (bytes);
        return bytes;
    }

    private int getObjectId (Object o)
    {
        Integer id = m_objectIds.get (o);
        if (id == null)
        {
            id = m_objects.size ();
            m_objects.add (o);
            m_objectIds.put (o, id);
        }
        return id;
    }

    private void writeFile (FilePath file) throws IOException
    {
        m_os.writeInt (file == null ? -1 : getObjectId (file));
    }

    private FilePath readFile (DataInputStream is) throws IOException
    {
        int id = is.readInt ();
        return id < 0 ? null : (FilePath)m_objects.get (id);
    }

    private void writeObject (Object o) throws IOException
    {
        Integer id = m_classIds.get (o.getClass ());
        if (id == null || id >= 0)
        {
            byte[] bytes = serialize (o);
            if (id == null)
            {
                id = -1;
                if (bytes != null &&
                    !hasTransient (o.getClass ()) &&
                    isSame (o, bytes))
                {
                    id = m_classes.size ();
                    m_classes.add (o.getClass ());
                }
                m_classIds.put (o.getClass (), id);
            }
            if (bytes != null && id >= 0)
            {
                m_os.writeByte (SERIALIZED);
                m_os.writeInt (id);
                writeBytes (bytes);
                return;
            }
        }
        m_os.writeByte (OBJECT);
        m_os.writeInt (getObjectId (o));
    }

    /**
     * Gets the bytes of an object from a JDBC driver, such as a PostgreSQL
     * JSON value.
     *
     * @return  null if the object cannot be written.
     */
    private static byte[] serialize (Object o)
    {
        // These can depend on the connection.
        if (!(o instanceof Serializable) ||
            o instanceof Array ||
            o instanceof Struct ||
            o instanceof Ref ||
            o instanceof RowId)
            return null;
        try
        {
            ByteArrayOutputStream bos = new ByteArrayOutputStream ();
            ObjectOutputStream os = new ObjectOutputStream (bos);
            os.writeObject (o);
            os.close ();
            return bos.toByteArray ();
        }
        catch (IOException | RuntimeException ex)
        {
            return null;
        }
    }

    private static Object deserialize (byte[] bytes, ClassLoader loader) throws IOException
    {
        try (ObjectInputStream is = new ClassInputStream (new ByteArrayInputStream (bytes), loader))
        {
            return is.readObject ();
        }
        catch (ClassNotFoundException ex)
        {
            throw new IOException (ex);
        }
    }

    /**
     * Checks if an object of a JDBC driver has a field that is lost when it
     * is written.
     */
    private static boolean hasTransient (Class<?> c)
    {
        // The JDK classes, which have no class loader, write such fields
        // themselves.
        for (; c != null && c.getClassLoader () != null; c = c.getSuperclass ())
        {
            for (Field field : c.getDeclaredFields ())
            {
                int modifiers = field.getModifiers ();
                if (Modifier.isTransient (modifiers) && !Modifier.isStatic (modifiers))
                    return true;
            }
        }
        return false;
    }

    /**
     * Checks that an object can be read back.  It is done for the first
     * object of each class.
     */
    private static boolean isSame (Object o, byte[] bytes)
    {
        try
        {
            Object copy = deserialize (bytes, o.getClass ().getClassLoader ());
            String str = o.toString ();
            return copy.getClass () == o.getClass () &&
                   (str == null ? copy.toString () == null : str.equals (copy.toString ()));
        }
        catch (IOException | RuntimeException ex)
        {
            return false;
        }
    }

    /**
     * Deletes the files of the large LOBs.
     */
    void close ()
    {
        for (Object o : m_objects)
        {
            if (o instanceof FilePath)
                ((FilePath)o).delete ();
        }
        m_objects.clear ();
        m_objectIds.clear ();
    }
}
