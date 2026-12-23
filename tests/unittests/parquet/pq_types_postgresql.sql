--------------------------------------------------------------------------
-- import a Parquet file from another program into PostgreSQL
--------------------------------------------------------------------------
.run ../common/postgresql_setup.sql
SET TIME ZONE '-04:00';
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
	c3 TIMESTAMP,
	c4 TIMESTAMP WITH TIME ZONE,
	c5 BIGINT,
	b1 BYTEA,
	b2 BYTEA
);
.import pq data/types.parquet
INSERT INTO ParquetTimes VALUES ({{a}}, {{t}}, {{ts}}, {{tsn}}, {{tz}}, {{tsm}}, {{b}}, {{b}});
SELECT * FROM ParquetTimes ORDER BY a;
DROP TABLE ParquetTimes;

.close
