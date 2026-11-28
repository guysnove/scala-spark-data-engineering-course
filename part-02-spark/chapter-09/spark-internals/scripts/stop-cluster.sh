#!/bin/bash
: "${SPARK_HOME:?set SPARK_HOME first}"
"$SPARK_HOME/sbin/stop-history-server.sh"
SPARK_WORKER_INSTANCES=2 "$SPARK_HOME/sbin/stop-worker.sh"
"$SPARK_HOME/sbin/stop-master.sh"
