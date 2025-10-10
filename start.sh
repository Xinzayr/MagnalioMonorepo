#!/usr/bin/env bash
# Script Universal de Despliegue - Magnalio Stack
# Compatible con: Linux, Windows (WSL/Git Bash), macOS
# Soporta: Docker, Podman
# Arquitecturas: x86_64, arm64

set -euo pipefail

# === CONFIGURACIÓN ===
SCRIPT_DIR=""
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly SCRIPT_DIR
readonly COMPOSE_FILE="$SCRIPT_DIR/magnalio/docker-compose.yml"

# === COLORES Y UTILIDADES ===
if [[ -t 1 ]]; then
    RED='\033[31m'
    GREEN='\033[32m'
    YELLOW='\033[33m'
    BLUE='\033[34m'
    BOLD='\033[1m'
    RESET='\033[0m'
else
    RED='' GREEN='' YELLOW='' BLUE='' BOLD='' RESET=''
fi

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

# === DETECCIÓN DE SISTEMA ===
detect_os() {
    case "$(uname -s)" in
        Linux*) echo "linux" ;;
        Darwin*) echo "macos" ;;
        CYGWIN*|MINGW*|MSYS*) echo "windows" ;;
        *) echo "unknown" ;;
    esac
}

detect_arch() {
    case "$(uname -m)" in
        x86_64|amd64) echo "amd64" ;;
        aarch64|arm64) echo "arm64" ;;
        armv7l) echo "arm" ;;
        *) echo "unknown" ;;
    esac
}

# === DETECCIÓN DE RUNTIME ===
detect_container_runtime() {
    local runtime=""
    local compose_cmd=""

    # Probar Docker primero
    if command -v docker >/dev/null 2>&1; then
        if docker version >/dev/null 2>&1; then
            runtime="docker"
            if docker compose version >/dev/null 2>&1; then
                compose_cmd="docker compose"
            elif command -v docker-compose >/dev/null 2>&1; then
                compose_cmd="docker-compose"
            fi
        fi
    fi

    # Probar Podman si Docker no funciona
    if [[ -z "$runtime" ]] && command -v podman >/dev/null 2>&1; then
        if podman version >/dev/null 2>&1; then
            # Probar que podman puede ejecutar contenedores
            if podman run --rm alpine:latest echo "test" >/dev/null 2>&1; then
                runtime="podman"
                if podman compose version >/dev/null 2>&1; then
                    compose_cmd="podman compose"
                elif command -v podman-compose >/dev/null 2>&1; then
                    compose_cmd="podman-compose"
                fi
            fi
        fi
    fi

    echo "$runtime|$compose_cmd"
}

# === LIMPIEZA DE ARCHIVOS ===
cleanup_files() {
    log_step "Limpiando archivos innecesarios..."

    local files_to_remove=(
        "start-fallback.sh"
        "start-manual.sh"
        "start-fix.sh"
        "NAMESPACE_FIX.md"
    )

    for file in "${files_to_remove[@]}"; do
        if [[ -f "$SCRIPT_DIR/$file" ]]; then
            rm -f "$SCRIPT_DIR/$file"
            log_info "Eliminado: $file"
        fi
    done

    # Limpiar configuración problemática de podman si existe
    if [[ -f "$HOME/.config/containers/containers.conf" ]]; then
        log_info "Limpiando configuración problemática de containers..."
        rm -f "$HOME/.config/containers/containers.conf"
    fi
}

# === VERIFICACIÓN DE SERVICIOS ===
wait_for_service() {
    local url="$1"
    local name="$2"
    local max_attempts=30

    log_info "Esperando $name en $url..."

    for _ in $(seq 1 $max_attempts); do
        if curl -f -s "$url" >/dev/null 2>&1; then
            log_success "$name está disponible"
            return 0
        fi
        printf "."
        sleep 2
    done

    log_error "Timeout esperando $name"
    return 1
}

