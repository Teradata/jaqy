--------------------------------------------------------------------------
-- test MariaDB various data types
--------------------------------------------------------------------------
.run ../common/mariadb_setup.sql
USE vagrant;
.debug resultset on

CREATE TABLE NumTable
(
	a   INTEGER,
	c1  BIT(1),
	c2  BIT(64),
	c3  TINYINT,
	c4  BOOLEAN,
	c5  SMALLINT,
	c6  MEDIUMINT,
	c7  INTEGER,
	c8  BIGINT,
	c9  FLOAT,
	c10 DOUBLE
);
.format table
.desc NumTable
.desc -s NumTable

INSERT INTO NumTable VALUES (1, b'1', 12, -127, TRUE, -12345, -123456, -123456789, -1234567890, -1234.5, -4.5e15);
INSERT INTO NumTable VALUES (2, b'0', 80, 127, FALSE, 12345, 1234567, 123456789, 1234567890, 1234.5, 4.5e15);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM NumTable ORDER BY a;
.format csv
SELECT * FROM NumTable ORDER BY a;
.format json -p on
SELECT * FROM NumTable ORDER BY a;

DROP TABLE NumTable;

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

.format table
SELECT * FROM DecTable ORDER BY a;
.format csv
SELECT * FROM DecTable ORDER BY a;
.format json -p on
SELECT * FROM DecTable ORDER BY a;

DROP TABLE DecTable;

CREATE TABLE StrTable
(
	a   INTEGER,
	c1  CHAR(5),
	c2  VARCHAR(255),
	c3  NCHAR(5),
	c4  NVARCHAR(255),
	c5  TINYTEXT,
	c6  TEXT,
	c7  MEDIUMTEXT,
	c8  LONGTEXT,
	c9  ENUM('one', 'two'),
	c10 SET('one', 'two')
);
.format table
.desc StrTable
.desc -s StrTable

INSERT INTO StrTable VALUES (1, 'abcde', 'aa', 'abcde', 'aa', 'aa', 'aa', 'aa', 'aa', 'one', 'one');
INSERT INTO StrTable VALUES (2, 'fghij', 'bbb', 'fghij', 'bbb', 'bbb', 'bbb', 'bbb', 'bbb', 'two', 'one,two');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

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
	c3 TINYBLOB,
	c4 BLOB,
	c5 MEDIUMBLOB,
	c6 LONGBLOB,
	c7 VECTOR(2)
);
.format table
.desc BinTable
.desc -s BinTable

INSERT INTO BinTable VALUES (1, X'deadbeef', X'deadbeef', X'deadbeef', X'deadbeef', X'deadbeef', X'deadbeef', VEC_FromText('[1,2]'));
INSERT INTO BinTable VALUES (2, X'facefeed', X'facefeed', X'facefeed', X'facefeed', X'facefeed', X'facefeed', VEC_FromText('[-0.5,4]'));
INSERT INTO BinTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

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
	c4 DATETIME,
	c5 DATETIME(6),
	c6 TIMESTAMP NULL,
	c7 YEAR
);
.format table
.desc TimeTable
.desc -s TimeTable

INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56', '12:34:56.123', '2001-02-03 12:34:56', '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56', 2001);
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '23:59:59.999', '2002-03-04 12:34:56', '2002-03-04 12:34:56.654321', '2001-03-04 12:34:56', 2002);
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM TimeTable ORDER BY a;
.format csv
SELECT * FROM TimeTable ORDER BY a;
.format json -p on
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TABLE OtherTable
(
	a  INTEGER,
	c1 JSON,
	c2 UUID,
	c3 INET4,
	c4 INET6,
	c5 XMLTYPE
);
.format table
.desc OtherTable
.desc -s OtherTable

INSERT INTO OtherTable VALUES (1, '{"a":[1,2]}', '12345678-1234-1234-1234-123456789abc', '192.168.0.1', '::1', '<a>1</a>');
INSERT INTO OtherTable VALUES (2, '[]', '87654321-4321-4321-4321-cba987654321', '10.0.0.1', '2001:db8::ff00:42:8329', '<b/>');
INSERT INTO OtherTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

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
	c1 BIGINT,
	c2 INTEGER UNSIGNED,
	c3 BIGINT UNSIGNED,
	c4 BIT(64)
);
INSERT INTO BigTable VALUES (1, -9223372036854775808, 0, 0, 0);
INSERT INTO BigTable VALUES (2, 9223372036854775807, 4294967295, 18446744073709551615, 18446744073709551615);
INSERT INTO BigTable VALUES (3, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM BigTable ORDER BY a;
.format csv
SELECT * FROM BigTable ORDER BY a;

DROP TABLE BigTable;

.close
