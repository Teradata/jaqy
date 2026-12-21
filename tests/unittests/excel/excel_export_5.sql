--------------------------------------------------------------------------
-- .export excel with more rows than are kept in memory
--------------------------------------------------------------------------
.run ../common/postgresql_setup.sql

CREATE TABLE MyTable(a INTEGER, b DATE, c TIMESTAMP, d NUMERIC(10,2), e VARCHAR(100));
INSERT INTO MyTable
SELECT x,
       DATE '2001-01-01' + x,
       TIMESTAMP '2001-01-01 01:02:03' + x * INTERVAL '1 minute',
       x * 1.25,
       'row ' || x
FROM generate_series (1, 2500) AS x;

.export excel file5.xlsx
SELECT * FROM MyTable ORDER BY a;

-- the column widths, and the number of rows written
.os unzip -p file5.xlsx xl/worksheets/sheet1.xml | grep -o '<cols>.*</cols>'
.os unzip -p file5.xlsx xl/worksheets/sheet1.xml | grep -o '<row ' | wc -l | tr -d ' '

CREATE TABLE MyTable2(a INTEGER, b DATE, c TIMESTAMP, d NUMERIC(10,2), e VARCHAR(100));
.import excel -h file5.xlsx
INSERT INTO MyTable2 VALUES (?, ?, ?, ?, ?);
SELECT COUNT(*) FROM MyTable2;
SELECT COUNT(*) AS "Different rows" FROM (SELECT * FROM MyTable EXCEPT SELECT * FROM MyTable2) AS t;
SELECT * FROM MyTable2 WHERE a IN (1, 1000, 1001, 2000, 2001, 2500) ORDER BY a;

DROP TABLE MyTable;
DROP TABLE MyTable2;
.os rm -f file5.xlsx