# === FUNCIÓN PRINCIPAL ===
main() {
    log_step "Magnalio Stack - Despliegue Universal"
    log_info "OS: $(detect_os) | Arquitectura: $(detect_arch)"

    # Limpiar archivos innecesarios
    cleanup_files

    # Detectar runtime disponible
    log_step "Detectando runtime de contenedores..."
    local runtime_info
    runtime_info=$(detect_container_runtime)
    local runtime="${runtime_info%|*}"
    local compose_cmd="${runtime_info#*|}"

    if [[ -z "$runtime" ]]; then
        log_error "No se encontró Docker ni Podman funcionando"
        log_error ""
        log_error "Instala uno de estos:"
        log_error "• Docker: https://docs.docker.com/get-docker/"
        log_error "• Podman: https://podman.io/getting-started/installation"
        exit 1
    fi

    if [[ -z "$compose_cmd" ]]; then
        log_error "$runtime encontrado pero sin soporte de compose"
        if [[ "$runtime" == "docker" ]]; then
            log_error "Instala: docker compose plugin"
        else
            log_error "Instala: podman-compose"
        fi
        exit 1
    fi

    log_success "Usando: $runtime con $compose_cmd"

    # Verificar que el docker-compose.yml existe
    if [[ ! -f "$COMPOSE_FILE" ]]; then
        log_error "No se encontró $COMPOSE_FILE"
        exit 1
    fi

    # Parar servicios existentes
    log_step "Parando servicios existentes..."
    cd "$SCRIPT_DIR/magnalio"
    $compose_cmd down --remove-orphans 2>/dev/null || true

    # Construir imágenes
    log_step "Construyendo imágenes..."

    # Intentar construcción completa primero
    if ! $compose_cmd build --no-cache; then
        log_warn "Construcción completa falló, intentando construcción por servicios..."

        # Construir servicios individualmente
        log_info "Construyendo Postgres (imagen base)..."
        $compose_cmd pull postgres || true

        log_info "Construyendo Eureka Server..."
        if ! $compose_cmd build eureka; then
            log_warn "Eureka build falló, continuando sin él..."
        fi

        log_info "Construyendo Backend App..."
        if ! $compose_cmd build app; then
            log_error "Backend build falló - esto es crítico"
            exit 1
        fi

        log_info "Construyendo Panel UI..."
        if ! $compose_cmd build panel; then
            log_warn "Panel build falló, el stack funcionará sin UI web"
        fi
    fi

    # Iniciar servicios
    log_step "Iniciando servicios..."
    $compose_cmd up -d

    # Verificar servicios
    log_step "Verificando servicios..."
    sleep 5

    local services_ok=true

    if ! wait_for_service "http://localhost:8080/actuator/health" "Backend API"; then
        services_ok=false
    fi

    if ! wait_for_service "http://localhost:8761" "Eureka Server"; then
        log_warn "Eureka Server no responde (opcional)"
    fi

    if ! wait_for_service "http://localhost:4321" "Panel UI"; then
        log_warn "Panel UI no responde (opcional)"
    fi

    # Mostrar resultados
    echo
    if $services_ok; then
        log_success "=================================="
        log_success "🚀 Stack desplegado exitosamente!"
        log_success "=================================="
        echo
        log_info "📍 Servicios disponibles:"
        log_info "   • Backend API:      http://localhost:8080"
        log_info "   • Swagger UI:       http://localhost:8080/swagger-ui.html"
        log_info "   • Eureka Dashboard: http://localhost:8761"
        log_info "   • Panel UI:         http://localhost:4321"
        log_info "   • PostgreSQL:       localhost:45432 (user: postgres, pass: Unknown201)"
        echo
        log_info "📋 Comandos útiles:"
        log_info "   • Ver logs:    $compose_cmd logs -f [servicio]"
        log_info "   • Parar todo:  $compose_cmd down"
        log_info "   • Reiniciar:   $compose_cmd restart [servicio]"
        echo
        log_success "¡Listo para usar! 🎉"

                # Seguir logs opcionalmente
                if $FOLLOW_LOGS; then
                        log_step "Logs en vivo (Ctrl+C para salir):"
                        if [[ -n "$compose_cmd" ]]; then
                            # Seguir backend y panel en paralelo si existe
                            if $compose_cmd ps panel >/dev/null 2>&1; then
                                exec $compose_cmd logs -f app panel
                            else
                                exec $compose_cmd logs -f app
                            fi
                        fi
                fi
    else
        log_error "Algunos servicios no arrancaron correctamente"
        log_info "Revisa los logs con: $compose_cmd logs"
    fi
}

# === MANEJO DE ERRORES ===
trap 'log_error "Script interrumpido"; exit 1' INT TERM

# === EJECUCIÓN ===
main "$@"
