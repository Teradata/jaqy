--------------------------------------------------------------------------
-- Large numbers, the fraction of a second and NULL elements in JSON
--------------------------------------------------------------------------
.run ../common/postgresql_setup.sql

CREATE TABLE MyTable (a BIGINT, b BIGINT[], c TIME, d TIME WITH TIME ZONE, e TEXT[], f INTEGER[]);
INSERT INTO MyTable VALUES (3000000000, '{9223372036854775807,-1}', '01:02:03.123456', '01:02:03.5+02', '{x,NULL,null text}', '{1,NULL}');
INSERT INTO MyTable VALUES (-9223372036854775808, '{}', '01:02:03', '01:02:03+00', NULL, '{NULL}');

.export json file_values.json
SELECT * FROM MyTable ORDER BY a;
.os cat file_values.json; echo

CREATE TABLE MyTable2 (a BIGINT, b BIGINT[], c TIME, d TIME WITH TIME ZONE, e TEXT[], f INTEGER[]);
.import json file_values.json
INSERT INTO MyTable2 VALUES ({{a}}, {{b}}, {{c}}, {{d}}, {{e}}, {{f}});
SELECT * FROM MyTable2 ORDER BY a;
SELECT COUNT(*) AS "Different rows" FROM (SELECT * FROM MyTable EXCEPT SELECT * FROM MyTable2) AS t;

DROP TABLE MyTable;
DROP TABLE MyTable2;
.close
