--------------------------------------------------------------------------
-- export and import MySQL data types
--------------------------------------------------------------------------
.run ../common/mysql_setup.sql
USE vagrant;
.format csv

-- These types are not here, since they are not the same after the import:
-- BIT(64), YEAR

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 TINYINT,
	c2 BOOLEAN,
	c3 SMALLINT,
	c4 MEDIUMINT,
	c5 INTEGER,
	c6 BIGINT,
	c7 FLOAT,
	c8 DOUBLE
);
INSERT INTO NumTable VALUES (1, -127, TRUE, -12345, -123456, -123456789, -1234567890, -1234.5, -4.5e15);
INSERT INTO NumTable VALUES (2, 127, FALSE, 12345, 1234567, 123456789, 1234567890, 1234.5, 4.5e15);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM NumTable ORDER BY a;
DELETE FROM NumTable;
.import pq t.parquet
INSERT INTO NumTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}});
SELECT * FROM NumTable ORDER BY a;

DROP TABLE NumTable;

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

.export pq t.parquet
SELECT * FROM DecTable ORDER BY a;
DELETE FROM DecTable;
.import pq t.parquet
INSERT INTO DecTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM DecTable ORDER BY a;

DROP TABLE DecTable;

CREATE TABLE StrTable
(
	a  INTEGER,
	c1 CHAR(5),
	c2 VARCHAR(255),
	c3 TEXT,
	c4 SET('one', 'two')
);
INSERT INTO StrTable VALUES (1, 'abcde', 'aa', 'aa', 'one');
INSERT INTO StrTable VALUES (2, 'fghij', 'bbb', 'bbb', 'one,two');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM StrTable ORDER BY a;
DELETE FROM StrTable;
.import pq t.parquet
INSERT INTO StrTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

CREATE TABLE BinTable
(
	a  INTEGER,
	c1 BINARY(4),
	c2 VARBINARY(10),
	c3 BLOB
);
INSERT INTO BinTable VALUES (1, X'deadbeef', X'deadbeef', X'deadbeef');
INSERT INTO BinTable VALUES (2, X'facefeed', X'facefeed', X'facefeed');
INSERT INTO BinTable VALUES (3, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM BinTable ORDER BY a;
DELETE FROM BinTable;
.import pq t.parquet
INSERT INTO BinTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
SELECT * FROM BinTable ORDER BY a;

DROP TABLE BinTable;

CREATE TABLE TimeTable
(
	a  INTEGER,
	c1 DATE,
	c2 TIME,
	c3 DATETIME,
	c4 TIMESTAMP NULL
);
INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56', '2001-02-03 12:34:56', '2001-02-03 12:34:56');
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '2002-03-04 12:34:56', '2001-03-04 12:34:56');
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM TimeTable ORDER BY a;
DELETE FROM TimeTable;
.import pq t.parquet
INSERT INTO TimeTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE BitTable
(
	a  INTEGER,
	c1 BIT(1),
	c2 REAL
);
INSERT INTO BitTable VALUES (1, b'1', -4.5e15);
INSERT INTO BitTable VALUES (2, b'0', 4.5e15);
INSERT INTO BitTable VALUES (3, NULL, NULL);

.export pq t.parquet
SELECT * FROM BitTable ORDER BY a;
DELETE FROM BitTable;
.import pq t.parquet
INSERT INTO BitTable VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM BitTable ORDER BY a;

DROP TABLE BitTable;

CREATE TABLE UnsignedTable
(
	a  INTEGER,
	c1 TINYINT UNSIGNED,
	c2 SMALLINT UNSIGNED,
	c3 MEDIUMINT UNSIGNED,
	c4 INTEGER UNSIGNED,
	c5 BIGINT UNSIGNED
);
INSERT INTO UnsignedTable VALUES (1, 0, 0, 0, 0, 0);
INSERT INTO UnsignedTable VALUES (2, 255, 65535, 16777215, 123456789, 1234567890);
INSERT INTO UnsignedTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM UnsignedTable ORDER BY a;
DELETE FROM UnsignedTable;
.import pq t.parquet
INSERT INTO UnsignedTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}});
SELECT * FROM UnsignedTable ORDER BY a;

DROP TABLE UnsignedTable;

CREATE TABLE StrTable2
(
	a  INTEGER,
	c1 NCHAR(5),
	c2 NVARCHAR(255),
	c3 TINYTEXT,
	c4 MEDIUMTEXT,
	c5 LONGTEXT,
	c6 ENUM('one', 'two')
);
INSERT INTO StrTable2 VALUES (1, 'aa', 'aa', 'aa', 'aa', 'aa', 'one');
INSERT INTO StrTable2 VALUES (2, 'bbb', 'bbb', 'bbb', 'bbb', 'bbb', 'two');
INSERT INTO StrTable2 VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM StrTable2 ORDER BY a;
DELETE FROM StrTable2;
.import pq t.parquet
INSERT INTO StrTable2 VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}});
SELECT * FROM StrTable2 ORDER BY a;

DROP TABLE StrTable2;

