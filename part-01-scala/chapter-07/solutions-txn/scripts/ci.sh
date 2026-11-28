#!/usr/bin/env bash
# The same checks the CI server runs, on your own machine. Stops at the first failure (set -e).
set -euo pipefail
export CI=true                         # build.sbt turns warnings into errors when CI is set
sbt -Dsbt.color=false \
  scalafmtCheckAll \
  "scalafixAll --check" \
  test \
  app/assembly
echo "CI checks passed: formatted, lint-clean, tested, packaged."
