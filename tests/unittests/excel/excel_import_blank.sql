--------------------------------------------------------------------------
-- .import excel test with rows without any value
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql

CREATE TABLE MyTable (a INTEGER, b VARCHAR(10));
CREATE TABLE BlankTable (id INTEGER, a INTEGER, b VARCHAR(10));
-- The text is empty, so the worksheet has these rows, but no value.
INSERT INTO BlankTable VALUES (1, NULL, ''), (2, 1, 'a'), (3, NULL, ''), (4, NULL, ''), (5, NULL, 'b'), (6, 3, ''), (7, NULL, '');

.export excel file_blank.xlsx
SELECT a, b FROM BlankTable ORDER BY id;

.import excel -h file_blank.xlsx
INSERT INTO MyTable VALUES (?, ?);
SELECT * FROM MyTable ORDER BY a;

.os rm -f file_blank.xlsx
.close
