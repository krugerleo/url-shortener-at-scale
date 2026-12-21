#!/usr/bin/env bash
# Compila as classes de teste e roda o EvalRunner no profile eval.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

mkdir -p eval/results
exec ./mvnw -q -Peval test-compile exec:java
