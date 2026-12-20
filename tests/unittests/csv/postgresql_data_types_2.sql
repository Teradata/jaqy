--------------------------------------------------------------------------
-- export and import PostgreSQL data types
--------------------------------------------------------------------------
.run ../common/postgresql_setup.sql
SET TIME ZONE '-04:00';
.format csv

-- These types are not here, since they are not the same after the import:
-- HSTORE

CREATE TABLE NumTable2
(
	a  INTEGER,
	c1 REAL,
	c2 NUMERIC
);
INSERT INTO NumTable2 VALUES (1, -1234.5, -12345678901234567890.123);
INSERT INTO NumTable2 VALUES (2, 1234.5, 0.00001);
INSERT INTO NumTable2 VALUES (3, NULL, NULL);

.export csv t.csv
SELECT * FROM NumTable2 ORDER BY a;
DELETE FROM NumTable2;
.import csv -h -f t.csv
INSERT INTO NumTable2 VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM NumTable2 ORDER BY a;

DROP TABLE NumTable2;

CREATE TABLE StrTable2
(
	a  INTEGER,
	c1 "char",
	c2 NAME
);
INSERT INTO StrTable2 VALUES (1, 'a', 'aa');
INSERT INTO StrTable2 VALUES (2, 'b', 'bbb');
INSERT INTO StrTable2 VALUES (3, NULL, NULL);

.export csv t.csv
SELECT * FROM StrTable2 ORDER BY a;
DELETE FROM StrTable2;
.import csv -h -f t.csv
INSERT INTO StrTable2 VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM StrTable2 ORDER BY a;

DROP TABLE StrTable2;

CREATE TABLE TimeTable2
(
	a  INTEGER,
	c1 TIME(3),
	c2 TIMESTAMP(3),
	c3 INTERVAL,
	c4 INTERVAL YEAR TO MONTH,
	c5 INTERVAL DAY TO SECOND
);
INSERT INTO TimeTable2 VALUES (1, '12:34:56.123', '2001-02-03 12:34:56.123', '1 year 2 days 03:04:05.6', '1-2', '1 02:03:04');
INSERT INTO TimeTable2 VALUES (2, '23:59:59.999', '2002-03-04 12:34:56', '-6 months', '-3-4', '-6 07:08:09');
INSERT INTO TimeTable2 VALUES (3, NULL, NULL, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM TimeTable2 ORDER BY a;
DELETE FROM TimeTable2;
.import csv -h -f t.csv
INSERT INTO TimeTable2 VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}});
SELECT * FROM TimeTable2 ORDER BY a;

DROP TABLE TimeTable2;

CREATE TABLE JsonTable2
(
	a  INTEGER,
	c1 JSONB,
	c2 JSONPATH
);
INSERT INTO JsonTable2 VALUES (1, '{"a":[1,2]}', '$.a[*]');
INSERT INTO JsonTable2 VALUES (2, '[]', '$.b');
INSERT INTO JsonTable2 VALUES (3, NULL, NULL);

.export csv t.csv
SELECT * FROM JsonTable2 ORDER BY a;
DELETE FROM JsonTable2;
.import csv -h -f t.csv
INSERT INTO JsonTable2 VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM JsonTable2 ORDER BY a;

DROP TABLE JsonTable2;

CREATE TABLE GeoTable2
(
	a  INTEGER,
	c1 LINE
);
INSERT INTO GeoTable2 VALUES (1, '{1,2,3}');
INSERT INTO GeoTable2 VALUES (2, '{-1,0,2.5}');
INSERT INTO GeoTable2 VALUES (3, NULL);

.export csv t.csv
SELECT * FROM GeoTable2 ORDER BY a;
DELETE FROM GeoTable2;
.import csv -h -f t.csv
INSERT INTO GeoTable2 VALUES ({{a}}, {{c1}});
SELECT * FROM GeoTable2 ORDER BY a;

DROP TABLE GeoTable2;

CREATE TABLE NetTable2
(
	a  INTEGER,
	c1 MACADDR8
);
INSERT INTO NetTable2 VALUES (1, '08:00:2b:01:02:03:04:05');
INSERT INTO NetTable2 VALUES (2, '08:00:2b:ff:fe:01:02:03');
INSERT INTO NetTable2 VALUES (3, NULL);

.export csv t.csv
SELECT * FROM NetTable2 ORDER BY a;
DELETE FROM NetTable2;
.import csv -h -f t.csv
INSERT INTO NetTable2 VALUES ({{a}}, {{c1}});
SELECT * FROM NetTable2 ORDER BY a;

