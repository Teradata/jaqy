--------------------------------------------------------------------------
-- test SQLite with the type names of other databases, and STRICT tables
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:
.debug resultset on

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
.format table
.desc NumTable
.desc -s NumTable

INSERT INTO NumTable VALUES (1, TRUE, -127, -12345, -123456789, -1234567890, -1234.5, -4.5e15, -1.23, -1234567.89);
INSERT INTO NumTable VALUES (2, FALSE, 127, 12345, 123456789, 1234567890, 1234.5, 4.5e15, 12, 1234567.89);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM NumTable ORDER BY a;
.format csv
SELECT * FROM NumTable ORDER BY a;
.format json -p on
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
.format table
.desc StrTable
.desc -s StrTable

INSERT INTO StrTable VALUES (1, 'abcde', 'abcde', 'abcde', 'abcde', 'abcde');
INSERT INTO StrTable VALUES (2, 'fghij', 'fghij', 'fghij', 'fghij', 'fghij');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM StrTable ORDER BY a;
.format csv
SELECT * FROM StrTable ORDER BY a;
.format json -p on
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
.format table
.desc TimeTable
.desc -s TimeTable

INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56', '2001-02-03 12:34:56', '2001-02-03 12:34:56.123');
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '2002-03-04 12:34:56', '2002-03-04 12:34:56');
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM TimeTable ORDER BY a;
.format csv
SELECT * FROM TimeTable ORDER BY a;
.format json -p on
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE JsonTable
(
	a  INTEGER,
	c1 JSON,
	c2 JSONB
);
.format table
.desc JsonTable
.desc -s JsonTable

INSERT INTO JsonTable VALUES (1, '{"a":[1,2]}', jsonb('{"a":[1,2]}'));
INSERT INTO JsonTable VALUES (2, '[]', jsonb('[]'));
INSERT INTO JsonTable VALUES (3, NULL, NULL);

.format table
SELECT * FROM JsonTable ORDER BY a;
.format csv
SELECT * FROM JsonTable ORDER BY a;
.format json -p on
SELECT * FROM JsonTable ORDER BY a;

DROP TABLE JsonTable;

CREATE TABLE AnyTable
(
	a  INTEGER,
	c1 INTEGER,
	c2 ANY,
	c3 ANY
) STRICT;
.format table
.desc AnyTable
.desc -s AnyTable

INSERT INTO AnyTable VALUES (1, 1, 42, X'deadbeef');
INSERT INTO AnyTable VALUES (2, 2, 'abc', X'facefeed');
INSERT INTO AnyTable VALUES (3, NULL, NULL, NULL);

.format table
SELECT * FROM AnyTable ORDER BY a;
.format csv
SELECT * FROM AnyTable ORDER BY a;
.format json -p on
SELECT * FROM AnyTable ORDER BY a;

DROP TABLE AnyTable;

-- the largest integers
CREATE TABLE BigTable
(
	a  INTEGER,
	c1 BIGINT
);
INSERT INTO BigTable VALUES (1, -9223372036854775808);
INSERT INTO BigTable VALUES (2, 9223372036854775807);
INSERT INTO BigTable VALUES (3, NULL);

.format table
SELECT * FROM BigTable ORDER BY a;
.format csv
SELECT * FROM BigTable ORDER BY a;

DROP TABLE BigTable;

.close
