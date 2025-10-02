#!/usr/bin/env bash
set -euo pipefail

# Colores simples
green() { printf "\033[32m%s\033[0m\n" "$*"; }
yellow() { printf "\033[33m%s\033[0m\n" "$*"; }
red() { printf "\033[31m%s\033[0m\n" "$*"; }

# Directorios
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
COMPOSE_FILE="$ROOT_DIR/magnalio/docker-compose.yml"

if ! command -v podman >/dev/null 2>&1; then
  red "Podman no está instalado en PATH"; exit 1; fi

if ! (podman compose version >/dev/null 2>&1 || command -v podman-compose >/dev/null 2>&1); then
  red "No se encontró soporte compose (instala podman-compose)"; exit 1; fi

yellow "[1/5] Construyendo imágenes (puede tardar la primera vez)..."
( cd "$ROOT_DIR/magnalio" && podman compose build )

yellow "[2/5] Iniciando stack en segundo plano..."
( cd "$ROOT_DIR/magnalio" && podman compose up -d postgres )

yellow "Esperando a Postgres saludable..."
for i in {1..20}; do
  status=$(podman inspect -f '{{ .State.Health.Status }}' magnalio-postgres 2>/dev/null || echo starting)
  if [[ "$status" == "healthy" ]]; then green "Postgres OK"; break; fi
  sleep 2
  if [[ $i -eq 20 ]]; then red "Timeout esperando Postgres"; exit 1; fi
done

# Levantar resto
( cd "$ROOT_DIR/magnalio" && podman compose up -d eureka app panel || true )

yellow "Esperando a backend saludable..."
for i in {1..30}; do
  st=$(podman inspect -f '{{ .State.Health.Status }}' magnalio-app 2>/dev/null || echo starting)
  if [[ "$st" == "healthy" ]]; then green "Backend OK"; break; fi
  sleep 2
  if [[ $i -eq 30 ]]; then red "Timeout backend"; exit 1; fi
done

yellow "Verificando endpoints básicos..."
set +e
curl -fsS http://localhost:8080/actuator/health >/dev/null && green "Health backend OK" || red "Fallo health backend"
curl -fsS http://localhost:8761/ >/dev/null && green "Eureka UI OK" || yellow "Eureka UI no verificada"
curl -fsS http://localhost:4321/ >/dev/null && green "Panel OK" || yellow "Panel no responde (revisa logs)"
set -e

green "========================================"
green "Stack levantado para demostración"
yellow "Backend:    http://localhost:8080 (Swagger en /swagger-ui.html)"
yellow "Eureka:     http://localhost:8761"
yellow "Panel UI:   http://localhost:4321"
green "========================================"

yellow "Logs en vivo (CTRL+C para salir)"
podman logs -f magnalio-app
