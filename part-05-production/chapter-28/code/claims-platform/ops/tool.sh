#!/usr/bin/env bash
# tool.sh <Name> [args] : runs one of the Scala operations tools (src/main/scala/tools): Lineage, Audit, RecordRun.
# The first run asks sbt for the classpath and compiles; later runs start the JVM directly (about a second).
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"; . "$HERE/ops/env.sh"; CP="$HERE/target/tools.classpath"
if [ ! -f "$CP" ] || [ -n "$(find "$HERE/src/main/scala" "$HERE/build.sbt" -newer "$CP" -print -quit)" ]; then
  (cd "$HERE" && sbt -batch -error -Dsbt.color=false compile "export Runtime/fullClasspath" </dev/null 2>/dev/null | tail -n 1) > "$CP"
fi
cd "$HERE" && exec java -cp "$(cat "$CP")" "tools.$1" "${@:2}"
