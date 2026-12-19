#!/bin/bash
#
# Run a command with the test servers in docker-compose.yml.
#
# The servers are started before the command, and stopped after it, even if
# it fails or is interrupted.  If they are all running already, they are left
# running.
#

if [ $# -eq 0 ]; then
	echo "usage: $0 command [arguments]"
	exit 1
fi

JAQY_DIR=$(cd "$(dirname "$0")/../.." && pwd)

compose ()
{
	docker compose -f "${JAQY_DIR}/docker-compose.yml" "$@"
}

if ! docker info > /dev/null 2>&1; then
	echo "Docker is not running."
	exit 1
fi

ALL=$(compose config --services | sort)
RUNNING=$(compose ps --services --status running | sort)

if [ "$ALL" != "$RUNNING" ]; then
	trap 'echo "Stopping the test servers."; compose --progress quiet stop' EXIT
	echo "Starting the test servers."
fi

if ! compose --progress quiet up -d --wait --wait-timeout 180; then
	compose ps -a
	compose logs --tail 50
	exit 1
fi

"$@"
