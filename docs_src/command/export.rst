.export
-------

This command exports the next ResultSet from the database.

If there is an error in the SQL or in writing the file, the export is canceled
and the partial file is deleted.  With Amazon S3 and Azure, nothing is uploaded,
and an existing object of the same name is not changed.

Except for Parquet, an existing local file is overwritten when ``.export`` is
executed.  So it is lost even if the SQL has an error afterward.

Syntax
~~~~~~

.. code-block:: text

	usage .export [type] [type options] [path]

The followings are the currently supported export types.

* `avro <../export/avro.html>`__
* `csv <../export/csv.html>`__
* `json <../export/json.html>`__
* `pipe <../export/pipe.html>`__

Example
~~~~~~~

.. code-block:: sql

	.export csv -c utf-8 file1.csv
	SELECT * FROM MyTable ORDER BY a;

See Also
~~~~~~~~

* `.import <import.html>`__
