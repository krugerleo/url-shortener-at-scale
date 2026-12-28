#!/usr/bin/env bash
set -euo pipefail

VARIANT="${1:-}"

if [[ "${POC8_ALLOW_INDEX_SWITCH:-}" != "1" ]]; then
  echo "Confirm the database is isolated by setting POC8_ALLOW_INDEX_SWITCH=1 before switching indexes." >&2
  exit 2
fi

case "$VARIANT" in
  single-column)
    SQL="drop index if exists short_url_owner_created_id_idx;
         create index if not exists short_url_owner_id_idx on short_url (owner_id);
         analyze short_url;"
    ;;
  compound)
    SQL="drop index if exists short_url_owner_id_idx;
         create index if not exists short_url_owner_created_id_idx
             on short_url (owner_id, created_at desc, id desc);
         analyze short_url;"
    ;;
  *)
    echo "Usage: switch-postgres-tuning-index.sh single-column|compound" >&2
    exit 2
    ;;
esac

docker compose exec -T postgres \
  sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "$1"' \
  sh "$SQL"

echo "active index: $VARIANT"
