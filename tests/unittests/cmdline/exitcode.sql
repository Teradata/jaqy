--------------------------------------------------------------------------
-- exit code test.  Each section is run separately.
--------------------------------------------------------------------------

-- section no error
SELECT 1 AS a;

-- section SQL exception
SELECT * FROM NoSuchTable;

-- section command error
.nosuchcommand

-- section both
SELECT * FROM NoSuchTable;
.nosuchcommand

-- section open
.close
.open sqlite:/nosuchdirectory/test.db

-- section print
.sort nosuchcolumn
SELECT 1 AS a;

-- section export, the second result should be displayed
.export json /dev/null
.sort nosuchcolumn
SELECT 1 AS a;
SELECT 2 AS b;

-- section command print
.sort nosuchcolumn
.info catalog

-- section if
.if nosuchvariable > 0
SELECT 1 AS a;
.end if

-- section exec
.exec
SELECT * FROM NoSuchTable
.end exec

-- section error handler, both errors should be displayed
.handler error nosuchvariable + message
SELECT * FROM NoSuchTable;
SELECT 1 AS a;

-- section last statement without a semicolon
SELECT 1 AS a;
SELECT 2 AS b

-- section .if without .end if
.if 1 == 1
SELECT 1 AS a;
