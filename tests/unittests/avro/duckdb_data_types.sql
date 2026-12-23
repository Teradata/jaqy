--------------------------------------------------------------------------
-- export and import DuckDB data types
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql
.format csv

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 BOOLEAN,
	c2 INTEGER,
	c3 BIGINT,
	c4 HUGEINT,
	c5 FLOAT,
	c6 DOUBLE,
	c7 BIGNUM
);

INSERT INTO NumTable VALUES (1, TRUE, -123456789, -1234567890, -12345678901234567890123456789, -1234.5, -4.5e15, '-1234567890123456789012345678901234567890');
INSERT INTO NumTable VALUES (2, FALSE, 123456789, 1234567890, 12345678901234567890123456789, 1234.5, 4.5e15, '1234567890123456789012345678901234567890');
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM NumTable ORDER BY a;
DELETE FROM NumTable;
.import avro t.avro
INSERT INTO NumTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}});
SELECT * FROM NumTable ORDER BY a;

DROP TABLE NumTable;

CREATE TABLE UnsignedTable
(
	a  INTEGER,
	c1 USMALLINT,
	c2 UINTEGER,
	c3 UBIGINT,
	c4 UHUGEINT
);

INSERT INTO UnsignedTable VALUES (1, 0, 0, 0, 0);
INSERT INTO UnsignedTable VALUES (2, 65535, 123456789, 18446744073709551615, 12345678901234567890123456789);
INSERT INTO UnsignedTable VALUES (3, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM UnsignedTable ORDER BY a;
DELETE FROM UnsignedTable;
.import avro t.avro
INSERT INTO UnsignedTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM UnsignedTable ORDER BY a;

DROP TABLE UnsignedTable;

CREATE TABLE DecTable
(
	a  INTEGER,
	c1 DECIMAL(3,2),
	c2 DECIMAL(9,2),
	c3 DECIMAL(22,2),
	c4 DECIMAL(31,2)
);

INSERT INTO DecTable VALUES (1, -1.23, -1234567.89, -12345678901234567890.12, -12345678901234567890123456789.01);
INSERT INTO DecTable VALUES (2, 1.23, 1234567.89, 12345678901234567890.12, 12345678901234567890123456789.01);
INSERT INTO DecTable VALUES (3, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM DecTable ORDER BY a;
DELETE FROM DecTable;
.import avro t.avro
INSERT INTO DecTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM DecTable ORDER BY a;

DROP TABLE DecTable;

CREATE TABLE StrTable
(
	a  INTEGER,
	c1 VARCHAR,
	c2 ENUM('one', 'two'),
	c3 BIT,
	c4 BLOB
);

INSERT INTO StrTable VALUES (1, 'aa', 'one', '10101', '\xDE\xAD\xBE\xEF');
INSERT INTO StrTable VALUES (2, 'bbb', 'two', '0', '\xFA\xCE\xFE\xED');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM StrTable ORDER BY a;
DELETE FROM StrTable;
.import avro t.avro
INSERT INTO StrTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

CREATE TABLE TimeTable
(
	a   INTEGER,
	c1  DATE,
	c2  TIME,
	c3  TIME_NS,
	c4  TIMETZ,
	c5  TIMESTAMP,
	c6  TIMESTAMP_S,
	c7  TIMESTAMP_MS,
	c8  TIMESTAMP_NS,
	c9  TIMESTAMPTZ,
	c10 INTERVAL
);

INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56.123456', '12:34:56.123456789', '12:34:56-08:00', '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56', '2001-02-03 12:34:56.123', '2001-02-03 12:34:56.123456789', '2001-02-03 12:34:56-08:00', '1 year 2 days 03:04:05');
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '23:59:59', '12:34:56+08:00', '2002-03-04 12:34:56', '2002-03-04 12:34:56', '2002-03-04 12:34:56', '2002-03-04 12:34:56', '2001-02-03 12:34:56+08:00', '-6 months');
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM TimeTable ORDER BY a;
DELETE FROM TimeTable;
.import avro t.avro
INSERT INTO TimeTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}}, {{c9}}, {{c10}});
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE OtherTable
(
	a  INTEGER,
	c1 JSON,
	c2 UUID,
	c3 VARIANT
);

