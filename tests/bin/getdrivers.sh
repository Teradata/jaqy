#!/bin/bash
#
# Download the JDBC drivers that are too large to be in git.
#
# DuckDB JDBC driver contains the entire database, so the one for this
# platform is downloaded.  Nothing is done if it is already there.
#

DUCKDB_VERSION=2.0.1.0

case "$(uname -s)-$(uname -m)" in
	Linux-x86_64)
		PLATFORM=linux_amd64
		SHA256=7204a3b0630214562b099de3a7c1a311f8b6fc790b20e7a8223e164a794c8d7f
		;;
	Linux-aarch64)
		PLATFORM=linux_arm64
		SHA256=f8f0da5962fafd78808bf6cfadabcdebeb27b6472e24207fb39661ee76b1148d
		;;
	Darwin-x86_64)
		PLATFORM=macos_amd64
		SHA256=793195b834714e98a0e68ca486cd17bad4771c18e472b7a0d08bad5d0859bd82
		;;
	Darwin-arm64)
		PLATFORM=macos_arm64
		SHA256=b2fb7a77215facc690a42bc2da27976208216f0da1799561e62c27e201b38e30
		;;
	*)
		echo "No DuckDB driver is known for this platform."
		exit 1
		;;
esac

URL=https://repo1.maven.org/maven2/org/duckdb/duckdb_jdbc/${DUCKDB_VERSION}/duckdb_jdbc-${DUCKDB_VERSION}-${PLATFORM}.jar
FILE=$(cd "$(dirname "$0")/../unittests/drivers" && pwd)/duckdb.jar

check ()
{
	if command -v sha256sum > /dev/null; then
		echo "${SHA256}  $1" | sha256sum -c - > /dev/null 2>&1
	else
		echo "${SHA256}  $1" | shasum -a 256 -c - > /dev/null 2>&1
	fi
}

if [ -f "$FILE" ] && check "$FILE"; then
	exit 0
fi

echo "Downloading DuckDB JDBC driver ${DUCKDB_VERSION}."
rm -f "${FILE}.tmp"
# Some versions of curl return 0 for an error if --retry is used.
if ! curl -fsSL --retry 3 -o "${FILE}.tmp" "$URL" || [ ! -s "${FILE}.tmp" ]; then
	rm -f "${FILE}.tmp"
	echo "Unable to download ${URL}"
	exit 1
fi
if ! check "${FILE}.tmp"; then
	rm -f "${FILE}.tmp"
	echo "The checksum of ${URL} is wrong."
	exit 1
fi
mv "${FILE}.tmp" "$FILE"
