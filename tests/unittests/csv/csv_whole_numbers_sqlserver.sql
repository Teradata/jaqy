--------------------------------------------------------------------------
-- Importing numbers to the columns of whole numbers
--------------------------------------------------------------------------
.run ../common/sqlserver_setup.sql
.format table

CREATE TABLE WholeTable (id VARCHAR(20), s SMALLINT, i INTEGER, b BIGINT);
.run lib/whole_numbers.sql
.run lib/whole_numbers_errors.sql
DROP TABLE WholeTable;

-- TINYINT of SQL Server has no sign.
CREATE TABLE TinyTable (a TINYINT);
.import csv lib/tinyint.csv
INSERT INTO TinyTable VALUES (?);
SELECT * FROM TinyTable;
DROP TABLE TinyTable;

.close
