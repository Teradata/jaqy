--------------------------------------------------------------------------
-- .open command test
--------------------------------------------------------------------------
.help open
.open

.run ../common/sqlite_setup.sql
.open sqlite::memory:
.open sqlite::memory:
.close

.open dummy::memory:
.open -u dbc -p dbc teradata://dummy
.open -Duser=dbc teradata://dummy

.protocol dummy com.dummy.Driver
.classpath dummy /root/dummyjdbc.jar
.open dummy::memory:


-- Passwords are hidden when the command is echoed.
.open -u dbc -pdbc teradata://dummy
.open -u dbc --password=dbc teradata://dummy
.open -u dbc -Dpassword=dbc -D logmech=TD2 teradata://dummy
.open -u dbc -D password dbc teradata://dummy
.open teradata://dummy/USER=dbc,PASSWORD=dbc,TMODE=ANSI
.open postgresql://dbc:dbc@localhost/db?password=dbc&ssl=true
.if 1 == 2
.open -u dbc -p dbc teradata://dummy
.end if
