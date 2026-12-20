--------------------------------------------------------------------------
-- export and import SQLite data types
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:
.format csv

-- These types are not here, since they are not the same after the import:
-- BOOLEAN, ANY

CREATE TABLE BasicTable
(
	a  INTEGER,
	c1 INTEGER,
	c2 REAL,
	c3 TEXT,
	c4 BLOB
);
INSERT INTO BasicTable VALUES (1, 1, 1.5, 'aa', X'deadbeef');
INSERT INTO BasicTable VALUES (2, 2, -2.5, 'bbb', X'facefeed');
INSERT INTO BasicTable VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM BasicTable ORDER BY a;
DELETE FROM BasicTable;
.import pq t.parquet
INSERT INTO BasicTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM BasicTable ORDER BY a;

DROP TABLE BasicTable;

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 TINYINT,
	c2 SMALLINT,
	c3 INT,
	c4 BIGINT,
	c5 FLOAT,
	c6 DOUBLE,
	c7 NUMERIC,
	c8 DECIMAL(9,2)
);
INSERT INTO NumTable VALUES (1, -127, -12345, -123456789, -1234567890, -1234.5, -4.5e15, -1.23, -1234567.89);
INSERT INTO NumTable VALUES (2, 127, 12345, 123456789, 1234567890, 1234.5, 4.5e15, 12, 1234567.89);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM NumTable ORDER BY a;
DELETE FROM NumTable;
.import pq t.parquet
INSERT INTO NumTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}});
SELECT * FROM NumTable ORDER BY a;

DROP TABLE NumTable;

CREATE TABLE StrTable
(
	a  INTEGER,
	c1 CHAR(5),
	c2 VARCHAR(255),
	c3 NCHAR(5),
	c4 NVARCHAR(255),
	c5 CLOB
);
INSERT INTO StrTable VALUES (1, 'abcde', 'abcde', 'abcde', 'abcde', 'abcde');
INSERT INTO StrTable VALUES (2, 'fghij', 'fghij', 'fghij', 'fghij', 'fghij');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM StrTable ORDER BY a;
DELETE FROM StrTable;
.import pq t.parquet
INSERT INTO StrTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}});
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

CREATE TABLE TimeTable
(
	a  INTEGER,
	c1 DATE,
	c2 TIME,
	c3 DATETIME,
	c4 TIMESTAMP
);
INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56', '2001-02-03 12:34:56', '2001-02-03 12:34:56.123');
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '2002-03-04 12:34:56', '2002-03-04 12:34:56');
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM TimeTable ORDER BY a;
DELETE FROM TimeTable;
.import pq t.parquet
INSERT INTO TimeTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE JsonTable
(
	a  INTEGER,
	c1 JSON,
	c2 JSONB
);
INSERT INTO JsonTable VALUES (1, '{"a":[1,2]}', jsonb('{"a":[1,2]}'));
INSERT INTO JsonTable VALUES (2, '[]', jsonb('[]'));
INSERT INTO JsonTable VALUES (3, NULL, NULL);

.export pq t.parquet
SELECT * FROM JsonTable ORDER BY a;
DELETE FROM JsonTable;
.import pq t.parquet
INSERT INTO JsonTable VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM JsonTable ORDER BY a;

DROP TABLE JsonTable;

CREATE TABLE AnyTable
(
	a  INTEGER,
	c1 INTEGER
) STRICT;
INSERT INTO AnyTable VALUES (1, 1);
INSERT INTO AnyTable VALUES (2, 2);
INSERT INTO AnyTable VALUES (3, NULL);

.export pq t.parquet
SELECT * FROM AnyTable ORDER BY a;
DELETE FROM AnyTable;
.import pq t.parquet
INSERT INTO AnyTable VALUES ({{a}}, {{c1}});
SELECT * FROM AnyTable ORDER BY a;

DROP TABLE AnyTable;

.close
