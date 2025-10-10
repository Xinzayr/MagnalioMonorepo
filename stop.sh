#!/usr/bin/env bash
# Script Universal para Parar Magnalio Stack
# Compatible con Docker y Podman

set -euo pipefail

SCRIPT_DIR=""
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly SCRIPT_DIR
readonly MODE="${1:-keep}"

# Colores
GREEN='\033[32m'
YELLOW='\033[33m'
RED='\033[31m'
RESET='\033[0m'

log_info() { printf "${YELLOW}[INFO]${RESET} %s\n" "$*"; }
log_success() { printf "${GREEN}[SUCCESS]${RESET} %s\n" "$*"; }
log_error() { printf "${RED}[ERROR]${RESET} %s\n" "$*"; }

# Detectar runtime disponible
detect_runtime() {
    if command -v docker >/dev/null 2>&1 && docker version >/dev/null 2>&1; then
        if docker compose version >/dev/null 2>&1; then
            echo "docker compose"
        elif command -v docker-compose >/dev/null 2>&1; then
            echo "docker-compose"
        fi
    elif command -v podman >/dev/null 2>&1 && podman version >/dev/null 2>&1; then
        if podman compose version >/dev/null 2>&1; then
            echo "podman compose"
        elif command -v podman-compose >/dev/null 2>&1; then
            echo "podman-compose"
        fi
    fi
}

main() {
    log_info "Parando Magnalio Stack..."

    local compose_cmd
    compose_cmd=$(detect_runtime)

    if [[ -z "$compose_cmd" ]]; then
        log_error "No se encontró Docker ni Podman con soporte compose"
        exit 1
    fi

    log_info "Usando: $compose_cmd"

    cd "$SCRIPT_DIR/magnalio"

    if [[ "$MODE" == "clean" ]]; then
        log_info "Parando servicios y eliminando volúmenes..."
        $compose_cmd down --volumes --remove-orphans
        log_success "Stack detenido y volúmenes eliminados"
    else
        log_info "Parando servicios (manteniendo datos)..."
        $compose_cmd down --remove-orphans
        log_success "Stack detenido (datos preservados)"
    fi

    log_info ""
    log_info "Para arrancar de nuevo: ./start.sh"
    if [[ "$MODE" != "clean" ]]; then
        log_info "Para limpiar completamente: ./stop.sh clean"
    fi
}

main "$@"
