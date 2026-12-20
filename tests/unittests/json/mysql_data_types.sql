--------------------------------------------------------------------------
-- export and import MySQL data types
--------------------------------------------------------------------------
.run ../common/mysql_setup.sql
USE vagrant;
.format csv

-- These types are not here, since they are not the same after the import:
-- BIT(64), BOOLEAN, BINARY(4), VARBINARY(10), BLOB, YEAR, BIT(1),
-- TINYBLOB, MEDIUMBLOB, LONGBLOB, VECTOR(2), TIME(3), GEOMETRY, POINT,
-- LINESTRING, POLYGON, MULTIPOINT, MULTILINESTRING, MULTIPOLYGON,
-- GEOMETRYCOLLECTION, POINT SRID 4326

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 TINYINT,
	c2 SMALLINT,
	c3 MEDIUMINT,
	c4 INTEGER,
	c5 BIGINT,
	c6 FLOAT,
	c7 DOUBLE
);
INSERT INTO NumTable VALUES (1, -127, -12345, -123456, -123456789, -1234567890, -1234.5, -4.5e15);
INSERT INTO NumTable VALUES (2, 127, 12345, 1234567, 123456789, 1234567890, 1234.5, 4.5e15);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export json t.json
SELECT * FROM NumTable ORDER BY a;
DELETE FROM NumTable;
.import json t.json
INSERT INTO NumTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}});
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

.export json t.json
SELECT * FROM DecTable ORDER BY a;
DELETE FROM DecTable;
.import json t.json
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

.export json t.json
SELECT * FROM StrTable ORDER BY a;
DELETE FROM StrTable;
.import json t.json
INSERT INTO StrTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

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

.export json t.json
SELECT * FROM TimeTable ORDER BY a;
DELETE FROM TimeTable;
.import json t.json
INSERT INTO TimeTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE BitTable
(
	a  INTEGER,
	c1 REAL
);
INSERT INTO BitTable VALUES (1, -4.5e15);
INSERT INTO BitTable VALUES (2, 4.5e15);
INSERT INTO BitTable VALUES (3, NULL);

.export json t.json
SELECT * FROM BitTable ORDER BY a;
DELETE FROM BitTable;
.import json t.json
INSERT INTO BitTable VALUES ({{a}}, {{c1}});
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

.export json t.json
SELECT * FROM UnsignedTable ORDER BY a;
DELETE FROM UnsignedTable;
.import json t.json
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

.export json t.json
SELECT * FROM StrTable2 ORDER BY a;
DELETE FROM StrTable2;
.import json t.json
INSERT INTO StrTable2 VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}});
SELECT * FROM StrTable2 ORDER BY a;

DROP TABLE StrTable2;

CREATE TABLE TimeTable2
(
	a  INTEGER,
	c1 DATETIME(6),
	c2 TIMESTAMP(6) NULL
);
INSERT INTO TimeTable2 VALUES (1, '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56.123456');
INSERT INTO TimeTable2 VALUES (2, '2002-03-04 12:34:56.654321', '2002-03-04 12:34:56.654321');
INSERT INTO TimeTable2 VALUES (3, NULL, NULL);

.export json t.json
SELECT * FROM TimeTable2 ORDER BY a;
DELETE FROM TimeTable2;
.import json t.json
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

.export json t.json
SELECT * FROM JsonTable ORDER BY a;
DELETE FROM JsonTable;
.import json t.json
INSERT INTO JsonTable VALUES ({{a}}, {{c1}});
SELECT * FROM JsonTable ORDER BY a;

DROP TABLE JsonTable;

.close
