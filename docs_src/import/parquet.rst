pq
^^

This feature requires ``jaqy-avro`` plugin.  It imports
`Apache Parquet <https://parquet.apache.org/documentation/latest/>`__
files.

This importer supports both positional and name based loading.

It also supports schema discovery when there is at least a single record.
The current simple implementation requires the entire file to be scanned.

.. note::

	* The compression codec is automatically detected.  See
	  `Parquet exporter <../export/parquet.html>`__ for more information.
	* The input path must be a file path.

Data Types
**********

The following types are supported for files from other programs.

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
| 32-bit unsigned integer  | BIGINT                                       |
+--------------------------+----------------------------------------------+
| 64-bit unsigned integer  | DECIMAL(20,0)                                |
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

	.import pq myfile.parquet.snappy
	.importtable MyTable

See Also
********

* `Apache Parquet <https://parquet.apache.org/documentation/latest/>`__
