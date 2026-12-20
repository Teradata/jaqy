--------------------------------------------------------------------------
-- CSV empty cells and N/A values
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:schemaDB;create=true

.import csv -h lib/empty_cell.csv
.importschema
.importtable SchemaTable1
SELECT "a", "b", '[' || "c" || ']' AS c FROM SchemaTable1 ORDER BY "a";

-- text column.  N/A values are not filtered
.import csv -h lib/na_cell.csv
.importtable SchemaTable2
SELECT * FROM SchemaTable2 ORDER BY "a";

-- number column
.import csv -h -f lib/na_cell.csv
.importtable SchemaTable3
SELECT * FROM SchemaTable3 ORDER BY "a";

-- custom N/A values.  The default ones are not filtered
.import csv -h -v ? lib/custom_na.csv
.importtable SchemaTable4
SELECT "a", "b", '[' || "c" || ']' AS c FROM SchemaTable4 ORDER BY "a";

-- existing table
DELETE FROM SchemaTable1;
.import csv -h lib/empty_cell.csv
INSERT INTO SchemaTable1 VALUES (?, ?, ?);
SELECT "a", "b", '[' || "c" || ']' AS c FROM SchemaTable1 ORDER BY "a";

DROP TABLE SchemaTable1;
DROP TABLE SchemaTable2;
DROP TABLE SchemaTable3;
DROP TABLE SchemaTable4;
