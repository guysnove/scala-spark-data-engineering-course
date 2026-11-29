#!/bin/bash
# The broker's classpath, resolved by sbt once and cached in target/classpath.txt.
cd "$(dirname "$0")/.."
if [ ! -s target/classpath.txt ]; then
  mkdir -p target
  sbt -Dsbt.color=false -error "export Runtime/fullClasspath" </dev/null 2>/dev/null | tail -n 1 > target/classpath.txt
  grep -q '^/' target/classpath.txt || { rm -f target/classpath.txt; echo "could not resolve the broker's classpath (try again)" >&2; exit 1; }
fi
cat target/classpath.txt
