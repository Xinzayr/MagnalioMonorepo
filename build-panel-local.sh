#!/usr/bin/env bash
# Build alternativo para el panel cuando Docker tiene problemas de red

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PANEL_DIR="$SCRIPT_DIR/magnalio-panel"

echo "🔧 Construyendo panel localmente para evitar problemas de red..."

cd "$PANEL_DIR"

# Verificar que npm está disponible
if ! command -v npm >/dev/null 2>&1; then
    echo "❌ npm no está disponible. Instala Node.js primero."
    exit 1
fi

# Limpiar node_modules si existe
if [[ -d "node_modules" ]]; then
    echo "🧹 Limpiando node_modules existente..."
    rm -rf node_modules
fi

# Instalar dependencias
echo "📦 Instalando dependencias..."
npm install

# Construir la aplicación
echo "🏗️ Construyendo aplicación..."
npm run build

echo "✅ Panel construido exitosamente en $PANEL_DIR/dist"

# Crear un Dockerfile simple que solo copie el build
cat > Dockerfile.prebuild << 'EOF'
FROM node:20-alpine
WORKDIR /app

ENV NODE_ENV=production \
    PORT=4321 \
    PUBLIC_API_BASE_URL=http://localhost:8080 \
    HOST=0.0.0.0

# Instalar wget para healthcheck
RUN apk add --no-cache wget

# Instalar dependencias mínimas para ejecutar Astro
RUN npm install --global astro

# Copiar la aplicación ya construida
COPY dist ./dist

EXPOSE 4321

HEALTHCHECK --interval=30s --timeout=10s --retries=3 --start-period=40s \
    CMD wget --quiet --tries=1 --spider http://localhost:4321/ || exit 1

CMD ["node", "./dist/server/entry.mjs"]
EOF

echo "📄 Dockerfile.prebuild creado para usar el build local"
echo ""
echo "Para usar este build:"
echo "1. docker build -f Dockerfile.prebuild -t magnalio-panel:latest ."
echo "2. O ejecuta ./start.sh que lo detectará automáticamente"
