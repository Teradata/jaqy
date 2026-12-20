--------------------------------------------------------------------------
-- export and import SQLite data types
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:
.format csv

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

.export csv t.csv
SELECT * FROM BasicTable ORDER BY a;
DELETE FROM BasicTable;
.import csv -h -f t.csv
INSERT INTO BasicTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM BasicTable ORDER BY a;

DROP TABLE BasicTable;

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 BOOLEAN,
	c2 TINYINT,
	c3 SMALLINT,
	c4 INT,
	c5 BIGINT,
	c6 FLOAT,
	c7 DOUBLE,
	c8 NUMERIC,
	c9 DECIMAL(9,2)
);
INSERT INTO NumTable VALUES (1, TRUE, -127, -12345, -123456789, -1234567890, -1234.5, -4.5e15, -1.23, -1234567.89);
INSERT INTO NumTable VALUES (2, FALSE, 127, 12345, 123456789, 1234567890, 1234.5, 4.5e15, 12, 1234567.89);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM NumTable ORDER BY a;
DELETE FROM NumTable;
.import csv -h -f t.csv
INSERT INTO NumTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}}, {{c9}});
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

.export csv t.csv
SELECT * FROM StrTable ORDER BY a;
DELETE FROM StrTable;
.import csv -h -f t.csv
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

.export csv t.csv
SELECT * FROM TimeTable ORDER BY a;
DELETE FROM TimeTable;
.import csv -h -f t.csv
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

.export csv t.csv
SELECT * FROM JsonTable ORDER BY a;
DELETE FROM JsonTable;
.import csv -h -f t.csv
INSERT INTO JsonTable VALUES ({{a}}, {{c1}}, {{c2}});
SELECT * FROM JsonTable ORDER BY a;

DROP TABLE JsonTable;

CREATE TABLE AnyTable
(
	a  INTEGER,
	c1 INTEGER,
	c2 ANY,
	c3 ANY
) STRICT;
INSERT INTO AnyTable VALUES (1, 1, 42, X'deadbeef');
INSERT INTO AnyTable VALUES (2, 2, 'abc', X'facefeed');
INSERT INTO AnyTable VALUES (3, NULL, NULL, NULL);

.export csv t.csv
SELECT * FROM AnyTable ORDER BY a;
DELETE FROM AnyTable;
.import csv -h -f t.csv
INSERT INTO AnyTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
SELECT * FROM AnyTable ORDER BY a;

DROP TABLE AnyTable;

.close
