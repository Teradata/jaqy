--------------------------------------------------------------------------
-- .sort with numbers of different types in one column
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:

-- SQLite gives an Integer or a Double for each value.
CREATE TABLE MyTable (a);
INSERT INTO MyTable VALUES (10);
INSERT INTO MyTable VALUES (9.5);
INSERT INTO MyTable VALUES (100);
INSERT INTO MyTable VALUES (2);
INSERT INTO MyTable VALUES (NULL);

.sort a
SELECT a FROM MyTable;
.sort a DESC
SELECT a FROM MyTable;

DROP TABLE MyTable;
.close
