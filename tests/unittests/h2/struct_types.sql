--------------------------------------------------------------------------
-- test H2 structured data types
--------------------------------------------------------------------------
.run ../common/h2_setup.sql
.debug resultset on

CREATE TABLE StructTable
(
	a  INTEGER,
	c1 ROW(x INTEGER, y VARCHAR(10)),
	c2 ROW(x INTEGER, z INTEGER ARRAY),
	c3 ROW(r ROW(x INTEGER, b VARBINARY(4)), d DATE)
);
.format table
.desc StructTable
.desc -s StructTable

INSERT INTO StructTable VALUES (1, ROW(1, 'a'), ROW(1, ARRAY[2, 3]), ROW(ROW(1, X'deadbeef'), DATE '2001-02-03'));
INSERT INTO StructTable VALUES (2, ROW(NULL, NULL), ROW(1, NULL), ROW(NULL, NULL));
INSERT INTO StructTable VALUES (3, NULL, NULL, NULL);

.format table
SELECT * FROM StructTable ORDER BY a;
.format csv
SELECT * FROM StructTable ORDER BY a;
.format json -p on
SELECT * FROM StructTable ORDER BY a;

DROP TABLE StructTable;

.close
