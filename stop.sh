#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

yellow() { printf "\033[33m%s\033[0m\n" "$*"; }
green() { printf "\033[32m%s\033[0m\n" "$*"; }

MODE=${1:-keep}
# MODE=clean => derriba y borra volumen

if ! command -v podman >/dev/null 2>&1; then echo "Podman no instalado"; exit 1; fi

( cd "$ROOT_DIR/magnalio" && podman compose down ${MODE:+} ) || true

if [[ "$MODE" == "clean" ]]; then
  yellow "Eliminando volumen de datos (pgdata)..."
  podman volume rm magnalio_pgdata || true
fi

green "Stack detenido. Modo: $MODE"
