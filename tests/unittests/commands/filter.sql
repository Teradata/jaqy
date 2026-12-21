--------------------------------------------------------------------------
-- .filter command test
--------------------------------------------------------------------------
.help filter
.filter

.run ../common/postgresql_setup.sql

CREATE TABLE MyTable (a INTEGER, b VARCHAR(10000));

INSERT INTO MyTable VALUES (1, 'POINT(1 1)');
.repeat 4
INSERT INTO MyTable
SELECT a + (SELECT MAX(a) FROM MyTable),
       'POINT(' || (a + (SELECT MAX(a) FROM MyTable)) || ' ' || (a + (SELECT MAX(a) FROM MyTable)) || ')'
FROM MyTable;

INSERT INTO MyTable
SELECT a + (SELECT MAX(a) FROM MyTable),
       b
FROM MyTable;

UPDATE MyTable SET b = NULL WHERE a % 2 = 0;

-- unfiltered
SELECT * FROM MyTable ORDER BY a;

.filter

-- various filters
.filter a > 3 and a < 10
SELECT * FROM MyTable ORDER BY a;
.filter a between 3 and 10
SELECT * FROM MyTable ORDER BY a;

.filter a = 3 and b LIKE 'point'
SELECT * FROM MyTable ORDER BY a;
.eval interpreter.setCaseInsensitive (true)
.filter a = 3 and b LIKE 'point'
SELECT * FROM MyTable ORDER BY a;

.filter a < ANY (2, 3, 4)
SELECT * FROM MyTable ORDER BY a;
-- SOME is the same as ANY
.filter a < SOME (2, 3, 4)
SELECT * FROM MyTable ORDER BY a;
.filter a < ALL (2, 3, 4)
SELECT * FROM MyTable ORDER BY a;

.eval var myfunc = function(a,b) { return a + b; }
.filter a > myfunc(3,4) and a < 10
SELECT * FROM MyTable ORDER BY a;

-- A comparison with NULL is not true, as in SQL.
CREATE TABLE NullTable (a INTEGER, b VARCHAR(10));
INSERT INTO NullTable VALUES (1, 'x');
INSERT INTO NullTable VALUES (NULL, NULL);
INSERT INTO NullTable VALUES (3, 'z');
INSERT INTO NullTable VALUES (4, 'x\y');
.filter a < 3
SELECT * FROM NullTable ORDER BY a;
.filter a <> 1
SELECT * FROM NullTable ORDER BY a;
.filter b <> 'x'
SELECT * FROM NullTable ORDER BY a;
.filter a IN (1, 3)
SELECT * FROM NullTable ORDER BY a;
.filter a IS NULL
SELECT * FROM NullTable ORDER BY a;

-- A backslash in a string is not an escape.
.filter b = 'x\y'
SELECT * FROM NullTable ORDER BY a;
DROP TABLE NullTable;

DROP TABLE MyTable;

.close
