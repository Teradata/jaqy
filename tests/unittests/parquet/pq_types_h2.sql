--------------------------------------------------------------------------
-- import a Parquet file from another program into H2
--------------------------------------------------------------------------
.run ../common/h2_setup.sql
.format csv

.import pq data/types.parquet
.importschema -s
.importtable ParquetTypes
SELECT * FROM ParquetTypes ORDER BY 1;
DROP TABLE ParquetTypes;

-- keep the fraction of a second, and use a column twice.  A number column
-- gets the number in the file.
CREATE TABLE ParquetTimes
(
	a  INTEGER,
	c1 TIME(6),
	c2 TIMESTAMP,
	c3 TIMESTAMP(9),
	c4 TIMESTAMP WITH TIME ZONE,
	c5 BIGINT,
	b1 VARBINARY(10),
	b2 VARBINARY(10)
);
.import pq data/types.parquet
INSERT INTO ParquetTimes VALUES ({{a}}, {{t}}, {{ts}}, {{tsn}}, {{tz}}, {{tsm}}, {{b}}, {{b}});
SELECT * FROM ParquetTimes ORDER BY a;
DROP TABLE ParquetTimes;

.close
