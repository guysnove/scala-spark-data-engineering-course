#!/usr/bin/env bash
# Runs the exercise solutions against a copy of the chapter's project (the project itself is not changed).
# Usage: code/solutions/run.sh   (from the chapter folder)
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"; W=/tmp/ch29-solutions; rm -rf $W; mkdir -p $W
(cd "$HERE/../claims-platform" && tar --exclude=./target --exclude=./ops/.azure --exclude=./ops/.secrets --exclude=./ops/local.env --exclude=./infra/tofu/.terraform --exclude=./data -cf - .) | (cd $W && tar xf -)
cp -r "$HERE/src" $W/
cd $W && INCIDENT_FILE="$HERE/../claims-platform/data/incident/claims_2026-11-04.csv" sbt -batch -Dsbt.color=false "testOnly solutions.*"