CREATE TABLE BinTable2
(
	a  INTEGER,
	c1 TINYBLOB,
	c2 MEDIUMBLOB,
	c3 LONGBLOB,
	c4 VECTOR(2)
);
INSERT INTO BinTable2 VALUES (1, X'deadbeef', X'deadbeef', X'deadbeef', STRING_TO_VECTOR('[1,2]'));
INSERT INTO BinTable2 VALUES (2, X'facefeed', X'facefeed', X'facefeed', STRING_TO_VECTOR('[-0.5,4]'));
INSERT INTO BinTable2 VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM BinTable2 ORDER BY a;
DELETE FROM BinTable2;
.import pq t.parquet
INSERT INTO BinTable2 VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM BinTable2 ORDER BY a;

DROP TABLE BinTable2;

CREATE TABLE TimeTable2
(
	a  INTEGER,
	c1 DATETIME(6),
	c2 TIMESTAMP(6) NULL
);
INSERT INTO TimeTable2 VALUES (1, '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56.123456');
INSERT INTO TimeTable2 VALUES (2, '2002-03-04 12:34:56.654321', '2002-03-04 12:34:56.654321');
INSERT INTO TimeTable2 VALUES (3, NULL, NULL);

.export pq t.parquet
SELECT * FROM TimeTable2 ORDER BY a;
DELETE FROM TimeTable2;
.import pq t.parquet
INSERT INTO TimeTable2 VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM TimeTable2 ORDER BY a;

DROP TABLE TimeTable2;

CREATE TABLE JsonTable
(
	a  INTEGER,
	c1 JSON
);
INSERT INTO JsonTable VALUES (1, '{"a":[1,2]}');
INSERT INTO JsonTable VALUES (2, '[]');
INSERT INTO JsonTable VALUES (3, NULL);

.export pq t.parquet
SELECT * FROM JsonTable ORDER BY a;
DELETE FROM JsonTable;
.import pq t.parquet
INSERT INTO JsonTable VALUES ({{a}}, {{c1}});
SELECT * FROM JsonTable ORDER BY a;

DROP TABLE JsonTable;

CREATE TABLE GeoTable
(
	a  INTEGER,
	c1 GEOMETRY,
	c2 POINT,
	c3 LINESTRING,
	c4 POLYGON,
	c5 MULTIPOINT,
	c6 MULTILINESTRING,
	c7 MULTIPOLYGON,
	c8 GEOMETRYCOLLECTION,
	c9 POINT SRID 4326
);
INSERT INTO GeoTable VALUES (1, ST_GeomFromText('POINT(1 2)'), ST_GeomFromText('POINT(1 2)'), ST_GeomFromText('LINESTRING(0 0,1 1)'), ST_GeomFromText('POLYGON((0 0,1 0,1 1,0 0))'), ST_GeomFromText('MULTIPOINT(0 0,1 1)'), ST_GeomFromText('MULTILINESTRING((0 0,1 1))'), ST_GeomFromText('MULTIPOLYGON(((0 0,1 0,1 1,0 0)))'), ST_GeomFromText('GEOMETRYCOLLECTION(POINT(1 2))'), ST_GeomFromText('POINT(1 2)', 4326));
INSERT INTO GeoTable VALUES (2, ST_GeomFromText('LINESTRING(0 0,1 1)'), ST_GeomFromText('POINT(-1.5 2.5)'), ST_GeomFromText('LINESTRING(0 0,1 1,2 0)'), ST_GeomFromText('POLYGON((0 0,9 0,9 9,0 0),(5 1,6 1,6 2,5 1))'), ST_GeomFromText('MULTIPOINT(2 2,3 3)'), ST_GeomFromText('MULTILINESTRING((0 0,1 1),(2 2,3 3))'), ST_GeomFromText('MULTIPOLYGON(((0 0,1 0,1 1,0 0)),((5 5,6 5,6 6,5 5)))'), ST_GeomFromText('GEOMETRYCOLLECTION(POINT(1 2),LINESTRING(0 0,1 1))'), ST_GeomFromText('POINT(-1.5 2.5)', 4326));
INSERT INTO GeoTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM GeoTable ORDER BY a;
DELETE FROM GeoTable;
.import pq t.parquet
INSERT INTO GeoTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}}, {{c9}});
SELECT * FROM GeoTable ORDER BY a;

DROP TABLE GeoTable;

-- the largest unsigned numbers, and the fraction of a second
CREATE TABLE ExactTable
(
	a  INTEGER,
	c1 INTEGER UNSIGNED,
	c2 BIGINT UNSIGNED,
	c3 TIME(3),
	c4 TIME(6)
);
INSERT INTO ExactTable VALUES (1, 4294967295, 18446744073709551615, '12:34:56.123', '12:34:56.123456');
INSERT INTO ExactTable VALUES (2, 0, 0, '00:00:00', '00:00:00.000001');
INSERT INTO ExactTable VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM ExactTable ORDER BY a;
-- the rows are in memory
.export pq t2.parquet
.sort a DESC
SELECT * FROM ExactTable;
DELETE FROM ExactTable;
.import pq t.parquet
INSERT INTO ExactTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
.import pq t2.parquet
INSERT INTO ExactTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM ExactTable ORDER BY a;

DROP TABLE ExactTable;

.close
