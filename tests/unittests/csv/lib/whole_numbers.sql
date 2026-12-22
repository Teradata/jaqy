-- numbers that fit
.import csv -h whole_numbers.csv
INSERT INTO WholeTable (id, s, i, b) VALUES (?, ?, ?, ?);

-- The database rounds, or cuts, a fraction.
.import csv -h whole_numbers_fraction.csv
INSERT INTO WholeTable (id, s, i, b) VALUES (?, ?, ?, ?);

SELECT * FROM WholeTable ORDER BY id;
DELETE FROM WholeTable;

-- same with JSON
.import json whole_numbers.json
INSERT INTO WholeTable (id, s, i, b) VALUES ({{id}}, {{s}}, {{i}}, {{b}});

SELECT * FROM WholeTable ORDER BY id;
DELETE FROM WholeTable;
