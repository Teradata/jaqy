--------------------------------------------------------------------------
-- A failed export does not leave a partial file.
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:avro_export_errorDB;create=true

CREATE TABLE MyTable (a INTEGER);
INSERT INTO MyTable VALUES (1), (2), (3), (4);

-- The query has an error at the 3rd row.
.export avro file_error.avro
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.export avro -c deflate file_error.avro
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.os echo file_error.*

-- The same file can be used afterward.
.export avro file_error.avro
SELECT a, 10 / (5 - a) AS b FROM MyTable;
.import avro file_error.avro
.importtable MyTable2
SELECT * FROM MyTable2 ORDER BY a;

.close
.os rm -f file_error.avro
