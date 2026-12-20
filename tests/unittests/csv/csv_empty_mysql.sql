--------------------------------------------------------------------------
-- CSV empty cells and N/A values
--------------------------------------------------------------------------
.run ../common/mysql_setup.sql
CREATE DATABASE SchemaDB;
USE SchemaDB;

.import csv -h lib/empty_cell.csv
.importschema
.importtable SchemaTable1
SELECT a, b, CONCAT ('[', c, ']') AS c FROM SchemaTable1 ORDER BY a;

-- text column.  N/A values are not filtered
.import csv -h lib/na_cell.csv
.importtable SchemaTable2
SELECT * FROM SchemaTable2 ORDER BY a;

-- number column
.import csv -h -f lib/na_cell.csv
.importtable SchemaTable3
SELECT * FROM SchemaTable3 ORDER BY a;

-- custom N/A values.  The default ones are not filtered
.import csv -h -v ? lib/custom_na.csv
.importtable SchemaTable4
SELECT a, b, CONCAT ('[', c, ']') AS c FROM SchemaTable4 ORDER BY a;

DROP TABLE SchemaTable1;
DROP TABLE SchemaTable2;
DROP TABLE SchemaTable3;
DROP TABLE SchemaTable4;
DROP DATABASE SchemaDB;
