--------------------------------------------------------------------------
-- Table format with more rows than are scanned for the column widths
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:

CREATE TABLE MyTable (a INTEGER, b VARCHAR(10));
INSERT INTO MyTable VALUES (1, 'x');
INSERT INTO MyTable VALUES (2, 'yy');
INSERT INTO MyTable VALUES (3, 'zzz');
INSERT INTO MyTable VALUES (4, 'w');
INSERT INTO MyTable VALUES (5, 'v');

-- The first two rows set the widths.  All the rows are printed.
.format table -r 2
SELECT * FROM MyTable ORDER BY a;
.format table -r 2 -b on
SELECT * FROM MyTable ORDER BY a;

-- .limit with fewer, the same and more rows than are scanned
.format table -r 2 -b off
.limit 1
SELECT * FROM MyTable ORDER BY a;
.limit 2
SELECT * FROM MyTable ORDER BY a;
.limit 4
SELECT * FROM MyTable ORDER BY a;

-- -r 0 scans all the rows
.format table -r 0
SELECT * FROM MyTable ORDER BY a;

-- .save keeps all the rows after printing them
.format table -r 2
.save
SELECT * FROM MyTable ORDER BY a;
.eval var n = 0; while (save.next ()) ++n; print (n);

-- A number wider than the column is not cut, but text is.
CREATE TABLE WideTable (id INTEGER, a INTEGER, b DECIMAL(10,2), c VARCHAR(20));
INSERT INTO WideTable VALUES (1, 1, 1.5, 'abc');
INSERT INTO WideTable VALUES (2, -3000000, 12345.25, 'abcdefgh');
INSERT INTO WideTable VALUES (3, NULL, NULL, NULL);
.format table -r 1
SELECT a, b, c, a FROM WideTable ORDER BY id;
.format table -r 1 -b on
SELECT a, b, c, a FROM WideTable ORDER BY id;
.format table -b off -r 0
SELECT a, b, c, a FROM WideTable ORDER BY id;

.format table -r 1000
DROP TABLE WideTable;
DROP TABLE MyTable;
.close
