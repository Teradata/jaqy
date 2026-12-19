--------------------------------------------------------------------------
-- test the compression codecs
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:avroCodecDB;create=true

CREATE TABLE Src (a INTEGER, b VARCHAR(200), c DOUBLE);
INSERT INTO Src VALUES (1, 'the quick brown fox the quick brown fox the quick brown fox', 1.5);
INSERT INTO Src VALUES (2, NULL, -2.5);
INSERT INTO Src VALUES (3, '', NULL);
INSERT INTO Src SELECT a + 3, b, c FROM Src;
INSERT INTO Src SELECT a + 6, b, c FROM Src;
INSERT INTO Src SELECT a + 12, b, c FROM Src;
INSERT INTO Src SELECT a + 24, b, c FROM Src;
INSERT INTO Src SELECT a + 48, b, c FROM Src;
INSERT INTO Src SELECT a + 96, b, c FROM Src;
CREATE TABLE Dst (a INTEGER, b VARCHAR(200), c DOUBLE);

.export avro -c deflate c.avro
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import avro c.avro
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export avro -c snappy c.avro
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import avro c.avro
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export avro -c bzip2 c.avro
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import avro c.avro
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export avro -c xz c.avro
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import avro c.avro
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export avro -c zstandard c.avro
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import avro c.avro
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.os rm -f c.avro
.close
