--------------------------------------------------------------------------
-- test PostGIS data type
--------------------------------------------------------------------------
.run ../common/postgresql_setup.sql
.debug resultset on

CREATE EXTENSION postgis;

CREATE TABLE GeoTable
(
	a  INTEGER,
	c1 Geography
);
.format table
.desc GeoTable
.desc -s GeoTable

INSERT INTO GeoTable VALUES (1, 'POINT(0 0)');
INSERT INTO GeoTable VALUES (2, 'POINT(1 1 1)');
INSERT INTO GeoTable VALUES (3, 'POINT EMPTY');
INSERT INTO GeoTable VALUES (4, 'LINESTRING(0 0,1 1)');
INSERT INTO GeoTable VALUES (5, 'SRID=4269;POINT(1.5 1.5)');

.format csv
SELECT * FROM GeoTable ORDER BY a;
SELECT a, ST_AsText(c1) FROM GeoTable ORDER BY a;
SELECT a, ST_AsEWKT(c1) FROM GeoTable ORDER BY a;

DROP TABLE GeoTable;

CREATE TABLE GisTable
(
	a   INTEGER,
	c1  GEOMETRY,
	c2  GEOMETRY(POINT),
	c3  GEOMETRY(LINESTRING),
	c4  GEOMETRY(POLYGON),
	c5  GEOMETRY(MULTIPOINT),
	c6  GEOMETRY(MULTILINESTRING),
	c7  GEOMETRY(MULTIPOLYGON),
	c8  GEOMETRY(GEOMETRYCOLLECTION),
	c9  GEOMETRY(POINT, 4326),
	c10 GEOMETRY(POINTZ),
	c11 GEOGRAPHY,
	c12 BOX2D,
	c13 BOX3D
);
.format table
.desc GisTable
.desc -s GisTable

INSERT INTO GisTable VALUES (1, 'POINT(1 2)', 'POINT(1 2)', 'LINESTRING(0 0,1 1)', 'POLYGON((0 0,1 0,1 1,0 0))', 'MULTIPOINT(0 0,1 1)', 'MULTILINESTRING((0 0,1 1))', 'MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'GEOMETRYCOLLECTION(POINT(1 2))', 'SRID=4326;POINT(1 2)', 'POINT Z(1 2 3)', 'POINT(1 2)', 'BOX(0 0,1 1)', 'BOX3D(0 0 0,1 1 1)');
INSERT INTO GisTable VALUES (2, 'LINESTRING(0 0,1 1)', 'POINT(-1.5 2.5)', 'LINESTRING(0 0,1 1,2 0)', 'POLYGON((0 0,9 0,9 9,0 0),(5 1,6 1,6 2,5 1))', 'MULTIPOINT(2 2,3 3)', 'MULTILINESTRING((0 0,1 1),(2 2,3 3))', 'MULTIPOLYGON(((0 0,1 0,1 1,0 0)),((5 5,6 5,6 6,5 5)))', 'GEOMETRYCOLLECTION(POINT(1 2),LINESTRING(0 0,1 1))', 'SRID=4326;POINT(-1.5 2.5)', 'POINT Z(4 5 6)', 'LINESTRING(0 0,1 1)', 'BOX(1 2,3 4)', 'BOX3D(1 2 3,4 5 6)');
INSERT INTO GisTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM GisTable ORDER BY a;
.format csv
SELECT * FROM GisTable ORDER BY a;
.format json -p on
SELECT * FROM GisTable ORDER BY a;

.format csv
SELECT a, ST_AsEWKT(c1) AS c1, ST_AsEWKT(c2) AS c2, ST_AsEWKT(c3) AS c3, ST_AsEWKT(c4) AS c4, ST_AsEWKT(c5) AS c5, ST_AsEWKT(c6) AS c6, ST_AsEWKT(c7) AS c7, ST_AsEWKT(c8) AS c8, ST_AsEWKT(c9) AS c9, ST_AsEWKT(c10) AS c10, ST_AsEWKT(c11) AS c11 FROM GisTable ORDER BY a;

DROP TABLE GisTable;

DROP EXTENSION postgis;

.close
