#!/usr/bin/env bash
# What a CI server runs on every pull request (Chapter 28 wires this into a real CI service).
# Fast tests first, so a broken rule is reported in seconds; then the slow ones; then a package.
set -euo pipefail
cd "$(dirname "$0")/.."
echo "== 1/3 fast tests (unit, contract, property, streaming) =="
rm -rf target/test-reports target/reports
sbt -Dsbt.color=false "testOnly * -- -l pipe.Slow"
mkdir -p target/reports && mv target/test-reports target/reports/fast   # each run rewrites every suite's report: keep this one
echo "== 2/3 slow tests (integration, incremental, regression, quality) =="
sbt -Dsbt.color=false "testOnly * -- -n pipe.Slow"
mv target/test-reports target/reports/slow
echo "== 3/3 package =="
sbt -Dsbt.color=false package
echo "CI passed: reports in target/reports/{fast,slow}/, jar in target/scala-2.13/"
