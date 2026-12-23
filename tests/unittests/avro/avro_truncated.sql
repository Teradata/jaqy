--------------------------------------------------------------------------
-- a file that is not complete has an error
--------------------------------------------------------------------------
.run ../common/h2_setup.sql

CREATE TABLE MyTable (a INTEGER, b VARCHAR(20));
.export avro t.avro
SELECT X AS a, 'row ' || X AS b FROM SYSTEM_RANGE(1, 20000);
.os head -c 100000 t.avro > t2.avro

.import avro t2.avro
.importschema
.import avro t2.avro
INSERT INTO MyTable VALUES ({{A}}, {{B}});

-- a complete file, and one without rows
DELETE FROM MyTable;
.import avro t.avro
INSERT INTO MyTable VALUES ({{A}}, {{B}});
SELECT COUNT(*) FROM MyTable;
.export avro t.avro
SELECT * FROM MyTable WHERE a < 0;
.import avro t.avro
.importschema
INSERT INTO MyTable VALUES ({{A}}, {{B}});
SELECT COUNT(*) FROM MyTable;

.close
.os rm -f t.avro t2.avro
