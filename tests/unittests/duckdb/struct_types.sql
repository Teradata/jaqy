--------------------------------------------------------------------------
-- test DuckDB structured data types
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql
.debug resultset on

CREATE TABLE StructTable
(
	a  INTEGER,
	c1 STRUCT(x INTEGER, y VARCHAR),
	c2 STRUCT(x INTEGER, z INTEGER[]),
	c3 STRUCT(r STRUCT(x INTEGER, b BLOB), d DATE),
	c4 MAP(VARCHAR, INTEGER),
	c5 UNION(num INTEGER, str VARCHAR)
);
.format table
.desc StructTable
.desc -s StructTable

INSERT INTO StructTable VALUES (1, {'x': 1, 'y': 'a'}, {'x': 1, 'z': [2, 3]}, {'r': {'x': 1, 'b': '\xDE\xAD'::BLOB}, 'd': DATE '2001-02-03'}, MAP {'k1': 1, 'k2': 2}, 'abc');
INSERT INTO StructTable VALUES (2, {'x': NULL, 'y': NULL}, {'x': 1, 'z': NULL}, {'r': NULL, 'd': NULL}, MAP {}, 5);
INSERT INTO StructTable VALUES (3, NULL, NULL, NULL, NULL, NULL);

.format table
SELECT * FROM StructTable ORDER BY a;
.format csv
SELECT * FROM StructTable ORDER BY a;
.format json -p on
SELECT * FROM StructTable ORDER BY a;

DROP TABLE StructTable;

.close
