--------------------------------------------------------------------------
-- .if command test
--------------------------------------------------------------------------
.help if

.run ../common/sqlite_setup.sql
.open sqlite::memory:

CREATE TABLE MyTable (a INTEGER, b INTEGER);

-- basic if test
SELECT * FROM MyTable ORDER BY a;
.if activityCount == 0
.rem
Test
.end rem
SELECT 1;
.rem
Test
.end rem
.end if

INSERT INTO MyTable VALUES (1, 1);

SELECT * FROM MyTable ORDER BY a;
.if activityCount == 0
.rem
Test
.end rem
SELECT 2;
.rem
Test
.end rem
.end if

-- nested ifs

SELECT 3 AS Test;
.if activityCount == 1
.if activityCount == 0
SELECT 4;
.end if
.if activityCount == 1
SELECT 5;
.end if
.end if

SELECT 6;

-- invalid if condition
.if asdf + asdf
SELECT 7;
.end if

.if activityCount
SELECT 8;
.end if


-- Testing SQL Error Code

SELECT asdf;

-- Should print the code
.if sqlError != null
.eval print(sqlError.errorCode);
.end if

SELECT asdf;

.if sqlError != null && sqlError.errorCode > 0
SELECT 'Error' AS "SQL Error";
.end if

SELECT "OK";

-- Should skip
.if sqlError != null
SELECT 'Error' AS "SQL Error";
.end if

-- A skipped .if with blocks inside.  Their .end lines do not end the .if.
.if 1 == 2
.alias skippedalias
SELECT 'alias body';
.end alias
SELECT 'Should not run 1';
.end if
.if 1 == 2
.script
print ("script body")
.end script
SELECT 'Should not run 2';
.end if
.if 1 == 2
.exec
SELECT 'exec body';
.end exec
SELECT 'Should not run 3';
.end if
.if 1 == 2
.config
{}
.end config
SELECT 'Should not run 4';
.end if
.if 1 == 2
.rem
SELECT 'rem body';
.end rem
SELECT 'Should not run 5';
.end if
SELECT 'OK' AS "After the blocks";

-- A line of spaces before a command
   
.format csv
SELECT 'OK' AS "After spaces";
.format table

DROP TABLE MyTable;

.close
