#!/bin/bash
# Run one Spark job class with the project's classpath: what spark-submit does on a cluster.
#   bin/run-job.sh orch.Ingest 2026-11-01
# The classpath is exported once by bin/build.sh. Runs from the project folder (data/, spark-warehouse/).
# The exit code is the job's: 0 = success, anything else = failure. That is all the orchestrator needs.
cd "$(dirname "$0")/.." || exit 1
[ -f target/classpath.txt ] || { echo "run bin/build.sh first" >&2; exit 2; }
OPENS=""; for p in java.lang java.lang.invoke java.lang.reflect java.io java.net java.nio java.util java.util.concurrent java.util.concurrent.atomic sun.nio.ch sun.nio.cs sun.security.action sun.util.calendar; do OPENS="$OPENS --add-opens=java.base/$p=ALL-UNNAMED"; done
# Hive's embedded metastore logs harmless ERROR lines ("database already exists"): filter those, keep everything else
java -Xmx1g -Duser.timezone=UTC $OPENS -cp "target/scala-2.13/classes:$(cat target/classpath.txt)" "$@" 2>&1 \
  | grep --line-buffered -vE 'WARN |ERROR (RetryingHMSHandler|HiveAlterHandler)|^[A-Za-z_]+\)$|^\s+at |^SLF4J|^Picked up|^\s*$'
exit "${PIPESTATUS[0]}"
