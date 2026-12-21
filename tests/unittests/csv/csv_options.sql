--------------------------------------------------------------------------
-- CSV options in any order, and quoted file names
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:

CREATE TABLE MyTable (a INTEGER, b VARCHAR(20));
INSERT INTO MyTable VALUES (1, 'x y');
INSERT INTO MyTable VALUES (2, 'z');

-- -t applies before -d, and quotes are not part of the file name.
.export csv -d | -t default "my file.csv"
SELECT * FROM MyTable ORDER BY a;
.os cat "my file.csv"
DELETE FROM MyTable;

-- -t applies before -h and -d, whatever their order.
.import csv -h -t default lib/import1.csv
.importschema
.import csv -d| -t default lib/import3.csv
.importschema
.import csv -h -d | -t default 'my file.csv'
.importschema
INSERT INTO MyTable VALUES (?, ?);
SELECT * FROM MyTable ORDER BY a;

DROP TABLE MyTable;
.close
.os rm -f "my file.csv"
