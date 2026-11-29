#!/bin/bash
# Run a program in a JVM with a chosen heap, to reproduce memory problems: bin/run-with-heap.sh 512m opt.Oom collect
# The classpath comes from sbt; the JDK options are the same list as build.sbt, except the heap.
set -e
heap=$1; shift
cp=$(sbt -Dsbt.color=false -error "export Runtime/fullClasspath" </dev/null 2>/dev/null | tail -n 1)
opens=""
for p in java.lang java.lang.invoke java.lang.reflect java.io java.net java.nio java.util java.util.concurrent \
         java.util.concurrent.atomic sun.nio.ch sun.nio.cs sun.security.action sun.util.calendar; do
  opens="$opens --add-opens=java.base/$p=ALL-UNNAMED"
done
exec java -Xmx$heap -Duser.timezone=UTC $opens -cp "$cp" "$@"
