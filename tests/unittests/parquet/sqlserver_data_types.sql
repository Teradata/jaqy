--------------------------------------------------------------------------
-- export and import SQL Server data types
--------------------------------------------------------------------------
.run ../common/sqlserver_setup.sql
.format csv

-- These types are not here, since they are not the same after the import:
-- DATETIMEOFFSET, JSON, HIERARCHYID, SQL_VARIANT, GEOMETRY,
-- GEOGRAPHY

CREATE TABLE NumTable
(
	a  INTEGER,
	c1 BIT,
	c2 TINYINT,
	c3 SMALLINT,
	c4 INT,
	c5 BIGINT,
	c6 REAL,
	c7 FLOAT
);
INSERT INTO NumTable VALUES (1, 1, 0, -12345, -123456789, -1234567890, -1234.5, -4.5e15);
INSERT INTO NumTable VALUES (2, 0, 255, 12345, 123456789, 1234567890, 1234.5, 4.5e15);
INSERT INTO NumTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM NumTable ORDER BY a;
DELETE FROM NumTable;
.import pq t.parquet
INSERT INTO NumTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}});
SELECT * FROM NumTable ORDER BY a;

DROP TABLE NumTable;

CREATE TABLE DecTable
(
	a  INTEGER,
	c1 DECIMAL(3,2),
	c2 NUMERIC(9,2),
	c3 DECIMAL(22,2),
	c4 DECIMAL(31,2),
	c5 SMALLMONEY,
	c6 MONEY
);
INSERT INTO DecTable VALUES (1, -1.23, -1234567.89, -12345678901234567890.12, -12345678901234567890123456789.01, -1234.5678, -1234567890.1234);
INSERT INTO DecTable VALUES (2, 1.23, 1234567.89, 12345678901234567890.12, 12345678901234567890123456789.01, 1234.5678, 1234567890.1234);
INSERT INTO DecTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM DecTable ORDER BY a;
DELETE FROM DecTable;
.import pq t.parquet
INSERT INTO DecTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}});
SELECT * FROM DecTable ORDER BY a;

DROP TABLE DecTable;

CREATE TABLE StrTable
(
	a  INTEGER,
	c1 CHAR(5),
	c2 VARCHAR(255),
	c3 VARCHAR(MAX),
	c4 TEXT,
	c5 NCHAR(5),
	c6 NVARCHAR(255),
	c7 NVARCHAR(MAX),
	c8 NTEXT,
	c9 SYSNAME NULL
);
INSERT INTO StrTable VALUES (1, 'abcde', 'abcde', 'abcde', 'abcde', 'abcde', 'abcde', 'abcde', 'abcde', 'abcde');
INSERT INTO StrTable VALUES (2, 'fghij', 'fghij', 'fghij', 'fghij', 'fghij', 'fghij', 'fghij', 'fghij', 'fghij');
INSERT INTO StrTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM StrTable ORDER BY a;
DELETE FROM StrTable;
.import pq t.parquet
INSERT INTO StrTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}}, {{c6}}, {{c7}}, {{c8}}, {{c9}});
SELECT * FROM StrTable ORDER BY a;

DROP TABLE StrTable;

CREATE TABLE BinTable
(
	a  INTEGER,
	c1 BINARY(4),
	c2 VARBINARY(10),
	c3 VARBINARY(MAX),
	c4 IMAGE
);
INSERT INTO BinTable VALUES (1, 0xdeadbeef, 0xdeadbeef, 0xdeadbeef, 0xdeadbeef);
INSERT INTO BinTable VALUES (2, 0xfacefeed, 0xfacefeed, 0xfacefeed, 0xfacefeed);
INSERT INTO BinTable VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM BinTable ORDER BY a;
DELETE FROM BinTable;
.import pq t.parquet
INSERT INTO BinTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM BinTable ORDER BY a;

DROP TABLE BinTable;

CREATE TABLE TimeTable
(
	a  INTEGER,
	c1 DATE,
	c2 TIME(0),
	c3 SMALLDATETIME,
	c4 DATETIME,
	c5 DATETIME2
);
INSERT INTO TimeTable VALUES (1, '2001-02-03', '12:34:56', '2001-02-03 12:34:00', '2001-02-03 12:34:56.123', '2001-02-03 12:34:56.1234567');
INSERT INTO TimeTable VALUES (2, '2001-03-04', '23:59:59', '2002-03-04 12:34:00', '2002-03-04 12:34:56', '2002-03-04 12:34:56');
INSERT INTO TimeTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM TimeTable ORDER BY a;
DELETE FROM TimeTable;
.import pq t.parquet
INSERT INTO TimeTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}}, {{c5}});
SELECT * FROM TimeTable ORDER BY a;

DROP TABLE TimeTable;

CREATE TYPE PhoneNumber FROM VARCHAR(20);
CREATE TABLE OtherTable
(
	a  INTEGER,
	c1 UNIQUEIDENTIFIER,
	c2 XML,
	c3 VECTOR(2),
	c4 PhoneNumber
);
INSERT INTO OtherTable VALUES (1, '12345678-1234-1234-1234-123456789ABC', '<a>1</a>', '[1,2]', '555-1234');
INSERT INTO OtherTable VALUES (2, '87654321-4321-4321-4321-CBA987654321', '<b/>', '[-0.5,4]', '555-4321');
INSERT INTO OtherTable VALUES (3, NULL, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM OtherTable ORDER BY a;
DELETE FROM OtherTable;
.import pq t.parquet
INSERT INTO OtherTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}}, {{c4}});
SELECT * FROM OtherTable ORDER BY a;

DROP TABLE OtherTable;
DROP TYPE PhoneNumber;

-- small numbers, and the fraction of a second
CREATE TABLE ExactTable
(
	a  INTEGER,
	c1 TINYINT,
	c2 SMALLINT,
	c3 TIME
);
INSERT INTO ExactTable VALUES (1, 255, 32767, '12:34:56.1234567');
INSERT INTO ExactTable VALUES (2, 0, -32768, '00:00:00');
INSERT INTO ExactTable VALUES (3, NULL, NULL, NULL);

.export pq t.parquet
SELECT * FROM ExactTable ORDER BY a;
-- the rows are in memory
.export pq t2.parquet
.sort a DESC
SELECT * FROM ExactTable;
DELETE FROM ExactTable;
.import pq t.parquet
INSERT INTO ExactTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
.import pq t2.parquet
INSERT INTO ExactTable VALUES ({{a}}, {{c1}}, {{c2}}, {{c3}});
SELECT * FROM ExactTable ORDER BY a;

DROP TABLE ExactTable;

.close
