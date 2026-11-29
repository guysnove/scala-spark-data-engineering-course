#!/bin/bash
# Compile, and write the runtime classpath to target/classpath.txt for bin/run-job.sh.
cd "$(dirname "$0")/.." || exit 1
sbt -Dsbt.color=false compile "export Runtime/fullClasspath" </dev/null 2>&1 | tail -n 1 | tr -d '\n' > target/classpath.tmp && mv target/classpath.tmp target/classpath.txt
echo "classpath: $(tr ':' '\n' < target/classpath.txt | wc -l) entries"
