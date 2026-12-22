-- The database has an error for a number that is too large.
.import csv -h whole_numbers_large_s.csv
INSERT INTO WholeTable (id, s, i, b) VALUES (?, ?, ?, ?);
.import csv -h whole_numbers_large_i.csv
INSERT INTO WholeTable (id, s, i, b) VALUES (?, ?, ?, ?);
.import csv -h whole_numbers_large_b.csv
INSERT INTO WholeTable (id, s, i, b) VALUES (?, ?, ?, ?);

-- same with JSON
.import json whole_numbers_large.json
INSERT INTO WholeTable (id, i) VALUES ({{id}}, {{i}});
.import json whole_numbers_bad.json
INSERT INTO WholeTable (id, i) VALUES ({{id}}, {{i}});
.import json whole_numbers_boolean.json
INSERT INTO WholeTable (id, s, i, b) VALUES ({{id}}, {{s}}, {{i}}, {{b}});

SELECT * FROM WholeTable ORDER BY id;
DELETE FROM WholeTable;
