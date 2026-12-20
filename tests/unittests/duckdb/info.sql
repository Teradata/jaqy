--------------------------------------------------------------------------
-- .info command test
--------------------------------------------------------------------------
.run ../common/duckdb_setup.sql
.info behavior
.info catalog
.info client
.info feature
-- the order of these is different each time
-- ignore begin
.info function
.info keyword
-- ignore end
.info limit
.info schema
.info server
.info table
.info typemap
.info importmap
.format csv
.info type
.format table
.info user
.quit

