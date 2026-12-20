--------------------------------------------------------------------------
-- test SQL Server geospatial data types
--------------------------------------------------------------------------
.run ../common/sqlserver_setup.sql
.debug resultset on

CREATE TABLE GeoTable
(
	a  INTEGER,
	c1 GEOMETRY,
	c2 GEOMETRY,
	c3 GEOMETRY,
	c4 GEOMETRY,
	c5 GEOMETRY,
	c6 GEOMETRY,
	c7 GEOMETRY,
	c8 GEOGRAPHY
);
.format table
.desc GeoTable
.desc -s GeoTable

INSERT INTO GeoTable VALUES (1, geometry::STGeomFromText('POINT(1 2)', 0), geometry::STGeomFromText('LINESTRING(0 0,1 1)', 0), geometry::STGeomFromText('POLYGON((0 0,1 0,1 1,0 0))', 0), geometry::STGeomFromText('MULTIPOINT(0 0,1 1)', 0), geometry::STGeomFromText('MULTILINESTRING((0 0,1 1))', 0), geometry::STGeomFromText('MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 0), geometry::STGeomFromText('GEOMETRYCOLLECTION(POINT(1 2))', 0), geography::STGeomFromText('POINT(1 2)', 4326));
INSERT INTO GeoTable VALUES (2, geometry::STGeomFromText('POINT(-1.5 2.5)', 0), geometry::STGeomFromText('LINESTRING(0 0,1 1,2 0)', 0), geometry::STGeomFromText('POLYGON((0 0,9 0,9 9,0 0),(5 1,6 1,6 2,5 1))', 0), geometry::STGeomFromText('MULTIPOINT(2 2,3 3)', 0), geometry::STGeomFromText('MULTILINESTRING((0 0,1 1),(2 2,3 3))', 0), geometry::STGeomFromText('MULTIPOLYGON(((0 0,1 0,1 1,0 0)),((5 5,6 5,6 6,5 5)))', 0), geometry::STGeomFromText('GEOMETRYCOLLECTION(POINT(1 2),LINESTRING(0 0,1 1))', 0), geography::STGeomFromText('LINESTRING(0 0,1 1)', 4326));
INSERT INTO GeoTable VALUES (3, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM GeoTable ORDER BY a;
.format csv
SELECT * FROM GeoTable ORDER BY a;
.format json -p on
SELECT * FROM GeoTable ORDER BY a;

.format csv
SELECT a, c1.STAsText() AS c1, c2.STAsText() AS c2, c3.STAsText() AS c3, c4.STAsText() AS c4, c5.STAsText() AS c5, c6.STAsText() AS c6, c7.STAsText() AS c7, c8.STAsText() AS c8 FROM GeoTable ORDER BY a;

DROP TABLE GeoTable;

.close
