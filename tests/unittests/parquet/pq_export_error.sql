--------------------------------------------------------------------------
-- A failed export does not leave a partial file.
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:pq_export_errorDB;create=true

CREATE TABLE MyTable (a INTEGER);
INSERT INTO MyTable VALUES (1), (2), (3), (4);

-- The query has an error at the 3rd row.
.export pq file_error.parquet
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.export pq -r 1 -c zstd file_error.parquet
SELECT a, 10 / (3 - a) AS b FROM MyTable;

.os echo file_error.*

-- The same file can be used afterward.
.export pq file_error.parquet
SELECT a, 10 / (5 - a) AS b FROM MyTable;
.import pq file_error.parquet
.importtable MyTable2
SELECT * FROM MyTable2 ORDER BY a;

.close
.os rm -f file_error.parquet
