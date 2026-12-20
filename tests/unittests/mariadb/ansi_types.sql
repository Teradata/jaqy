--------------------------------------------------------------------------
-- test SQL types
--
-- These are the statements of ../common/ansi_types.sql that MariaDB
-- supports.  The error messages of the others have the connection id, which
-- is different each time.
--------------------------------------------------------------------------
.run ../common/mariadb_setup.sql
USE vagrant;

--------------------------------------------------------------------------
-- SQL92 types
--------------------------------------------------------------------------

-- Bit (SQL 99 removed it)

-- bit string literal
SELECT B'1100' AS Test;

-- Numerical types
SELECT CAST(123456789 AS INTEGER) AS Test;
SELECT CAST(-1234567.89 AS DEC(10,2)) AS Test;
SELECT CAST(-1234567.89 AS DECIMAL(10,2)) AS Test;
SELECT CAST(-1234567.89 AS DECIMAL) AS Test;

SELECT CAST(-1234567.89 AS FLOAT) AS Test;

-- Characters

-- character string literal
SELECT 'A quick brown fox' AS Test;
-- natioinal character string literal
SELECT N'A quick brown fox' AS Test;
-- hex string literal
SELECT X'DEADBEEF' AS Test;

SELECT CAST('A quick brown fox' AS CHARACTER(20)) AS Test;
SELECT CAST('A quick brown fox' AS CHAR(20)) AS Test;

SELECT CAST('A quick brown fox' AS VARCHAR(20)) AS Test;

SELECT CAST('A quick brown fox' AS NCHAR(20)) AS Test;


-- Unicode support check
SELECT '你好，世界' AS Test;
SELECT N'你好，世界' AS Test;

-- Date/Time/Timestamp
SELECT CAST('2001-02-03' AS DATE) AS Test;
SELECT CAST('12:03:04' AS TIME) AS Test;
SELECT CAST('12:03:04.12' AS TIME(2)) AS Test;

--------------------------------------------------------------------------
-- SQL99 types
--------------------------------------------------------------------------

-- Boolean type
SELECT TRUE AS Test;
SELECT FALSE AS Test;

.close
