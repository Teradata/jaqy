--------------------------------------------------------------------------
-- the fraction of a second in TIME columns
--------------------------------------------------------------------------
.run ../common/h2_setup.sql

CREATE TABLE TimeTable
(
	a INTEGER,
	c1 TIME(6)
);
INSERT INTO TimeTable VALUES (1, '12:34:56.123456');
INSERT INTO TimeTable VALUES (2, '12:34:56.123');
INSERT INTO TimeTable VALUES (3, '12:34:56.1234');
INSERT INTO TimeTable VALUES (4, '12:34:56');
INSERT INTO TimeTable VALUES (5, NULL);

.format table
SELECT * FROM TimeTable ORDER BY a;
.filter A < 3
SELECT * FROM TimeTable ORDER BY a;
.project C1 AS b
SELECT * FROM TimeTable ORDER BY a;
-- these have the same milliseconds
.sort C1
SELECT * FROM TimeTable;

.format csv
SELECT * FROM TimeTable ORDER BY a;
.filter A < 3
SELECT * FROM TimeTable ORDER BY a;
.project C1 AS b
SELECT * FROM TimeTable ORDER BY a;
-- these have the same milliseconds
.sort C1
SELECT * FROM TimeTable;

.format json
SELECT * FROM TimeTable ORDER BY a;
.filter A < 3
SELECT * FROM TimeTable ORDER BY a;
.project C1 AS b
SELECT * FROM TimeTable ORDER BY a;
-- these have the same milliseconds
.sort C1
SELECT * FROM TimeTable;

DROP TABLE TimeTable;

-- in arrays and rows
.format csv
SELECT ARRAY[TIME '12:34:56.123456', NULL, TIME '01:02:03'] AS a, ARRAY[ARRAY[TIME '12:34:56.123456']] AS b, ROW(1, TIME '12:34:56.123456') AS c;
.format json
.sort 1
SELECT ARRAY[TIME '12:34:56.123456', NULL, TIME '01:02:03'] AS a, ROW(1, TIME '12:34:56.123456') AS c;

.close
