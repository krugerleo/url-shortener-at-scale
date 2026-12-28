#!/usr/bin/env bash
# Compiles the test classes and runs EvalRunner in the eval profile.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

mkdir -p eval/results
exec ./mvnw -q -Peval test-compile exec:java
