--------------------------------------------------------------------------
-- test H2 various data types
--------------------------------------------------------------------------
.run ../common/h2_setup.sql
.debug resultset on

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 BOOLEAN,
	c2 TINYINT,
	c3 SMALLINT,
	c4 INTEGER,
	c5 BIGINT,
	c6 REAL,
	c7 DOUBLE PRECISION
);
.format table
.desc NumTable
.desc -s NumTable

INSERT INTO NumTable VALUES (1, TRUE, -127, -12345, -123456789, -1234567890, -1234.5, -4.5e15);
INSERT INTO NumTable VALUES (2, FALSE, 127, 12345, 123456789, 1234567890, 1234.5, 4.5e15);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM NumTable ORDER BY a;
.format csv
SELECT * FROM NumTable ORDER BY a;
.format json -p on
SELECT * FROM NumTable ORDER BY a;

DROP TABLE NumTable;

CREATE TABLE DecTable
(
	a  INTEGER,
	c1 DECIMAL(3,2),
	c2 NUMERIC(9,2),
	c3 NUMERIC(22,2),
	c4 NUMERIC(31,2),
	c5 DECFLOAT(20)
);
.format table
.desc DecTable
.desc -s DecTable

INSERT INTO DecTable VALUES (1, -1.23, -1234567.89, -12345678901234567890.12, -12345678901234567890123456789.01, -1.5e10);
INSERT INTO DecTable VALUES (2, 1.23, 1234567.89, 12345678901234567890.12, 12345678901234567890123456789.01, 1.5e-10);
INSERT INTO DecTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM DecTable ORDER BY a;
.format csv
SELECT * FROM DecTable ORDER BY a;
.format json -p on
SELECT * FROM DecTable ORDER BY a;

DROP TABLE DecTable;

CREATE TABLE StrTable
(
	a  INTEGER,
	c1 CHAR(5),
	c2 VARCHAR(255),
	c3 VARCHAR,
	c4 VARCHAR_IGNORECASE(10),
	c5 CLOB,
	c6 ENUM('one', 'two')
);
.format table
.desc StrTable
.desc -s StrTable

INSERT INTO StrTable VALUES (1, 'abcde', 'aa', 'aa', 'Aa', 'aa', 'one');
INSERT INTO StrTable VALUES (2, 'fghij', 'bbb', 'bbb', 'Bbb', 'bbb', 'two');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM StrTable ORDER BY a;
.format csv
SELECT * FROM StrTable ORDER BY a;
.format json -p on
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

CREATE TABLE BinTable
(
	a  INTEGER,
	c1 BINARY(4),
	c2 VARBINARY(10),
	c3 BLOB,
	c4 JAVA_OBJECT
);
.format table
.desc BinTable
.desc -s BinTable

INSERT INTO BinTable VALUES (1, X'deadbeef', X'deadbeef', X'deadbeef', X'aced0005740003616263');
INSERT INTO BinTable VALUES (2, X'facefeed', X'facefeed', X'facefeed', X'aced0005740003646566');
INSERT INTO BinTable VALUES (3, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM BinTable ORDER BY a;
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
	c3 TIME(3),
	c4 TIME WITH TIME ZONE,
	c5 TIMESTAMP,
	c6 TIMESTAMP(9),
	c7 TIMESTAMP WITH TIME ZONE
);
.format table
.desc TimeTable
.desc -s TimeTable

INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56', '12:34:56.123', '12:34:56-08:00', '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56.123456789', '2001-02-03 12:34:56-08:00');
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '23:59:59.999', '12:34:56+08:00', '2002-03-04 12:34:56', '2002-03-04 12:34:56', '2001-02-03 12:34:56+08:00');
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM TimeTable ORDER BY a;
.format csv
SELECT * FROM TimeTable ORDER BY a;
.format json -p on
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE IntervalTable
(
	a   INTEGER,
	c1  INTERVAL YEAR,
	c2  INTERVAL MONTH,
	c3  INTERVAL DAY,
	c4  INTERVAL HOUR,
	c5  INTERVAL MINUTE,
	c6  INTERVAL SECOND,
	c7  INTERVAL YEAR TO MONTH,
	c8  INTERVAL DAY TO HOUR,
	c9  INTERVAL DAY TO MINUTE,
	c10 INTERVAL DAY TO SECOND,
	c11 INTERVAL HOUR TO MINUTE,
	c12 INTERVAL HOUR TO SECOND,
	c13 INTERVAL MINUTE TO SECOND
);
.format table
.desc IntervalTable
.desc -s IntervalTable

INSERT INTO IntervalTable VALUES (1, INTERVAL '3' YEAR, INTERVAL '5' MONTH, INTERVAL '7' DAY, INTERVAL '9' HOUR, INTERVAL '11' MINUTE, INTERVAL '13.5' SECOND, INTERVAL '1-2' YEAR TO MONTH, INTERVAL '1 02' DAY TO HOUR, INTERVAL '1 02:03' DAY TO MINUTE, INTERVAL '1 02:03:04.5' DAY TO SECOND, INTERVAL '1:02' HOUR TO MINUTE, INTERVAL '1:02:03.5' HOUR TO SECOND, INTERVAL '1:02.5' MINUTE TO SECOND);
INSERT INTO IntervalTable VALUES (2, INTERVAL '-4' YEAR, INTERVAL '-6' MONTH, INTERVAL '-8' DAY, INTERVAL '-10' HOUR, INTERVAL '-12' MINUTE, INTERVAL '-14' SECOND, INTERVAL '-3-4' YEAR TO MONTH, INTERVAL '-3 04' DAY TO HOUR, INTERVAL '-4 05:06' DAY TO MINUTE, INTERVAL '-6 07:08:09' DAY TO SECOND, INTERVAL '-3:04' HOUR TO MINUTE, INTERVAL '-4:05:06' HOUR TO SECOND, INTERVAL '-3:04' MINUTE TO SECOND);
INSERT INTO IntervalTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM IntervalTable ORDER BY a;
.format csv
SELECT * FROM IntervalTable ORDER BY a;
.format json -p on
SELECT * FROM IntervalTable ORDER BY a;

DROP TABLE IntervalTable;

CREATE TABLE OtherTable
(
	a  INTEGER,
	c1 JSON,
	c2 UUID
);
.format table
.desc OtherTable
.desc -s OtherTable

INSERT INTO OtherTable VALUES (1, JSON '{"a":[1,2]}', '12345678-1234-1234-1234-123456789abc');
INSERT INTO OtherTable VALUES (2, JSON '[]', '87654321-4321-4321-4321-cba987654321');
INSERT INTO OtherTable VALUES (3, NULL, NULL);

.format table
SELECT * FROM OtherTable ORDER BY a;
.format csv
SELECT * FROM OtherTable ORDER BY a;
.format json -p on
SELECT * FROM OtherTable ORDER BY a;

DROP TABLE OtherTable;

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
