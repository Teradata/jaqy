excel
^^^^^

Excel exporter has the following features

* Column names are exported as the first row / column.  Freeze pane
  is enabled.
* DECIMAL formats are kept.
* DATE / TIME / TIMESTAMP values are formatted using ANSI format.  Subseconds are not displayed.
* A worksheet can have 1048576 rows, including the column names.  If there are
  more, the rest of the rows go to more worksheets.  For example, if the name
  is ``MyTable``, the next one is ``MyTable (2)``.

Options
*******

.. code-block:: text

  -n,--name <arg>   specifies the worksheet name
  -s,--swap         dumps the data horizontally

.. note::

	* Most behaviors are similar to that of `csv <csv.html>`__ exporter.
	* Dumping the data horizontally has a limit of 16384 columns, including the
	  column names.  The rest of the rows go to more worksheets as well.

Example
*******

.. code-block:: sql

	.export excel -n MyTable mytable.xlsx
	SELECT * FROM MyTable ORDER BY 1;
