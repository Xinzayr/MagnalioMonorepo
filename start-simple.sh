#!/usr/bin/env bash
# Script de Inicio Simple - Solo Backend Esencial

set -euo pipefail

# Resolver ruta del script evitando lint: declarar y luego asignar
SCRIPT_DIR=""
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly SCRIPT_DIR

# Colores
GREEN='\033[32m'
YELLOW='\033[33m'
BLUE='\033[34m'
RED='\033[31m'
BOLD='\033[1m'
RESET='\033[0m'

log_info() { printf "${BLUE}[INFO]${RESET} %s\n" "$*"; }
log_success() { printf "${GREEN}[SUCCESS]${RESET} %s\n" "$*"; }
log_warn() { printf "${YELLOW}[WARN]${RESET} %s\n" "$*"; }
log_error() { printf "${RED}[ERROR]${RESET} %s\n" "$*"; }
log_step() { printf "\n${BOLD}${BLUE}[STEP]${RESET} %s\n" "$*"; }

# Flags
FOLLOW_LOGS=false
for arg in "$@"; do
  case "$arg" in
    -f|--follow)
      FOLLOW_LOGS=true
      shift || true
      ;;
  esac
done

# Detectar Docker
if ! command -v docker >/dev/null 2>&1; then
    log_error "Docker no está instalado"
    exit 1
fi

if ! docker ps >/dev/null 2>&1; then
    log_error "Docker no está ejecutándose o no tienes permisos"
    exit 1
fi

COMPOSE_CMD="docker compose"
if ! docker compose version >/dev/null 2>&1; then
    if command -v docker-compose >/dev/null 2>&1; then
        COMPOSE_CMD="docker-compose"
    else
        log_error "docker compose no está disponible"
        exit 1
    fi
fi

log_step "Magnalio Backend - Inicio Rápido"
log_info "Desplegando solo servicios esenciales (Database + Backend + Eureka)"

cd "$SCRIPT_DIR/magnalio"

# Parar servicios existentes
log_step "Limpiando servicios existentes..."
$COMPOSE_CMD down --remove-orphans 2>/dev/null || true

# Crear compose temporal solo con servicios esenciales
log_step "Creando configuración simplificada..."
cat > docker-compose.simple.yml << 'EOF'
services:
  postgres:
    image: postgres:16
    container_name: magnalio-postgres
    restart: unless-stopped
    ports:
      - "45432:5432"
    environment:
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: Unknown201
      POSTGRES_DB: maglinum
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 10s
      timeout: 5s
      retries: 5

  eureka:
    build:
      context: ./eureka-server
      network: host
    image: magnalio-eureka:latest
    container_name: magnalio-eureka
    restart: unless-stopped
    depends_on:
      - postgres
    ports:
      - "8761:8761"
    healthcheck:
      test: ["CMD-SHELL", "curl -f http://localhost:8761/actuator/health || exit 1"]
      interval: 30s
      timeout: 10s
      retries: 5
      start_period: 60s

  app:
    build:
      context: .
      network: host
    image: magnalio-app:latest
    container_name: magnalio-app
    restart: unless-stopped
    depends_on:
      postgres:
        condition: service_healthy
      eureka:
        condition: service_started
    environment:
      SPRING_PROFILES_ACTIVE: local-pg
      EUREKA_SERVER_URL: http://eureka:8761/eureka
      APPROVALS_BASE_URL: http://localhost:8080
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/maglinum
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: Unknown201
    ports:
      - "8080:8080"
    healthcheck:
      test: ["CMD-SHELL", "curl -f http://localhost:8080/actuator/health || exit 1"]
      interval: 30s
      timeout: 10s
      retries: 5
      start_period: 60s

volumes:
  pgdata:
EOF

# Iniciar servicios
log_step "Iniciando servicios esenciales..."
$COMPOSE_CMD -f docker-compose.simple.yml up -d --build

# Esperar a que los servicios estén listos
log_step "Esperando servicios..."
sleep 15

# Verificar servicios
log_step "Verificando servicios..."

# Verificar backend
if curl -f -s http://localhost:8080/actuator/health >/dev/null 2>&1; then
    log_success "✅ Backend API está funcionando"
else
    log_warn "⚠️ Backend API no responde aún (puede tardar más)"
fi

# Verificar Eureka
if curl -f -s http://localhost:8761 >/dev/null 2>&1; then
    log_success "✅ Eureka Dashboard está funcionando"
else
    log_warn "⚠️ Eureka Dashboard no responde aún"
fi

# Mostrar resultados
echo
log_success "🚀 Stack Backend Desplegado!"
log_success "=================================="
echo
log_info "📍 Servicios disponibles:"
log_info "   • Backend API:      http://localhost:8080"
log_info "   • Swagger UI:       http://localhost:8080/swagger-ui.html"
log_info "   • Eureka Dashboard: http://localhost:8761"
log_info "   • PostgreSQL:       localhost:45432 (user: postgres, pass: Unknown201)"
echo
log_info "📋 Comandos útiles:"
log_info "   • Ver logs backend: $COMPOSE_CMD -f docker-compose.simple.yml logs -f app"
log_info "   • Ver todos logs:   $COMPOSE_CMD -f docker-compose.simple.yml logs -f"
log_info "   • Parar todo:       $COMPOSE_CMD -f docker-compose.simple.yml down"
echo

# Seguir logs opcionalmente
if $FOLLOW_LOGS; then
  log_step "Logs del backend (Ctrl+C para salir):"
  exec $COMPOSE_CMD -f docker-compose.simple.yml logs -f app
else
  log_success "Inicio completado. Ejecuta con -f para seguir logs."
fi
