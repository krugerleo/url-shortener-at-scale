#!/usr/bin/env bash
# Espera uma URL responder 2xx por até N segundos. Uso: wait-for.sh <url> [timeout]
set -euo pipefail

url="${1:?uso: wait-for.sh <url> [timeout_segundos]}"
timeout="${2:-60}"
start="$(date +%s)"

until curl -fsS "$url" >/dev/null 2>&1; do
  now="$(date +%s)"
  if (( now - start >= timeout )); then
    echo "timeout esperando $url após ${timeout}s" >&2
    exit 1
  fi
  sleep 2
done

echo "ok: $url respondeu em $(( $(date +%s) - start ))s"
