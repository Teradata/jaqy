--------------------------------------------------------------------------
-- test DuckDB various data types
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql
.debug resultset on

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 BOOLEAN,
	c2 TINYINT,
	c3 SMALLINT,
	c4 INTEGER,
	c5 BIGINT,
	c6 HUGEINT,
	c7 FLOAT,
	c8 DOUBLE,
	c9 BIGNUM
);
.format table
.desc NumTable
.desc -s NumTable

INSERT INTO NumTable VALUES (1, TRUE, -127, -12345, -123456789, -1234567890, -12345678901234567890123456789, -1234.5, -4.5e15, '-1234567890123456789012345678901234567890');
INSERT INTO NumTable VALUES (2, FALSE, 127, 12345, 123456789, 1234567890, 12345678901234567890123456789, 1234.5, 4.5e15, '1234567890123456789012345678901234567890');
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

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
	c1 UTINYINT,
	c2 USMALLINT,
	c3 UINTEGER,
	c4 UBIGINT,
	c5 UHUGEINT
);
.format table
.desc UnsignedTable
.desc -s UnsignedTable

INSERT INTO UnsignedTable VALUES (1, 0, 0, 0, 0, 0);
INSERT INTO UnsignedTable VALUES (2, 255, 65535, 123456789, 18446744073709551615, 12345678901234567890123456789);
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
	a  INTEGER,
	c1 VARCHAR,
	c2 ENUM('one', 'two'),
	c3 BIT,
	c4 BLOB
);
.format table
.desc StrTable
.desc -s StrTable

INSERT INTO StrTable VALUES (1, 'aa', 'one', '10101', '\xDE\xAD\xBE\xEF');
INSERT INTO StrTable VALUES (2, 'bbb', 'two', '0', '\xFA\xCE\xFE\xED');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM StrTable ORDER BY a;
.format csv
SELECT * FROM StrTable ORDER BY a;
.format json -p on
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

CREATE TABLE TimeTable
(
	a   INTEGER,
	c1  DATE,
	c2  TIME,
	c3  TIME_NS,
	c4  TIMETZ,
	c5  TIMESTAMP,
	c6  TIMESTAMP_S,
	c7  TIMESTAMP_MS,
	c8  TIMESTAMP_NS,
	c9  TIMESTAMPTZ,
	c10 INTERVAL
);
.format table
.desc TimeTable
.desc -s TimeTable

INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56.123456', '12:34:56.123456789', '12:34:56-08:00', '2001-02-03 12:34:56.123456', '2001-02-03 12:34:56', '2001-02-03 12:34:56.123', '2001-02-03 12:34:56.123456789', '2001-02-03 12:34:56-08:00', '1 year 2 days 03:04:05');
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '23:59:59', '12:34:56+08:00', '2002-03-04 12:34:56', '2002-03-04 12:34:56', '2002-03-04 12:34:56', '2002-03-04 12:34:56', '2001-02-03 12:34:56+08:00', '-6 months');
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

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
	c3 VARIANT
);
.format table
.desc OtherTable
.desc -s OtherTable

INSERT INTO OtherTable VALUES (1, '{"a":[1,2]}', '12345678-1234-1234-1234-123456789abc', 42);
INSERT INTO OtherTable VALUES (2, '[]', '87654321-4321-4321-4321-cba987654321', 'abc');
INSERT INTO OtherTable VALUES (3, NULL, NULL, NULL);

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
	c2 UINTEGER,
	c3 HUGEINT,
	c4 UHUGEINT
);
INSERT INTO BigTable VALUES (1, -9223372036854775808, 0, -170141183460469231731687303715884105727, 0);
INSERT INTO BigTable VALUES (2, 9223372036854775807, 4294967295, 170141183460469231731687303715884105727, 340282366920938463463374607431768211455);
INSERT INTO BigTable VALUES (3, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM BigTable ORDER BY a;
.format csv
SELECT * FROM BigTable ORDER BY a;

DROP TABLE BigTable;

.close
