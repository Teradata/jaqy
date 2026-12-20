JDBC Drivers
============

Jaqy requires `JDBC drivers <https://en.wikipedia.org/wiki/JDBC_driver>`__ to function.
You will need to download them separately.  Here are some links that you may find useful.

+-------------------+----------------------------------------------------------------------------------------+
| Database          | LINK                                                                                   |
+===================+========================================================================================+
| Apache Derby      | https://db.apache.org/derby/                                                           |
+-------------------+----------------------------------------------------------------------------------------+
| DuckDB            | https://duckdb.org/docs/current/clients/java                                           |
+-------------------+----------------------------------------------------------------------------------------+
| H2                | https://www.h2database.com/html/download.html                                          |
+-------------------+----------------------------------------------------------------------------------------+
| MariaDB           | https://mariadb.com/docs/connectors/mariadb-connector-j                                |
+-------------------+----------------------------------------------------------------------------------------+
| MySQL             | https://www.mysql.com/products/connector/                                              |
+-------------------+----------------------------------------------------------------------------------------+
| PostgreSQL        | https://jdbc.postgresql.org/                                                           |
+-------------------+----------------------------------------------------------------------------------------+
| SQL Server        | https://docs.microsoft.com/en-us/sql/connect/jdbc/microsoft-jdbc-driver-for-sql-server |
+-------------------+----------------------------------------------------------------------------------------+
| SQLite            | https://github.com/xerial/sqlite-jdbc                                                  |
+-------------------+----------------------------------------------------------------------------------------+
| Teradata          | https://downloads.teradata.com/download/connectivity/jdbc-driver                       |
+-------------------+----------------------------------------------------------------------------------------+

.. note::

	Some newer drivers do not work with Java 8.  H2 2.2.224 and MariaDB
	Connector/J 3.5 are the last versions that do.

.. note::

	The Apache Derby project was retired in October 2025.  Its existing releases
	can still be downloaded and used with Jaqy, but there will be no new releases
	or fixes.
