--------------------------------------------------------------------------
-- test MySQL various data types
--------------------------------------------------------------------------
.run ../common/mysql_setup.sql
USE vagrant;
.debug resultset on

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 BIT(64),
	c2 TINYINT,
	c3 BOOLEAN,
	c4 SMALLINT,
	c5 MEDIUMINT,
	c6 INTEGER,
	c7 BIGINT,
	c8 FLOAT,
	c9 DOUBLE
);
.format table
.desc NumTable
.desc -s NumTable

INSERT INTO NumTable VALUES (1, 12, -127, true, -12345, -123456, -123456789, -1234567890, -1234.5, -4.5e15);
INSERT INTO NumTable VALUES (2, 80, 127, false, 12345, 1234567, 123456789, 1234567890, 1234.5, 4.5e15);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format csv
SELECT * FROM NumTable ORDER BY a;
.format json -p on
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
.format table
.desc DecTable
.desc -s DecTable

INSERT INTO DecTable VALUES (1, -1.23, -1234567.89, -12345678901234567890.12, -12345678901234567890123456789.01);
INSERT INTO DecTable VALUES (2, 1.23, 1234567.89, 12345678901234567890.12, 12345678901234567890123456789.01);
INSERT INTO DecTable VALUES (3, NULL, NULL, NULL, NULL);

.format csv
SELECT * FROM DecTable ORDER BY a;
.format json -p on
SELECT * FROM DecTable ORDER BY a;

DROP TABLE DecTable;

CREATE TABLE StrTable
(
	a  INTEGER,
	c1 VARCHAR(255),
	c2 CHAR(1),
	c3 CHAR(5),
	c4 TEXT,
	c5 SET('one', 'two')
);
.format table
.desc StrTable
.desc -s StrTable

INSERT INTO StrTable VALUES (1, 'aa', 'A', 'abcde', 'aaaaa', 'one');
INSERT INTO StrTable VALUES (2, 'bbb', 'B', 'fghij', 'bbbbb', 'two');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.format csv
SELECT * FROM StrTable ORDER BY a;
.format json -p on
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

CREATE TABLE BinTable
(
	a  INTEGER,
	c1 BINARY(10),
	c2 VARBINARY(10),
	c3 BLOB,
	c4 ENUM('a','b','c') CHARACTER SET BINARY
);
.format table
.desc BinTable
.desc -s BinTable

INSERT INTO BinTable VALUES (1, X'deadbeef', X'deadbeef', X'deadbeef', 'a');
INSERT INTO BinTable VALUES (2, X'facefeed', X'facefeed', X'facefeed', 'b');
INSERT INTO BinTable VALUES (3, NULL, NULL, NULL, NULL);

.format csv
SELECT * FROM BinTable ORDER BY a;
.format json -p on
SELECT * FROM BinTable ORDER BY a;

DROP TABLE BinTable;

CREATE TABLE TimeTable
(
	a  INTEGER,
	c1 DATE,
	c2 TIME,
	c3 DATETIME,
	c4 TIMESTAMP,
	c5 YEAR
);
.format table
.desc TimeTable

INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56', '2001-02-03 12:34:56', '2001-02-03 12:34:56', 2001);
INSERT INTO TimeTable VALUES (2, '2001-03-04', '12:34:56', '2002-03-04 12:34:56', '2001-03-04 12:34:56', 2002);
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, '2001-03-04 12:34:56', NULL);

.format csv
SELECT * FROM TimeTable ORDER BY a;
.format json -p on
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE BitTable
(
	a  INTEGER,
	c1 BIT(1),
	c2 REAL,
	c3 SERIAL
);
.format table
.desc BitTable
.desc -s BitTable

INSERT INTO BitTable VALUES (1, b'1', -4.5e15, 1);
INSERT INTO BitTable VALUES (2, b'0', 4.5e15, 2);
INSERT INTO BitTable VALUES (3, NULL, NULL, 3);

