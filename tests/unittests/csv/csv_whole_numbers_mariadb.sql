--------------------------------------------------------------------------
-- Importing numbers to the columns of whole numbers
--------------------------------------------------------------------------
.run ../common/mariadb_setup.sql
USE vagrant;
.format table

CREATE TABLE WholeTable (id VARCHAR(20), s SMALLINT, i INTEGER, b BIGINT);
.run lib/whole_numbers.sql
-- The errors have the connection number, which is not always the same.
DROP TABLE WholeTable;

.close
