# PostgreSQL with PostGIS.  The official PostGIS image does not support ARM.
#
# The PostGIS package is for the PostgreSQL of this version of Alpine, which
# has to be the same major version.  It is in the directories of that
# PostgreSQL, so add them to the search paths.
FROM postgres:19.0-alpine3.25
RUN apk add --no-cache postgis
CMD ["postgres", \
	"-c", "extension_control_path=$system:/usr/share/postgresql19", \
	"-c", "dynamic_library_path=$libdir:/usr/lib/postgresql19"]
