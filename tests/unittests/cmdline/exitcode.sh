#!/bin/bash
#
# Run each section of the script, and show the exit code.
#

runSection ()
{
	if [ -n "$SECTION" ]; then
		echo "== $SECTION"
		printf '.run ../common/sqlite_setup.sql\n.open sqlite::memory:\n%s' "$SCRIPT" | $JAQY_CMD --norc
		echo "== exit code: $?"
	fi
}

while IFS= read -r line; do
	case "$line" in
		"-- section "*)
			runSection
			SECTION=${line#-- section }
			SCRIPT=
			;;
		*)
			SCRIPT="$SCRIPT$line"$'\n'
			;;
	esac
done < $1 > $2
runSection >> $2
