--------------------------------------------------------------------------
-- The settings for a single query: .filter, .sort, .project, .limit,
-- .repeat, .save, .export and .import.
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:querysettingsDB;create=true

CREATE TABLE MyTable (a INTEGER, b INTEGER);
INSERT INTO MyTable VALUES (1, 30), (2, 20), (3, 10);

-- they are used in each iteration, and only for one query
.repeat 2
.filter a > 1
.sort b
.project B, A AS c
SELECT * FROM MyTable;
SELECT * FROM MyTable ORDER BY a;

-- .exec uses them as well, and does not leave them for the next query
.repeat 2
.limit 1
.exec
SELECT a FROM MyTable ORDER BY a
.end exec
SELECT a FROM MyTable ORDER BY a;

-- the same if .exec has an error
.repeat 2
.limit 1
.exec
SELECT a FROM NoSuchTable
.end exec
SELECT a FROM MyTable ORDER BY a;

-- repeat the previous query
.limit 1
.# 2
SELECT a FROM MyTable ORDER BY a;

-- an unknown column
.sort nosuchcolumn
.desc MyTable
SELECT a FROM MyTable ORDER BY a;

-- .save is not for the query after an error
.save
SELECT a FROM NoSuchTable;
SELECT a FROM MyTable ORDER BY a;
.eval interpreter.println (typeof save)

-- .export and .save are kept for the query with a result
.export csv file1.csv
.save
INSERT INTO MyTable VALUES (4, 0);
SELECT a FROM MyTable ORDER BY a;
.os cat file1.csv
.eval interpreter.println (save.size () + " rows, the last one is " + save.get (4, 1))

-- an error in .importtable does not affect the following queries
.set autocommit off
.import csv -h file1.csv
.importtable MyTable
.set autocommit
.import
INSERT INTO MyTable VALUES (5, 5);
SELECT a FROM MyTable ORDER BY a;
.rollback
SELECT a FROM MyTable ORDER BY a;
.commit

.close
.os rm -f file1.csv
