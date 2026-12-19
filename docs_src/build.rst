Building Jaqy
=============

Build Requirement
-----------------

* `git <https://git-scm.com/>`__
* `maven <http://maven.apache.org/>`__
* `JDK 8 <http://www.oracle.com/technetwork/java/javase/downloads/jdk8-downloads-2133151.html>`__
  or `OpenJDK 8 <http://openjdk.java.net/install/>`__

On Ubuntu 16.04 LTS, the build environment can be simply setup with the following
command.

.. code-block::	bash

	sudo apt-get install -y git maven openjdk-8-jdk

Making the Build
----------------

.. code-block::	bash

	git clone https://github.com/Teradata/jaqy.git
	cd jaqy
	mvn clean package -Dmaven.test.skip=true

There are severals jars built.

.. list-table::
	:header-rows: 1

	* - Jar Path
	  - Description
	* - dist/jaqy-1.2.0.jar
	  - Main program
	* - jaqy-avro/target/jaqy-avro-1.2.0.jar
	  - Addon to import / export AVRO format.
	* - jaqy-s3/target/jaqy-s3-1.2.0.jar
	  - Addon to access AWS S3
	* - jaqy-azure/target/jaqy-azure-1.2.0.jar
	  - Addon to access Azure

Testing Environment
-------------------

The tests use the servers in docker-compose.yml, which need
`Docker <https://docs.docker.com/get-started/get-docker/>`__ to be running.
The servers are started before the tests, and stopped after them.

.. code-block::	bash

	# run junit tests then build the package
	./make.sh test
	# run standalone CLI tests
	./make.sh clitest

To run any other command with the servers, use tests/bin/withservers.sh.  For
example,

.. code-block::	bash

	tests/bin/withservers.sh mvn clean package

If the servers are already running, they are left running.  To keep them
running between the tests, start them first.

.. code-block::	bash

	docker compose up -d --wait
	# when finished
	docker compose stop

Building the Documentation
--------------------------

The documentation is in docs_src/.  When it is changed in the master branch,
GitHub Actions builds it and updates https://teradata.github.io/jaqy/ .

To see the changes locally, use Python 3.13 or later.

.. code-block::	bash

	pip install -r docs_src/requirements.txt
	./make.sh docs

The result is in docs_src/_build/html/.
