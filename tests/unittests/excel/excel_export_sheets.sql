--------------------------------------------------------------------------
-- .export excel test with more rows than a worksheet can have
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql

CREATE TABLE MyTable AS SELECT x AS a, DATE '2001-01-01' + CAST(x % 1000 AS INTEGER) AS b, CAST(x AS DECIMAL(10,2)) / 4 AS c, 'row ' || x AS d FROM range (1, 1048579) AS t(x);
CREATE TABLE MyTable2 (a BIGINT, b DATE, c DOUBLE, d VARCHAR);

-- exactly one worksheet
.export excel -n MyTable file_sheets.xlsx
SELECT * FROM MyTable WHERE a < 1048576 ORDER BY a;
.os unzip -p file_sheets.xlsx xl/workbook.xml | grep -o '<sheet [^>]*>'

-- three more rows
.export excel -n MyTable file_sheets.xlsx
SELECT * FROM MyTable ORDER BY a;
.os unzip -p file_sheets.xlsx xl/workbook.xml | grep -o '<sheet [^>]*>'
.os unzip -p file_sheets.xlsx xl/worksheets/sheet2.xml | grep -o '<cols>.*</cols>'

.os unzip -p file_sheets.xlsx xl/worksheets/sheet1.xml | grep -o '<row ' | wc -l | tr -d ' '

.import excel -h -n "MyTable (2)" file_sheets.xlsx
INSERT INTO MyTable2 VALUES (?, ?, ?, ?);
SELECT * FROM MyTable2 ORDER BY a;
SELECT * FROM MyTable WHERE a > 1048575 ORDER BY a;

-- The swapped rows have the limit of the columns.  The long name is cut.
.export excel -s -n "A long name for the worksheet" file_sheets.xlsx
SELECT a, b, c, d FROM MyTable WHERE a <= 16385 ORDER BY a;
.os unzip -p file_sheets.xlsx xl/workbook.xml | grep -o '<sheet [^>]*>'
.os unzip -p file_sheets.xlsx xl/worksheets/sheet1.xml | grep -o '<c ' | wc -l | tr -d ' '
.import excel -i 1 file_sheets.xlsx
.importtable SwapTable
SELECT * FROM SwapTable;

-- no rows
.export excel file_sheets.xlsx
SELECT * FROM MyTable WHERE a < 0;
.os unzip -p file_sheets.xlsx xl/workbook.xml | grep -o '<sheet [^>]*>'
.os rm -f file_sheets.xlsx

.close
