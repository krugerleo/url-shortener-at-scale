#!/usr/bin/env bash
# Wait for a URL to return 2xx for up to N seconds. Usage: wait-for.sh <url> [timeout]
set -euo pipefail

url="${1:?usage: wait-for.sh <url> [timeout_seconds]}"
timeout="${2:-60}"
start="$(date +%s)"

until curl -fsS "$url" >/dev/null 2>&1; do
  now="$(date +%s)"
  if (( now - start >= timeout )); then
    echo "timed out waiting for $url after ${timeout}s" >&2
    exit 1
  fi
  sleep 2
done

echo "ok: $url responded in $(( $(date +%s) - start ))s"
