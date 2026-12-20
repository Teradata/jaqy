--------------------------------------------------------------------------
-- test DuckDB various array data types
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql
.debug resultset on

CREATE TABLE NumArray
(
	a  INTEGER,
	c1 BOOLEAN[],
	c2 SMALLINT[],
	c3 INTEGER[],
	c4 INTEGER[3],
	c5 BIGINT[],
	c6 HUGEINT[],
	c7 FLOAT[],
	c8 DOUBLE[],
	c9 DECIMAL(31,2)[]
);
.format table
.desc NumArray
.desc -s NumArray

INSERT INTO NumArray VALUES (1, [TRUE, FALSE], [-12345, NULL], [-123456789, 123456789], [1, 2, 3], [-1234567890], [-12345678901234567890], [-1234.5], [-4.5e15], [-12345678901234567890123456789.01]);
INSERT INTO NumArray VALUES (2, [], [], [NULL], [4, NULL, 6], [1234567890], [12345678901234567890], [1234.5], [4.5e15], [1.23]);
INSERT INTO NumArray VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM NumArray ORDER BY a;
.format csv
SELECT * FROM NumArray ORDER BY a;
.format json -p on
SELECT * FROM NumArray ORDER BY a;

DROP TABLE NumArray;

CREATE TABLE StrArray
(
	a  INTEGER,
	c1 VARCHAR[],
	c2 BLOB[],
	c3 UUID[]
);
.format table
.desc StrArray
.desc -s StrArray

INSERT INTO StrArray VALUES (1, ['aa', NULL], ['\xDE\xAD'::BLOB, NULL], ['12345678-1234-1234-1234-123456789abc']);
INSERT INTO StrArray VALUES (2, [''], ['\xFA\xCE'::BLOB], []);
INSERT INTO StrArray VALUES (3, NULL, NULL, NULL);

.format table
SELECT * FROM StrArray ORDER BY a;
.format csv
SELECT * FROM StrArray ORDER BY a;
.format json -p on
SELECT * FROM StrArray ORDER BY a;

DROP TABLE StrArray;

CREATE TABLE TimeArray
(
	a  INTEGER,
	c1 DATE[],
	c2 TIME[],
	c3 TIMESTAMP[],
	c4 TIMESTAMPTZ[]
);
.format table
.desc TimeArray
.desc -s TimeArray

INSERT INTO TimeArray VALUES (1, ['2001-02-03'], ['12:34:56'], ['2001-02-03 12:34:56'], ['2001-02-03 12:34:56-08:00']);
INSERT INTO TimeArray VALUES (2, ['2001-03-04'], ['23:59:59'], ['2001-03-04 12:34:56'], ['2001-02-03 12:34:56+08:00']);
INSERT INTO TimeArray VALUES (3, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM TimeArray ORDER BY a;
.format csv
SELECT * FROM TimeArray ORDER BY a;
.format json -p on
SELECT * FROM TimeArray ORDER BY a;

DROP TABLE TimeArray;

CREATE TABLE NestedArray
(
	a  INTEGER,
	c1 INTEGER[][],
	c2 STRUCT(x INTEGER, y VARCHAR)[]
);
.format table
.desc NestedArray
.desc -s NestedArray

INSERT INTO NestedArray VALUES (1, [[1], [2, 3]], [{'x': 1, 'y': 'a'}]);
INSERT INTO NestedArray VALUES (2, [[], NULL], [{'x': NULL, 'y': NULL}, NULL]);
INSERT INTO NestedArray VALUES (3, NULL, NULL);

.format table
SELECT * FROM NestedArray ORDER BY a;
.format csv
SELECT * FROM NestedArray ORDER BY a;
.format json -p on
SELECT * FROM NestedArray ORDER BY a;

DROP TABLE NestedArray;

.close
