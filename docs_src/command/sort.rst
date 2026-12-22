.sort
-----

``.sort`` does client side ResultSet sorting.

If `.limit <limit.html>`__ is used, then sorting is only applied to the rows
retrieved.

The sorting configuration is removed after the SQL query.  With
`.repeat <repeat.html>`__, it is used in each iteration.

.. note::

	The sorting requires a copy of all the rows.  If they use more than an
	eighth of the Java heap, they are sorted using temporary files, which need
	up to three times the space of the rows.  For large ResultSets, ``ORDER BY``
	in the SQL is usually faster.

Syntax
~~~~~~

The syntax is basically similar to ``ORDER BY`` clause.  You can specify the
column either by its column position, or by its name.

Example
~~~~~~~

.. code-block:: text

	-- do descending sort on the 2nd column, then ascending sort on the 1st column 
	.sort 2 DESC, 1 ASC
	SELECT * FROM MyTable ORDER BY a;

See Also
~~~~~~~~

* `.filter <filter.html>`__
* `.limit <limit.html>`__
* `.project <project.html>`__
