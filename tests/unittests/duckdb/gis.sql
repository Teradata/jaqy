--------------------------------------------------------------------------
-- test DuckDB geospatial data types
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql
.debug resultset on

CREATE TABLE GeoTable
(
	a  INTEGER,
	c1 GEOMETRY,
	c2 GEOMETRY,
	c3 GEOMETRY,
	c4 GEOMETRY,
	c5 GEOMETRY
);
.format table
.desc GeoTable
.desc -s GeoTable

INSERT INTO GeoTable VALUES (1, 'POINT(1 2)', 'POLYGON((0 0,1 0,1 1,0 0))', 'MULTILINESTRING((0 0,1 1))', 'GEOMETRYCOLLECTION(POINT(1 2))', 'POINT Z(1 2 3)');
INSERT INTO GeoTable VALUES (2, 'LINESTRING(0 0,1 1)', 'MULTIPOINT(0 0,1 1)', 'MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'POINT EMPTY', 'POINT Z(4 5 6)');
INSERT INTO GeoTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM GeoTable ORDER BY a;
.format csv
SELECT * FROM GeoTable ORDER BY a;
.format json -p on
SELECT * FROM GeoTable ORDER BY a;

.format csv
SELECT a, ST_AsText(c1) AS c1, ST_AsText(c2) AS c2, ST_AsText(c3) AS c3, ST_AsText(c4) AS c4, ST_AsText(c5) AS c5 FROM GeoTable ORDER BY a;

DROP TABLE GeoTable;

.close
