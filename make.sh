#!/bin/bash

BUILD=$1

if [ -z "$BUILD" ]; then
	BUILD=pkg
fi

#
# test, clitest and coverage need the servers in docker-compose.yml .
# withservers.sh starts them, and stops them after the tests.
#
WITHSERVERS=tests/bin/withservers.sh

case "$BUILD" in
	doc|docs)
		cd docs_src
		# The output is in docs_src/_build/html.  The web site is updated by
		# .github/workflows/docs.yml .
		make clean html
		;;
	pkg)
		mvn clean package -Dmaven.test.skip=true && cp jaqy-avro/target/jaqy-avro*.jar jaqy-s3/target/jaqy-s3*.jar jaqy-azure/target/jaqy-azure*.jar dist
		;;
	test)
		$WITHSERVERS mvn clean package
		;;
	clitest)
		# Jaqy based tests
		#
		# Need to run after ./make.sh pkg build all the jars
		$WITHSERVERS tests/bin/testall.sh
		;;
	coverage)
		$WITHSERVERS bash -c 'mvn clean clover:setup package && tests/bin/testall.sh -c' && mvn clover:aggregate clover:clover && rm -rf coverage && mv target/site/clover coverage
		;;
esac
