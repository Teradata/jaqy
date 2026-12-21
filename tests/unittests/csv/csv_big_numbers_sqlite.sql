--------------------------------------------------------------------------
-- Schema discovery of numbers too big for INTEGER
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:
.format table

-- b is BIGINT, c and d are DECIMAL.  e and f are DECIMAL if the database
-- has a DECIMAL that large, and DOUBLE otherwise.
.import csv -h lib/big_numbers.csv
.importschema
.importtable BigTable
.desc BigTable
SELECT * FROM BigTable ORDER BY 1;
DROP TABLE BigTable;

-- With -p, g is DECIMAL if the database has a DECIMAL that large.
.import csv -h -p lib/big_numbers.csv
.importschema
.importtable BigTable
SELECT * FROM BigTable ORDER BY 1;
DROP TABLE BigTable;

.close
