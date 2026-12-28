#!/usr/bin/env bash
set -euo pipefail

URL_COUNT="${URL_COUNT:-1000000}"

if ! [[ "$URL_COUNT" =~ ^[1-9][0-9]{0,7}$ ]] || (( URL_COUNT > 10000000 )); then
  echo "URL_COUNT must be an integer between 1 and 10000000." >&2
  exit 2
fi

docker compose exec -T -e URL_COUNT="$URL_COUNT" postgres \
  sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v url_count="$URL_COUNT"' \
  < scripts/seed-postgres-tuning.sql
