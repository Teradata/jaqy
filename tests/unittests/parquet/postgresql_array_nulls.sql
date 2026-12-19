--------------------------------------------------------------------------
-- test PostgreSQL arrays with NULL elements
--------------------------------------------------------------------------
.run ../common/postgresql_setup.sql

CREATE TABLE NullSrc
(
	a  INTEGER,
	bool BOOLEAN[],
	i2 SMALLINT[],
	i4 INTEGER[],
	i8 BIGINT[],
	f4 REAL[],
	f8 DOUBLE PRECISION[],
	n DECIMAL(9,2)[],
	t TEXT[],
	v VARCHAR(10)[],
	b BYTEA[],
	d DATE[],
	ts TIMESTAMP[]
);

CREATE TABLE NullDst
(
	a  INTEGER,
	bool BOOLEAN[],
	i2 SMALLINT[],
	i4 INTEGER[],
	i8 BIGINT[],
	f4 REAL[],
	f8 DOUBLE PRECISION[],
	n DECIMAL(9,2)[],
	t TEXT[],
	v VARCHAR(10)[],
	b BYTEA[],
	d DATE[],
	ts TIMESTAMP[]
);

INSERT INTO NullSrc VALUES (1, '{t,NULL,f}', '{1,NULL}', '{NULL,-5}', '{NULL,NULL}', '{1.5,NULL}', '{NULL,-2.5}', '{1.50,NULL}', '{a,NULL,"NULL",""}', '{NULL,b}', '{"\\xdead",NULL}', '{2001-02-03,NULL}', '{NULL,"2001-02-03 12:34:56"}');
INSERT INTO NullSrc VALUES (2, '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}', '{}');
INSERT INTO NullSrc (a) VALUES (3);

.export pq n.parquet
SELECT * FROM NullSrc ORDER BY a;
.import pq n.parquet
INSERT INTO NullDst VALUES ({{a}}, {{bool}}, {{i2}}, {{i4}}, {{i8}}, {{f4}}, {{f8}}, {{n}}, {{t}}, {{v}}, {{b}}, {{d}}, {{ts}});

SELECT a, bool, i2, i4, i8, f4, f8, n, t, v, d, ts FROM NullDst ORDER BY a;
-- every column has to be the same as the original one
SELECT s.a, s.bool IS NOT DISTINCT FROM d.bool AND s.i2 IS NOT DISTINCT FROM d.i2 AND s.i4 IS NOT DISTINCT FROM d.i4 AND s.i8 IS NOT DISTINCT FROM d.i8 AND s.f4 IS NOT DISTINCT FROM d.f4 AND s.f8 IS NOT DISTINCT FROM d.f8 AND s.n IS NOT DISTINCT FROM d.n AND s.t IS NOT DISTINCT FROM d.t AND s.v IS NOT DISTINCT FROM d.v AND s.b IS NOT DISTINCT FROM d.b AND s.d IS NOT DISTINCT FROM d.d AND s.ts IS NOT DISTINCT FROM d.ts AS same
FROM NullSrc s LEFT JOIN NullDst d ON s.a = d.a ORDER BY s.a;

.os rm -f n.parquet
DROP TABLE NullSrc;
DROP TABLE NullDst;
.close
