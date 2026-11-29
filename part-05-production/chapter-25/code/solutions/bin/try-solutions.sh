#!/usr/bin/env bash
# Copies the pipeline to a temporary folder, drops in the solution files, and runs their tests plus the existing ones they touch.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"; tmp="$(mktemp -d)/claims-pipeline-solved"
cp -r "$here/../claims-pipeline" "$tmp"; rm -rf "$tmp/target" "$tmp/project/target"
cp "$here/Transform.scala" "$tmp/src/main/scala/pipe/"; cp "$here/SolutionSpec.scala" "$tmp/src/test/scala/pipe/"
cd "$tmp" && sbt -Dsbt.color=false "testOnly pipe.AmountLimitSpec pipe.GoldPropertySpec pipe.ValidateSpec"
