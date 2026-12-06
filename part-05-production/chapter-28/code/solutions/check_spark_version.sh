#!/usr/bin/env bash
# Exercise A (solution): one more deployment check: the run used the Spark version we compile against (build.sbt).
# Usage: solutions/check_spark_version.sh <dev|qa|prod> <run_id>   (from claims-platform/, after ops/env.sh)
set -uo pipefail
ENV=$1; RUN=$2; HERE="$(cd "$(dirname "$0")/../claims-platform" && pwd)"
WANT=$(grep -oE 'sparkVersion *= *"[0-9.]+"' "$HERE/build.sbt" | grep -oE '[0-9.]+')
GOT=$(bash "$HERE/ops/sql.sh" "SELECT DISTINCT spark_version FROM claims_$ENV.ops.run_log WHERE run_id LIKE '$RUN-%'" | sed -n 3p | sed 's/ *$//')
if [ "$GOT" = "$WANT" ]; then echo "  ok    Spark version used by run $RUN: $GOT (build.sbt: $WANT)"; else echo "  FAIL  Spark version used by run $RUN: $GOT, build.sbt compiles against $WANT"; exit 1; fi