.format table
SELECT * FROM BitTable ORDER BY a;
.format csv
SELECT * FROM BitTable ORDER BY a;
.format json -p on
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
.format table
.desc UnsignedTable
.desc -s UnsignedTable

INSERT INTO UnsignedTable VALUES (1, 0, 0, 0, 0, 0);
INSERT INTO UnsignedTable VALUES (2, 255, 65535, 16777215, 123456789, 1234567890);
INSERT INTO UnsignedTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM UnsignedTable ORDER BY a;
.format csv
SELECT * FROM UnsignedTable ORDER BY a;
.format json -p on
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
.format table
.desc StrTable2
.desc -s StrTable2

INSERT INTO StrTable2 VALUES (1, 'aa', 'aa', 'aa', 'aa', 'aa', 'one');
INSERT INTO StrTable2 VALUES (2, 'bbb', 'bbb', 'bbb', 'bbb', 'bbb', 'two');
INSERT INTO StrTable2 VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM StrTable2 ORDER BY a;
.format csv
SELECT * FROM StrTable2 ORDER BY a;
.format json -p on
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
.format table
.desc BinTable2
.desc -s BinTable2

INSERT INTO BinTable2 VALUES (1, X'deadbeef', X'deadbeef', X'deadbeef', STRING_TO_VECTOR('[1,2]'));
INSERT INTO BinTable2 VALUES (2, X'facefeed', X'facefeed', X'facefeed', STRING_TO_VECTOR('[-0.5,4]'));
INSERT INTO BinTable2 VALUES (3, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM BinTable2 ORDER BY a;
.format csv
SELECT * FROM BinTable2 ORDER BY a;
.format json -p on
SELECT * FROM BinTable2 ORDER BY a;

DROP TABLE BinTable2;

CREATE TABLE TimeTable2
(
	a  INTEGER,
	c1 TIME(3),
	c2 DATETIME(6),
	c3 TIMESTAMP(6) NULL
);
.format table
.desc TimeTable2
.desc -s TimeTable2

INSERT INTO TimeTable2 VALUES (1, '12:34:56.123', '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56.123456');
INSERT INTO TimeTable2 VALUES (2, '23:59:59.999', '2002-03-04 12:34:56.654321', '2002-03-04 12:34:56.654321');
INSERT INTO TimeTable2 VALUES (3, NULL, NULL, NULL);

.format table
SELECT * FROM TimeTable2 ORDER BY a;
.format csv
SELECT * FROM TimeTable2 ORDER BY a;
.format json -p on
SELECT * FROM TimeTable2 ORDER BY a;

DROP TABLE TimeTable2;

CREATE TABLE JsonTable
(
	a  INTEGER,
	c1 JSON
);
.format table
.desc JsonTable
.desc -s JsonTable

INSERT INTO JsonTable VALUES (1, '{"a":[1,2]}');
INSERT INTO JsonTable VALUES (2, '[]');
INSERT INTO JsonTable VALUES (3, NULL);

.format table
SELECT * FROM JsonTable ORDER BY a;
.format csv
SELECT * FROM JsonTable ORDER BY a;
.format json -p on
SELECT * FROM JsonTable ORDER BY a;

DROP TABLE JsonTable;

-- the largest integers
CREATE TABLE BigTable
(
	a  INTEGER,
	c1 BIGINT,
	c2 INTEGER UNSIGNED,
	c3 BIGINT UNSIGNED
);
INSERT INTO BigTable VALUES (1, -9223372036854775808, 0, 0);
INSERT INTO BigTable VALUES (2, 9223372036854775807, 4294967295, 18446744073709551615);
INSERT INTO BigTable VALUES (3, NULL, NULL, NULL);

.format table
SELECT * FROM BigTable ORDER BY a;
.format csv
SELECT * FROM BigTable ORDER BY a;

DROP TABLE BigTable;

.close
