--------------------------------------------------------------------------
-- import a Parquet file from another program into MariaDB
--------------------------------------------------------------------------
.run ../common/mariadb_setup.sql
USE vagrant;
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
	c1 TIME(6),
	c2 DATETIME(6),
	c3 DATETIME(6),
	c4 DATETIME(6),
	b1 BLOB,
	b2 BLOB
);
.import pq data/types.parquet
INSERT INTO ParquetTimes VALUES ({{a}}, {{t}}, {{ts}}, {{tsn}}, {{tz}}, {{b}}, {{b}});
SELECT * FROM ParquetTimes ORDER BY a;
DROP TABLE ParquetTimes;

.close
