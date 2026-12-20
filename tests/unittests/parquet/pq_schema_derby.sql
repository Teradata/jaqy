--------------------------------------------------------------------------
-- schema detection needs to check the first row
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:schemaDB;create=true

CREATE TABLE MyTable (a INTEGER, b VARCHAR(50), c VARCHAR(10) FOR BIT DATA);
INSERT INTO MyTable VALUES (1, 'the longest value is in the first row', X'deadbeef');
INSERT INTO MyTable VALUES (2, 'two', X'de');
INSERT INTO MyTable VALUES (3, 'six', X'ad');

.export pq schema1.parquet
SELECT * FROM MyTable ORDER BY a;
.import pq schema1.parquet
.importtable SchemaTable1
SELECT * FROM SchemaTable1 ORDER BY a;

-- just one row
.export pq schema2.parquet
SELECT * FROM MyTable WHERE a = 1;
.import pq schema2.parquet
.importtable SchemaTable2
SELECT * FROM SchemaTable2 ORDER BY a;

DROP TABLE SchemaTable1;
DROP TABLE SchemaTable2;
DROP TABLE MyTable;
.close
.os rm -f schema1.parquet schema2.parquet
