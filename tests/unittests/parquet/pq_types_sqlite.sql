--------------------------------------------------------------------------
-- import a Parquet file from another program into SQLite
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:
.format csv

.import pq data/types.parquet
.importschema -s
.importtable ParquetTypes
SELECT * FROM ParquetTypes ORDER BY a;
DROP TABLE ParquetTypes;

-- keep the fraction of a second, and use a column twice
CREATE TABLE ParquetTimes
(
	a  INTEGER,
	c1 TIME,
	c2 TIMESTAMP,
	c3 TIMESTAMP,
	c4 TIMESTAMP,
	b1 BLOB,
	b2 BLOB
);
.import pq data/types.parquet
INSERT INTO ParquetTimes VALUES ({{a}}, {{t}}, {{ts}}, {{tsn}}, {{tz}}, {{b}}, {{b}});
SELECT * FROM ParquetTimes ORDER BY a;
DROP TABLE ParquetTimes;

.close
