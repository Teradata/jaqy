--------------------------------------------------------------------------
-- test MySQL geospatial data types
--------------------------------------------------------------------------
.run ../common/mysql_setup.sql
USE vagrant;
.debug resultset on

CREATE TABLE GeoTable
(
	a  INTEGER,
	c1 GEOMETRY,
	c2 POINT,
	c3 LINESTRING,
	c4 POLYGON,
	c5 MULTIPOINT,
	c6 MULTILINESTRING,
	c7 MULTIPOLYGON,
	c8 GEOMETRYCOLLECTION,
	c9 POINT SRID 4326
);
.format table
.desc GeoTable
.desc -s GeoTable

INSERT INTO GeoTable VALUES (1, ST_GeomFromText('POINT(1 2)'), ST_GeomFromText('POINT(1 2)'), ST_GeomFromText('LINESTRING(0 0,1 1)'), ST_GeomFromText('POLYGON((0 0,1 0,1 1,0 0))'), ST_GeomFromText('MULTIPOINT(0 0,1 1)'), ST_GeomFromText('MULTILINESTRING((0 0,1 1))'), ST_GeomFromText('MULTIPOLYGON(((0 0,1 0,1 1,0 0)))'), ST_GeomFromText('GEOMETRYCOLLECTION(POINT(1 2))'), ST_GeomFromText('POINT(1 2)', 4326));
INSERT INTO GeoTable VALUES (2, ST_GeomFromText('LINESTRING(0 0,1 1)'), ST_GeomFromText('POINT(-1.5 2.5)'), ST_GeomFromText('LINESTRING(0 0,1 1,2 0)'), ST_GeomFromText('POLYGON((0 0,9 0,9 9,0 0),(5 1,6 1,6 2,5 1))'), ST_GeomFromText('MULTIPOINT(2 2,3 3)'), ST_GeomFromText('MULTILINESTRING((0 0,1 1),(2 2,3 3))'), ST_GeomFromText('MULTIPOLYGON(((0 0,1 0,1 1,0 0)),((5 5,6 5,6 6,5 5)))'), ST_GeomFromText('GEOMETRYCOLLECTION(POINT(1 2),LINESTRING(0 0,1 1))'), ST_GeomFromText('POINT(-1.5 2.5)', 4326));
INSERT INTO GeoTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM GeoTable ORDER BY a;
.format csv
SELECT * FROM GeoTable ORDER BY a;
.format json -p on
SELECT * FROM GeoTable ORDER BY a;

.format csv
SELECT a, ST_AsText(c1) AS c1, ST_AsText(c2) AS c2, ST_AsText(c3) AS c3, ST_AsText(c4) AS c4, ST_AsText(c5) AS c5, ST_AsText(c6) AS c6, ST_AsText(c7) AS c7, ST_AsText(c8) AS c8, ST_AsText(c9) AS c9 FROM GeoTable ORDER BY a;

DROP TABLE GeoTable;

.close
