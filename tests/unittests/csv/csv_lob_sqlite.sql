--------------------------------------------------------------------------
-- CSV columns with the names of files, and the schema of the import
--------------------------------------------------------------------------
.run ../common/sqlite_setup.sql
.open sqlite::memory:
.format table

-- The file names are not the data, so column b is a CLOB and c a BLOB.
.import csv -h -e UTF-8 -j2 -k3 lib/lob_files.csv
.importschema
.importtable LobTable
.desc LobTable
SELECT * FROM LobTable ORDER BY 1;
DROP TABLE LobTable;

.close
