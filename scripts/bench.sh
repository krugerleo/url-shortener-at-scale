#!/usr/bin/env bash
# Roda um cenário k6 e salva resultado + metadata em benchmarks/<cenário>/<timestamp>-<commit>/.
# Uso: ./scripts/bench.sh [cenário]   (default: smoke)
set -euo pipefail

SCENARIO="${1:-smoke}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
COMMIT="$(git rev-parse --short HEAD 2>/dev/null || echo unknown)"
BRANCH="$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo unknown)"
OUT_DIR="benchmarks/${SCENARIO}/${STAMP}-${COMMIT}"
BASE_URL="${BASE_URL:-http://localhost:8080}"
K6_IMAGE="${K6_IMAGE:-grafana/k6:0.57.0}"

mkdir -p "$OUT_DIR"

# Git Bash converte argumentos que começam com "/" (ex.: /scripts) em caminhos Windows.
# Desliga a conversão e converte só os caminhos do host, com cygpath.
export MSYS_NO_PATHCONV=1

host_path() {
  if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else printf '%s' "$1"; fi
}

HOST_SCRIPTS="$(host_path "$ROOT/bench/k6")"
HOST_OUT="$(host_path "$ROOT/$OUT_DIR")"

DOCKER_ARGS=()
K6_BASE_URL="$BASE_URL"

# De dentro do container, localhost é o próprio container; use host.docker.internal.
if [[ "$K6_BASE_URL" == *"localhost"* || "$K6_BASE_URL" == *"127.0.0.1"* ]]; then
  DOCKER_ARGS+=(--add-host=host.docker.internal:host-gateway)
  K6_BASE_URL="${K6_BASE_URL/localhost/host.docker.internal}"
  K6_BASE_URL="${K6_BASE_URL/127.0.0.1/host.docker.internal}"
fi

# No Linux, rode como o seu usuário para os arquivos não saírem como root.
if [[ "$(uname -s)" == "Linux" ]]; then
  DOCKER_ARGS+=(--user "$(id -u):$(id -g)")
fi

echo "cenário=$SCENARIO base_url=$K6_BASE_URL saída=$OUT_DIR"

set +e
docker run --rm -i \
  "${DOCKER_ARGS[@]}" \
  -e BASE_URL="$K6_BASE_URL" \
  -e OUT_DIR=/benchmarks \
  -v "$HOST_SCRIPTS:/scripts:ro" \
  -v "$HOST_OUT:/benchmarks" \
  "$K6_IMAGE" run "/scripts/${SCENARIO}.js"
K6_EXIT=$?
set -e

# Ferramentas que podem não estar no PATH do Git Bash: nunca deixe a linha virar
# "command not found", que parece erro do bench em vez de ambiente.
tool_version() {
  local cmd="$1"
  shift
  if command -v "$cmd" >/dev/null 2>&1; then
    "$cmd" "$@" 2>&1 | head -n 1 | tr -d '\r'
  else
    echo unknown
  fi
}

JAVA_CMD=java
if ! command -v "$JAVA_CMD" >/dev/null 2>&1 && [[ -x "${JAVA_HOME:-}/bin/java.exe" ]]; then
  JAVA_CMD="${JAVA_HOME}/bin/java.exe"
fi

{
  echo "scenario: ${SCENARIO}"
  echo "generated_at_utc: ${STAMP}"
  echo "commit: ${COMMIT}"
  echo "branch: ${BRANCH}"
  echo "command: ./scripts/bench.sh ${SCENARIO}"
  echo "base_url: ${BASE_URL}"
  echo "k6_image: ${K6_IMAGE}"
  echo "os: $(uname -srm)"
  echo "cpu_count: $(nproc 2>/dev/null || echo unknown)"
  echo "host_java: $(tool_version "$JAVA_CMD" -version)"
  echo "app_java: $(docker compose exec -T app java -version 2>&1 | head -n 1 | tr -d '\r' || echo unknown)"
  echo "docker: $(tool_version docker version --format '{{.Server.Version}}')"
  echo "postgres: $(docker compose exec -T postgres postgres --version 2>/dev/null | tr -d '\r' || echo unknown)"
} > "$OUT_DIR/metadata.txt"

echo "resultado salvo em $OUT_DIR (summary.json + metadata.txt)"
exit "$K6_EXIT"
