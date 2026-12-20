--------------------------------------------------------------------------
-- test H2 various array data types
--------------------------------------------------------------------------
.run ../common/h2_setup.sql
.debug resultset on

CREATE TABLE NumArray
(
	a  INTEGER,
	c1 BOOLEAN ARRAY,
	c2 SMALLINT ARRAY,
	c3 INTEGER ARRAY,
	c4 BIGINT ARRAY,
	c5 REAL ARRAY,
	c6 DOUBLE PRECISION ARRAY,
	c7 NUMERIC(31,2) ARRAY
);
.format table
.desc NumArray
.desc -s NumArray

INSERT INTO NumArray VALUES (1, ARRAY[TRUE, FALSE], ARRAY[-12345, NULL], ARRAY[-123456789, 123456789], ARRAY[-1234567890], ARRAY[-1234.5], ARRAY[-4.5e15], ARRAY[-12345678901234567890123456789.01]);
INSERT INTO NumArray VALUES (2, ARRAY[], ARRAY[], ARRAY[NULL], ARRAY[1234567890], ARRAY[1234.5], ARRAY[4.5e15], ARRAY[1.23]);
INSERT INTO NumArray VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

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
	c1 VARCHAR(10) ARRAY,
	c2 CHAR(3) ARRAY,
	c3 VARBINARY(10) ARRAY,
	c4 UUID ARRAY
);
.format table
.desc StrArray
.desc -s StrArray

INSERT INTO StrArray VALUES (1, ARRAY['aa', NULL], ARRAY['abc'], ARRAY[X'deadbeef', NULL], ARRAY['12345678-1234-1234-1234-123456789abc']);
INSERT INTO StrArray VALUES (2, ARRAY[''], ARRAY[], ARRAY[X'facefeed'], ARRAY[]);
INSERT INTO StrArray VALUES (3, NULL, NULL, NULL, NULL);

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
	c1 DATE ARRAY,
	c2 TIME ARRAY,
	c3 TIMESTAMP ARRAY,
	c4 TIMESTAMP WITH TIME ZONE ARRAY
);
.format table
.desc TimeArray
.desc -s TimeArray

INSERT INTO TimeArray VALUES (1, ARRAY[DATE '2001-02-03'], ARRAY[TIME '12:34:56'], ARRAY[TIMESTAMP '2001-02-03 12:34:56'], ARRAY[TIMESTAMP WITH TIME ZONE '2001-02-03 12:34:56-08:00']);
INSERT INTO TimeArray VALUES (2, ARRAY[DATE '2001-03-04'], ARRAY[TIME '23:59:59'], ARRAY[TIMESTAMP '2001-03-04 12:34:56'], ARRAY[TIMESTAMP WITH TIME ZONE '2001-02-03 12:34:56+08:00']);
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
	c1 INTEGER ARRAY ARRAY,
	c2 ROW(x INTEGER, y VARCHAR(10)) ARRAY
);
.format table
.desc NestedArray
.desc -s NestedArray

INSERT INTO NestedArray VALUES (1, ARRAY[ARRAY[1], ARRAY[2, 3]], ARRAY[ROW(1, 'a')]);
INSERT INTO NestedArray VALUES (2, ARRAY[ARRAY[], NULL], ARRAY[ROW(NULL, NULL), NULL]);
INSERT INTO NestedArray VALUES (3, NULL, NULL);

.format table
SELECT * FROM NestedArray ORDER BY a;
.format csv
SELECT * FROM NestedArray ORDER BY a;
.format json -p on
SELECT * FROM NestedArray ORDER BY a;

DROP TABLE NestedArray;

.close
