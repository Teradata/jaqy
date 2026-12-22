csv
^^^

CSV importer supports both positional and name based loading.  The loading
is stream based and thus can be used to load very large files that do not
fit into the memory.

CSV importer also supports schema discovery.

Options
*******

.. code-block:: text

	  -c,--charset <arg>                                    sets the file
	                                                        character set
	  -d,--delimiter <arg>                                  specifies the
	                                                        delimiter
	  -e,--encoding <arg>                                   specifies the external
	                                                        file character set
	  -f,--nafilter                                         enables N/A value
	                                                        filtering
	  -h,--header                                           indicates the file has
	                                                        a header
	  -j,--clob <arg>                                       specifies the external
	                                                        text file column
	  -k,--blob <arg>                                       specifies the external
	                                                        binary file column
	  -p,--precise                                          Obtain precise decimal
	                                                        points if possible.
	                                                        This option is only
	                                                        meaningful in
	                                                        generating a table
	                                                        schema.  By default,
	                                                        floating values are
	                                                        treated as DOUBLE
	                                                        PRECISION.
	  -r,--rowthreshold <arg>                               sets the number of
	                                                        rows to scan to find
	                                                        the schema.  0 scans
	                                                        all the rows.  The
	                                                        default is 1000 rows,
	                                                        more if there are
	                                                        blank cells, and all
	                                                        the rows if a column
	                                                        has text of different
	                                                        lengths.
	  -t,--type <default | excel | rfc4180 | mysql | tdf>   sets the csv type.
	  -v,--navalues <arg>                                   specifies a comma
	                                                        delimited list of N/A
	                                                        values.  If it is not
	                                                        specified and
	                                                        --nafilter is enabled,
	                                                        then the default list
	                                                        is used.

.. note::

	* Binary types are assumed to be in hexadecimal format.
	* N/A values are converted to NULL.

NULL and N/A Handling
*********************

There are many possible ways to store NULL and N/A values in CSV.  CSV
format provides a ``--nafilter`` and ``--navalues`` options to specify
the list.  If ``--nafilter`` is specified, the default N/A value list
are the following, which
`pandas.read_csv <https://pandas.pydata.org/pandas-docs/stable/generated/pandas.read_csv.html>`__
uses.

		"-1.#IND", "1.#QNAN", "1.#IND", "-1.#QNAN", "#N/A N/A", "#N/A", "N/A", "NA", "#NA", "NULL", "NaN", "-NaN", "nan", "-nan", ""

If neither ``--nafilter`` nor ``--navalues`` is specified, N/A values are
loaded as they are.

An empty cell is always NULL in a number column, since it cannot be a number.
In a character column, it is an empty string unless it is one of the N/A values
being filtered.  The default list has it, but a list specified using
``--navalues`` may not.

.. note::

	MariaDB, MySQL and SQLite JDBC drivers do not give the column types of an
	existing table.  For these databases, empty cells are only converted to NULL
	if `.importtable <../command/importtable.html>`__ creates the table, or
	if ``--nafilter`` is specified.

Schema Detection
****************

CSV importer supports schema discovery which allows
`.importschema <../command/importschema.html>`__ and
`.importtable <../command/importtable.html>`__ to generate database compatible
table information.

The default algorithm for schema detection is the following

* The first 1000 rows are scanned.  Blank cells and N/A values do not count,
  so the scan goes on until each column has 1000 values.
* If a column has text of different lengths, all the rows are scanned to find
  the longest one.

So the default scan can miss a number that comes later, such as the first one
with a decimal point, or one too large for an INTEGER.  The import then fails
or loses data, as described in `Whole Number Columns`_.  To scan all the rows,
use ``-r 0``.

.. code-block:: sql

	.import csv -h -r 0 data.csv
	.importtable MyTable

``-r`` with a positive number scans that many rows.

CSV importer scans most CSV files pretty fast even with full file scan.  100MB
can be scanned and imported in a few seconds.  Of course, your mileage may
vary depending on the disk and network speed.

For files over 100GB, you do want to be slightly careful since it can take
hours to import the data.

* Make sure the server has enough storage.
* The default schema detection algorithm works fine for the data.
* Or just manually specify the import INSERT statement.

Number Types
************

The type of a number column depends on the values found in the scan.

* Whole numbers are INTEGER if they fit, BIGINT if they fit in BIGINT, and
  DECIMAL with enough digits otherwise.
* Numbers with decimal points are DOUBLE.  With ``-p``, they are DECIMAL if
  all of them have the same number of digits after the decimal point.
* If a database's DECIMAL cannot hold that many digits, the column is DOUBLE.
  The limit comes from the JDBC driver, and is 38 digits if the driver does
  not give one.

Whole Number Columns
********************

A number for an INTEGER, or another whole number column, is inserted as it is,
so the database decides what to do if it does not fit.

* A number that is too large is an error in most databases.
* A number with a fraction, such as 1.7, is rounded to 2 by most databases.
  SQL Server cuts it to 1.
* SQLite stores both unchanged.

This is the same for `JSON <json.html>`__.

Example
*******

.. code-block:: sql

	CREATE TABLE MyTable(a INTEGER, b INTEGER);
	-- success. update count = 0
	-- 9/11 - 0 ---------------------------------------------------------------
	-- test csv with header
	.import csv -h lib/import1.csv
	-- 9/12 - 0 ---------------------------------------------------------------

	INSERT INTO MyTable VALUES (?, ?);
	Parameter Count                              2
	  Index                                        1
		Type                                         INTEGER
		SQL Type                                     INTEGER
		Java Class                                   java.lang.Integer
		Precision                                    10
		Scale                                        0
		Nullable                                     1
		Signed                                       Y
		Mode                                         IN
	  Index                                        2
		Type                                         INTEGER
		SQL Type                                     INTEGER
		Java Class                                   java.lang.Integer
		Precision                                    10
		Scale                                        0
		Nullable                                     1
		Signed                                       Y
		Mode                                         IN
	-- success. update count = 1
	-- 10/12 - 0 --------------------------------------------------------------

	SELECT * FROM MyTable ORDER BY a;
	-- success --
	A B
	- -
	1 1
	2 2
	3 3
	4 4
	-- activity count = 4