DROP TABLE NetTable2;

CREATE TABLE RangeTable2
(
	a  INTEGER,
	c1 INT4MULTIRANGE,
	c2 INT8MULTIRANGE,
	c3 NUMMULTIRANGE,
	c4 TSMULTIRANGE,
	c5 TSTZMULTIRANGE,
	c6 DATEMULTIRANGE
);
INSERT INTO RangeTable2 VALUES (1, '{[1,3),[5,8)}', '{[1,3),[5,8)}', '{[1.5,3),[5,8)}', '{[2001-02-03 00:00:00,2001-02-04 00:00:00)}', '{[2001-02-03 00:00:00+00,2001-02-04 00:00:00+00)}', '{[2001-02-03,2001-02-05)}');
INSERT INTO RangeTable2 VALUES (2, '{}', '{}', '{}', '{}', '{}', '{}');
INSERT INTO RangeTable2 VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM RangeTable2 ORDER BY a;
DELETE FROM RangeTable2;
.import csv -h -f t.csv
INSERT INTO RangeTable2 VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}});
SELECT * FROM RangeTable2 ORDER BY a;

DROP TABLE RangeTable2;

CREATE TABLE BitTable
(
	a  INTEGER,
	c1 BIT,
	c2 BIT(4),
	c3 BIT VARYING
);
INSERT INTO BitTable VALUES (1, B'1', B'1010', B'10101');
INSERT INTO BitTable VALUES (2, B'0', B'0001', B'');
INSERT INTO BitTable VALUES (3, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM BitTable ORDER BY a;
DELETE FROM BitTable;
.import csv -h -f t.csv
INSERT INTO BitTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
SELECT * FROM BitTable ORDER BY a;

DROP TABLE BitTable;

CREATE TABLE IdTable
(
	a   INTEGER,
	c1  OID,
	c2  OID8,
	c3  XID,
	c4  XID8,
	c5  CID,
	c6  TID,
	c7  PG_LSN,
	c8  PG_SNAPSHOT,
	c9  REGCLASS,
	c10 REGTYPE,
	c11 REGPROC,
	c12 REGROLE,
	c13 REGNAMESPACE
);
INSERT INTO IdTable VALUES (1, 1, '1', '1', '1', '1', '(0,1)', '16/B374D848', '10:20:10,14,15', 'pg_class', 'integer', 'now', 'postgres', 'public');
INSERT INTO IdTable VALUES (2, 2, '18446744073709551615', '2', '18446744073709551615', '2', '(2,3)', '0/0', '1:1:', 'pg_type', 'text', 'version', 'pg_monitor', 'pg_catalog');
INSERT INTO IdTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM IdTable ORDER BY a;
DELETE FROM IdTable;
.import csv -h -f t.csv
INSERT INTO IdTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}}, {{c9}}, {{c10}}, {{c11}}, {{c12}}, {{c13}});
SELECT * FROM IdTable ORDER BY a;

DROP TABLE IdTable;

