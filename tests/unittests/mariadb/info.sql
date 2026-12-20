--------------------------------------------------------------------------
-- .info command test
--------------------------------------------------------------------------
.run ../common/mariadb_setup.sql
.info behavior
.info catalog
.info client
.info feature
.info function
.info keyword
.info limit
.info schema
.info table
.info typemap
.info importmap
.format csv
.info type
.format table
-- ignore begin
.info server
.info user
-- ignore end
.quit

