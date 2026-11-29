#!/usr/bin/env bash
# Puts the two fixture days into data/landing so the pipeline can be run by hand (synthetic data only).
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf data lake logs; mkdir -p data/landing
cp src/test/resources/fixtures/*.csv data/landing/
ls data/landing
