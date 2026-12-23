--------------------------------------------------------------------------
-- the fraction of a second in TIME columns
--------------------------------------------------------------------------
.run ../common/mariadb_setup.sql
USE vagrant;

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
.filter a < 3
SELECT * FROM TimeTable ORDER BY a;
.project c1 AS b
SELECT * FROM TimeTable ORDER BY a;
-- these have the same milliseconds
.sort c1
SELECT * FROM TimeTable;

.format csv
SELECT * FROM TimeTable ORDER BY a;
.filter a < 3
SELECT * FROM TimeTable ORDER BY a;
.project c1 AS b
SELECT * FROM TimeTable ORDER BY a;
-- these have the same milliseconds
.sort c1
SELECT * FROM TimeTable;

.format json
SELECT * FROM TimeTable ORDER BY a;
.filter a < 3
SELECT * FROM TimeTable ORDER BY a;
.project c1 AS b
SELECT * FROM TimeTable ORDER BY a;
-- these have the same milliseconds
.sort c1
SELECT * FROM TimeTable;

DROP TABLE TimeTable;

.close
