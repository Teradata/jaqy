Exit Code
=========

If `.exit <command/exit.html>`__ command is run without specifying an exit
code, one of the following exit code is generated.

+------+---------------------------------------------------------------+
| Code | Meaning                                                       |
+======+===============================================================+
| 0    | Indicates no errors.                                          |
+------+---------------------------------------------------------------+
| 1    | Indicates command line option error.                          |
+------+---------------------------------------------------------------+
| 2    | Indicates having SQL exceptions.                              |
+------+---------------------------------------------------------------+
| 4    | Indicates having Jaqy command errors.                         |
+------+---------------------------------------------------------------+
| 6    | Indicates having both Jaqy command errors and SQL exceptions. |
+------+---------------------------------------------------------------+

SQL exceptions are displayed as ``-- failure``, and the other errors are
displayed as ``-- error``.  It does not matter whether the error is from a SQL
statement or a command.  For example, ``.open`` can have a SQL exception if it
cannot connect to the database.