CREATE TYPE Mood AS ENUM ('sad', 'happy');
CREATE DOMAIN Posint AS INTEGER CHECK (VALUE > 0);
CREATE TYPE FloatRange AS RANGE (subtype = float8);
CREATE TABLE UserTable
(
	a  INTEGER,
	c1 Mood,
	c2 Posint,
	c3 FloatRange
);
INSERT INTO UserTable VALUES (1, 'sad', '1', '[1.5,2.5)');
INSERT INTO UserTable VALUES (2, 'happy', '2', 'empty');
INSERT INTO UserTable VALUES (3, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM UserTable ORDER BY a;
DELETE FROM UserTable;
.import csv -h -f t.csv
INSERT INTO UserTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
SELECT * FROM UserTable ORDER BY a;

DROP TABLE UserTable;
DROP TYPE Mood;
DROP DOMAIN Posint;
DROP TYPE FloatRange;

CREATE EXTENSION hstore;
CREATE EXTENSION citext;
CREATE EXTENSION ltree;
CREATE TABLE ExtTable
(
	a  INTEGER,
	c1 CITEXT,
	c2 LTREE
);
INSERT INTO ExtTable VALUES (1, 'Aa', 'a.b.c');
INSERT INTO ExtTable VALUES (2, 'Bbb', 'a');
INSERT INTO ExtTable VALUES (3, NULL, NULL);

.export csv t.csv
SELECT * FROM ExtTable ORDER BY a;
DELETE FROM ExtTable;
.import csv -h -f t.csv
INSERT INTO ExtTable VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM ExtTable ORDER BY a;

DROP TABLE ExtTable;
DROP EXTENSION hstore;
DROP EXTENSION citext;
DROP EXTENSION ltree;

CREATE TYPE Mood AS ENUM ('sad', 'happy');
CREATE TABLE MiscArray
(
	a   INTEGER,
	c1  BOOLEAN[],
	c2  REAL[],
	c3  NUMERIC[],
	c4  UUID[],
	c5  INTERVAL[],
	c6  JSON[],
	c7  JSONB[],
	c8  INET[],
	c9  INT4RANGE[],
	c10 Mood[],
	c11 INTEGER[][],
	c12 XML[],
	c13 POINT[],
	c14 BIT(3)[],
	c15 MONEY[]
);
INSERT INTO MiscArray VALUES (1, '{t,f}', '{1.5,NULL}', '{1.5,NULL}', '{12345678-1234-1234-1234-123456789abc}', '{1 day,2 years}', '{"{\"a\":1}"}', '{"{\"a\": 1}"}', '{10.0.0.1,::1}', '{"[1,3)"}', '{sad,happy}', '{{1,2},{3,4}}', '{<a/>}', '{"(1,2)"}', '{101}', '{$1.50}');
INSERT INTO MiscArray VALUES (2, '{}', '{}', '{}', '{NULL}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}');
INSERT INTO MiscArray VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM MiscArray ORDER BY a;
DELETE FROM MiscArray;
.import csv -h -f t.csv
INSERT INTO MiscArray VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}}, {{c9}}, {{c10}}, {{c11}}, {{c12}}, {{c13}}, {{c14}}, {{c15}});
SELECT * FROM MiscArray ORDER BY a;

DROP TABLE MiscArray;
DROP TYPE Mood;

CREATE EXTENSION postgis;
CREATE TABLE GisTable
(
	a   INTEGER,
	c1  GEOMETRY,
	c2  GEOMETRY(POINT),
	c3  GEOMETRY(LINESTRING),
	c4  GEOMETRY(POLYGON),
	c5  GEOMETRY(MULTIPOINT),
	c6  GEOMETRY(MULTILINESTRING),
	c7  GEOMETRY(MULTIPOLYGON),
	c8  GEOMETRY(GEOMETRYCOLLECTION),
	c9  GEOMETRY(POINT, 4326),
	c10 GEOMETRY(POINTZ),
	c11 GEOGRAPHY,
	c12 BOX2D,
	c13 BOX3D
);
INSERT INTO GisTable VALUES (1, 'POINT(1 2)', 'POINT(1 2)', 'LINESTRING(0 0,1 1)', 'POLYGON((0 0,1 0,1 1,0 0))', 'MULTIPOINT(0 0,1 1)', 'MULTILINESTRING((0 0,1 1))', 'MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'GEOMETRYCOLLECTION(POINT(1 2))', 'SRID=4326;POINT(1 2)', 'POINT Z(1 2 3)', 'POINT(1 2)', 'BOX(0 0,1 1)', 'BOX3D(0 0 0,1 1 1)');
INSERT INTO GisTable VALUES (2, 'LINESTRING(0 0,1 1)', 'POINT(-1.5 2.5)', 'LINESTRING(0 0,1 1,2 0)', 'POLYGON((0 0,9 0,9 9,0 0),(5 1,6 1,6 2,5 1))', 'MULTIPOINT(2 2,3 3)', 'MULTILINESTRING((0 0,1 1),(2 2,3 3))', 'MULTIPOLYGON(((0 0,1 0,1 1,0 0)),((5 5,6 5,6 6,5 5)))', 'GEOMETRYCOLLECTION(POINT(1 2),LINESTRING(0 0,1 1))', 'SRID=4326;POINT(-1.5 2.5)', 'POINT Z(4 5 6)', 'LINESTRING(0 0,1 1)', 'BOX(1 2,3 4)', 'BOX3D(1 2 3,4 5 6)');
INSERT INTO GisTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM GisTable ORDER BY a;
DELETE FROM GisTable;
.import csv -h -f t.csv
INSERT INTO GisTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}}, {{c9}}, {{c10}}, {{c11}}, {{c12}}, {{c13}});
SELECT * FROM GisTable ORDER BY a;

DROP TABLE GisTable;
DROP EXTENSION postgis;

.close