INSERT INTO OtherTable VALUES (1, '{"a":[1,2]}', '12345678-1234-1234-1234-123456789abc', 42);
INSERT INTO OtherTable VALUES (2, '[]', '87654321-4321-4321-4321-cba987654321', 'abc');
INSERT INTO OtherTable VALUES (3, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM OtherTable ORDER BY a;
DELETE FROM OtherTable;
.import avro t.avro
INSERT INTO OtherTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
SELECT * FROM OtherTable ORDER BY a;

DROP TABLE OtherTable;

CREATE TABLE GeoTable
(
	a  INTEGER,
	c1 GEOMETRY,
	c2 GEOMETRY,
	c3 GEOMETRY,
	c4 GEOMETRY,
	c5 GEOMETRY
);

INSERT INTO GeoTable VALUES (1, 'POINT(1 2)', 'POLYGON((0 0,1 0,1 1,0 0))', 'MULTILINESTRING((0 0,1 1))', 'GEOMETRYCOLLECTION(POINT(1 2))', 'POINT Z(1 2 3)');
INSERT INTO GeoTable VALUES (2, 'LINESTRING(0 0,1 1)', 'MULTIPOINT(0 0,1 1)', 'MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'POINT EMPTY', 'POINT Z(4 5 6)');
INSERT INTO GeoTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM GeoTable ORDER BY a;
DELETE FROM GeoTable;
.import avro t.avro
INSERT INTO GeoTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}});
SELECT * FROM GeoTable ORDER BY a;

DROP TABLE GeoTable;

CREATE TABLE NumArray
(
	a  INTEGER,
	c1 BOOLEAN[],
	c2 INTEGER[],
	c3 INTEGER[3],
	c4 BIGINT[],
	c5 HUGEINT[],
	c6 FLOAT[],
	c7 DOUBLE[],
	c8 DECIMAL(31,2)[]
);

INSERT INTO NumArray VALUES (1, [TRUE, FALSE], [-123456789, 123456789], [1, 2, 3], [-1234567890], [-12345678901234567890], [-1234.5], [-4.5e15], [-12345678901234567890123456789.01]);
INSERT INTO NumArray VALUES (2, [], [NULL], [4, NULL, 6], [1234567890], [12345678901234567890], [1234.5], [4.5e15], [1.23]);
INSERT INTO NumArray VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM NumArray ORDER BY a;
DELETE FROM NumArray;
.import avro t.avro
INSERT INTO NumArray VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}});
SELECT * FROM NumArray ORDER BY a;

DROP TABLE NumArray;

CREATE TABLE StrArray
(
	a  INTEGER,
	c1 VARCHAR[],
	c2 BLOB[],
	c3 UUID[]
);

INSERT INTO StrArray VALUES (1, ['aa', NULL], ['\xDE\xAD'::BLOB, NULL], ['12345678-1234-1234-1234-123456789abc']);
INSERT INTO StrArray VALUES (2, [''], ['\xFA\xCE'::BLOB], []);
INSERT INTO StrArray VALUES (3, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM StrArray ORDER BY a;
DELETE FROM StrArray;
.import avro t.avro
INSERT INTO StrArray VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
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

INSERT INTO TimeArray VALUES (1, ['2001-02-03'], ['12:34:56.123456'], ['2001-02-03 12:34:56'], ['2001-02-03 12:34:56-08:00']);
INSERT INTO TimeArray VALUES (2, ['2001-03-04'], ['23:59:59'], ['2001-03-04 12:34:56'], ['2001-02-03 12:34:56+08:00']);
INSERT INTO TimeArray VALUES (3, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM TimeArray ORDER BY a;
DELETE FROM TimeArray;
.import avro t.avro
INSERT INTO TimeArray VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM TimeArray ORDER BY a;

DROP TABLE TimeArray;

CREATE TABLE NestedArray
(
	a  INTEGER,
	c1 INTEGER[][]
);

INSERT INTO NestedArray VALUES (1, [[1], [2, 3]]);
INSERT INTO NestedArray VALUES (2, [[], NULL]);
INSERT INTO NestedArray VALUES (3, NULL);

.export avro t.avro
SELECT * FROM NestedArray ORDER BY a;
DELETE FROM NestedArray;
.import avro t.avro
INSERT INTO NestedArray VALUES ({{a}}, {{c1}});
SELECT * FROM NestedArray ORDER BY a;

DROP TABLE NestedArray;

CREATE TABLE StructTable
(
	a  INTEGER,
	c1 STRUCT(x INTEGER, y VARCHAR),
	c2 STRUCT(x INTEGER, z INTEGER[]),
	c3 STRUCT(r STRUCT(x INTEGER, b BLOB), d DATE),
	c4 MAP(VARCHAR, INTEGER),
	c5 UNION(num INTEGER, str VARCHAR)
);

INSERT INTO StructTable VALUES (1, {'x': 1, 'y': 'a'}, {'x': 1, 'z': [2, 3]}, {'r': {'x': 1, 'b': '\xDE\xAD'::BLOB}, 'd': DATE '2001-02-03'}, MAP {'k1': 1, 'k2': 2}, 'abc');
INSERT INTO StructTable VALUES (2, {'x': NULL, 'y': NULL}, {'x': 1, 'z': NULL}, {'r': NULL, 'd': NULL}, MAP {}, 5);
INSERT INTO StructTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.export avro t.avro
SELECT * FROM StructTable ORDER BY a;
DELETE FROM StructTable;
.import avro t.avro
INSERT INTO StructTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}});
SELECT * FROM StructTable ORDER BY a;

DROP TABLE StructTable;

.close
