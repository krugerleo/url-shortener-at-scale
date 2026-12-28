#!/usr/bin/env bash
set -euo pipefail

VARIANT="${INDEX_VARIANT:-compound}"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT_DIR="benchmarks/postgres-tuning/plans"
OUT_FILE="${OUT_DIR}/${STAMP}-${VARIANT}.txt"

mkdir -p "$OUT_DIR"

docker compose exec -T postgres \
  sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  < scripts/explain-postgres-tuning.sql \
  > "$OUT_FILE"

echo "plans saved to $OUT_FILE"
