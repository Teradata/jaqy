--------------------------------------------------------------------------
-- Importing numbers to the columns of whole numbers
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:
.format table

CREATE TABLE WholeTable (id VARCHAR(20), s SMALLINT, i INTEGER, b BIGINT);
.run lib/whole_numbers.sql
.run lib/whole_numbers_errors.sql
DROP TABLE WholeTable;

.close
