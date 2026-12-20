--------------------------------------------------------------------------
-- export and import MySQL data types
--------------------------------------------------------------------------
.run ../common/mysql_setup.sql
USE vagrant;
.format csv

-- These types are not here, since they are not the same after the import:
-- BIT(1), TINYBLOB, MEDIUMBLOB, LONGBLOB, VECTOR(2), GEOMETRY, POINT,
-- LINESTRING, POLYGON, MULTIPOINT, MULTILINESTRING, MULTIPOLYGON,
-- GEOMETRYCOLLECTION, POINT SRID 4326

CREATE TABLE BitTable
(
	a  INTEGER,
	c1 REAL
);
INSERT INTO BitTable VALUES (1, -4.5e15);
INSERT INTO BitTable VALUES (2, 4.5e15);
INSERT INTO BitTable VALUES (3, NULL);

.export csv t.csv
SELECT * FROM BitTable ORDER BY a;
DELETE FROM BitTable;
.import csv -h -f t.csv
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

.export csv t.csv
SELECT * FROM UnsignedTable ORDER BY a;
DELETE FROM UnsignedTable;
.import csv -h -f t.csv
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

.export csv t.csv
SELECT * FROM StrTable2 ORDER BY a;
DELETE FROM StrTable2;
.import csv -h -f t.csv
INSERT INTO StrTable2 VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}});
SELECT * FROM StrTable2 ORDER BY a;

DROP TABLE StrTable2;

CREATE TABLE TimeTable2
(
	a  INTEGER,
	c1 TIME(3),
	c2 DATETIME(6),
	c3 TIMESTAMP(6) NULL
);
INSERT INTO TimeTable2 VALUES (1, '12:34:56.123', '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56.123456');
INSERT INTO TimeTable2 VALUES (2, '23:59:59.999', '2002-03-04 12:34:56.654321', '2002-03-04 12:34:56.654321');
INSERT INTO TimeTable2 VALUES (3, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM TimeTable2 ORDER BY a;
DELETE FROM TimeTable2;
.import csv -h -f t.csv
INSERT INTO TimeTable2 VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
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

.export csv t.csv
SELECT * FROM JsonTable ORDER BY a;
DELETE FROM JsonTable;
.import csv -h -f t.csv
INSERT INTO JsonTable VALUES ({{a}}, {{c1}});
SELECT * FROM JsonTable ORDER BY a;

DROP TABLE JsonTable;

.close
