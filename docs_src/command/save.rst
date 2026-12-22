.save
-----

``.save`` is used to make a copy of the current ResultSet being printed to a
variable named 'save'.

The rows are kept in memory.  If they use more than an eighth of the Java
heap, they are kept in a temporary file instead.  The values are the same in
both cases.

If the SQL has an error, nothing is saved, including from the following SQL.

Example
~~~~~~~

.. code-block:: text

	-- list tables in the current schema and save it
	.project TABLE_CAT, TABLE_NAME
	.save
	.list

	-- drop these tables
	.repeat ${save.size()}
	DROP TABLE `${save.get (iteration, 1)}`.`${save.get (iteration, 2)}`;
