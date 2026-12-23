avro
^^^^

This feature requires ``jaqy-avro`` plugin.

AVRO importer supports both positional and name based loading.

It also supports schema discovery.  The current simple implementation requires
the entire file to be scanned.

.. note::

	* The compression codec is automatically detected.
	* The input path must be a file path.
	* A file that is not complete has an error.  The rows before the
	  missing part may have been imported.

Data Types
**********

The logical types of AVRO files from other programs are supported.

+--------------------------+----------------------------------------------+
| Type in the File         | Imported as                                  |
+==========================+==============================================+
| decimal                  | DECIMAL, with the precision and scale        |
+--------------------------+----------------------------------------------+
| date                     | DATE                                         |
+--------------------------+----------------------------------------------+
| time                     | TIME                                         |
+--------------------------+----------------------------------------------+
| timestamp                | TIMESTAMP                                    |
+--------------------------+----------------------------------------------+

.. note::

	* Some timestamps are marked as UTC in the file.  They are imported with
	  the UTC time zone into a column with a time zone, such as
	  ``TIMESTAMPTZ`` of PostgreSQL.  Other columns get the UTC time.

	* ``.importtable`` creates the table using the default ``TIME`` and
	  ``TIMESTAMP`` types of the database, which may not keep the fraction of
	  a second.  For instance, ``DATETIME`` of MySQL is rounded to a second.
	  To keep it, create the table first, and use an ``INSERT`` statement.

	* A number column gets the number in the file for a date, time or
	  timestamp, such as the number of days since 1970-01-01.

Example
*******

.. code-block:: sql

	.import avro myfile.avro
	.importtable mytable

See Also
********

* `AVRO Specification <http://avro.apache.org/docs/current/spec.html>`__
