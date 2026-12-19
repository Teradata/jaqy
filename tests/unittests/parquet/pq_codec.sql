--------------------------------------------------------------------------
-- test the compression codecs
--------------------------------------------------------------------------
.run ../common/derby_setup.sql
.open derby:memory:pqCodecDB;create=true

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

.export pq -c snappy c.parquet
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import pq c.parquet
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export pq -c gzip c.parquet
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import pq c.parquet
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export pq -c zstd c.parquet
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import pq c.parquet
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export pq -c lz4 c.parquet
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import pq c.parquet
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export pq -c lz4_raw c.parquet
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import pq c.parquet
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

.export pq -c lzo c.parquet
SELECT * FROM Src ORDER BY a;
DELETE FROM Dst;
.import pq c.parquet
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});
SELECT count(*) AS cnt, sum(a) AS total FROM Dst;
SELECT count(*) AS missing FROM (SELECT * FROM Src EXCEPT SELECT * FROM Dst) x;

-- cannot be exported
.export pq -c brotli c.parquet
SELECT * FROM Src ORDER BY a;

-- written by another program
DELETE FROM Dst;
.import pq data/file2.parquet.br
INSERT INTO Dst VALUES ({{a}}, {{b}}, {{c}});
SELECT * FROM Dst ORDER BY a;

-- a damaged file has to be reported
.export pq -c snappy c.parquet
SELECT * FROM Src ORDER BY a;
.os dd if=/dev/zero of=c.parquet bs=1 seek=40 count=100 conv=notrunc 2> /dev/null
DELETE FROM Dst;
.import pq c.parquet
INSERT INTO Dst VALUES ({{A}}, {{B}}, {{C}});

.os rm -f c.parquet
.close
