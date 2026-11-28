#!/bin/bash
# Starts a small Spark standalone cluster on this machine:
# 1 master, 2 workers (1 core and 1.2 GB each), and the History Server.
# Linux/macOS. SPARK_HOME = the folder where you unpacked spark-4.2.1-bin-hadoop3.
set -e
: "${SPARK_HOME:?set SPARK_HOME first}"
mkdir -p /tmp/spark-events
export SPARK_LOCAL_IP=127.0.0.1
"$SPARK_HOME/sbin/start-master.sh" --host localhost
SPARK_WORKER_INSTANCES=2 SPARK_WORKER_CORES=1 SPARK_WORKER_MEMORY=1200m \
  "$SPARK_HOME/sbin/start-worker.sh" spark://localhost:7077
SPARK_HISTORY_OPTS="-Dspark.history.fs.logDirectory=file:///tmp/spark-events" \
  "$SPARK_HOME/sbin/start-history-server.sh"
echo "master UI: http://localhost:8080   History Server: http://localhost:18080"
