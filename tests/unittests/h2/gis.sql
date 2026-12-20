--------------------------------------------------------------------------
-- test H2 geospatial data types
--------------------------------------------------------------------------
.run ../common/h2_setup.sql
.debug resultset on

CREATE TABLE GeoTable
(
	a  INTEGER,
	c1 GEOMETRY,
	c2 GEOMETRY,
	c3 GEOMETRY,
	c4 GEOMETRY,
	c5 GEOMETRY(POINT, 4326),
	c6 GEOMETRY(POINT Z)
);
.format table
.desc GeoTable
.desc -s GeoTable

INSERT INTO GeoTable VALUES (1, 'POINT(1 2)', 'POLYGON((0 0,1 0,1 1,0 0))', 'MULTILINESTRING((0 0,1 1))', 'GEOMETRYCOLLECTION(POINT(1 2))', 'SRID=4326;POINT(1 2)', 'POINT Z(1 2 3)');
INSERT INTO GeoTable VALUES (2, 'LINESTRING(0 0,1 1)', 'MULTIPOINT(0 0,1 1)', 'MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'POINT EMPTY', 'SRID=4326;POINT(-1.5 2.5)', 'POINT Z(4 5 6)');
INSERT INTO GeoTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM GeoTable ORDER BY a;
.format csv
SELECT * FROM GeoTable ORDER BY a;
.format json -p on
SELECT * FROM GeoTable ORDER BY a;

DROP TABLE GeoTable;

.close
