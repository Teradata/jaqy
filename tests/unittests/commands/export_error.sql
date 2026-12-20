--------------------------------------------------------------------------
-- A failed export does not leave a partial file.
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:exporterrorDB;create=true

CREATE TABLE MyTable (a INTEGER, c BLOB);
INSERT INTO MyTable VALUES (1, NULL), (2, NULL), (3, NULL), (4, NULL);

-- The query has an error at the 3rd row.
.export csv file1.csv
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.export json file1.json
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.export json -f bson file1.bson
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.export excel file1.xlsx
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.os echo file1.*

-- The SQL has an error, so there is nothing to export.
.export csv file1.csv
SELECT * FROM NoSuchTable;
.os echo file1.*

-- It replaces the previous export, including for the same file.
.export csv file2.csv
.export csv file1.csv
.export csv file1.csv
SELECT a FROM MyTable ORDER BY a;
.os echo file1.* file2.*
.os cat file1.csv

-- A pipe is the same
.export pipe
SELECT a, 10 / (5 - a) AS b FROM MyTable;
.import pipe
.importtable MyTable2
SELECT * FROM MyTable2 ORDER BY a;

.close
.os rm -f file1.csv
