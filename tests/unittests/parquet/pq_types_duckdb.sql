--------------------------------------------------------------------------
-- import a Parquet file from another program into DuckDB
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql
SET TimeZone='America/New_York';
.format csv

.import pq data/types.parquet
.importschema -s
.importtable ParquetTypes
SELECT * FROM ParquetTypes ORDER BY a;
DROP TABLE ParquetTypes;

-- keep the fraction of a second, and use a column twice.  A number column
-- gets the number in the file.
CREATE TABLE ParquetTimes
(
	a  INTEGER,
	c1 TIME,
	c2 TIMESTAMP,
	c3 TIMESTAMP_NS,
	c4 TIMESTAMPTZ,
	c5 BIGINT,
	b1 BLOB,
	b2 BLOB
);
.import pq data/types.parquet
INSERT INTO ParquetTimes VALUES ({{a}}, {{t}}, {{ts}}, {{tsn}}, {{tz}}, {{tsm}}, {{b}}, {{b}});
SELECT * FROM ParquetTimes ORDER BY a;
DROP TABLE ParquetTimes;

.close
