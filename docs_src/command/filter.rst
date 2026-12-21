.filter
-------

``.filter`` does client side ResultSet filtering using predicates.

If `.limit <limit.html>`__ is used, then the filtering is only applied to the
rows retrieved.

Since the rows are filtered when they are retrieved, it does not cost extra
memory.

The filtering predicates are removed after being used.  With
`.repeat <repeat.html>`__, they are used in each iteration.

Syntax
~~~~~~

The syntax is basically similar to WHERE clause.

Besides the usual ``AND``, ``OR``, ``<``, ``<=``, ``=``, ``>=``, ``>``
operators.  The following operators are also supported.

* ``BETWEEN <num> AND <num>``
* ``< ANY ( ... )``, ``< SOME ( ... )``, ``< ALL ( ... )`` etc
* ``IN ( ... )``
* ``LIKE 'regex'``.  The regex here is in JavaScript syntax.
* ``IS NULL`` and ``IS NOT NULL``

As in SQL, a comparison with NULL, such as ``a < 3`` or ``b <> 'x'``, is not
true, so it does not keep a row whose value is NULL.

In a string such as ``'x\y'``, ``\`` is an ordinary character.  To use ``'``
in a string, write ``''``.

JavaScript function calls are supported as well.

Example
~~~~~~~

.. code-block:: text

	.filter a > 10 AND b < 100
	SELECT * FROM MyTable ORDER BY a;

See Also
~~~~~~~~

* `.limit <limit.html>`__
* `.project <project.html>`__
* `.sort <sort.html>`__
