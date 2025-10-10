# Multi-stage build para Astro Panel
FROM node:20-alpine AS build
WORKDIR /app

# Configurar npm para ser más robusto ante problemas de red
RUN npm config set fetch-timeout 120000 && \
	npm config set fetch-retry-mintimeout 20000 && \
	npm config set fetch-retry-maxtimeout 120000 && \
	npm config set fetch-retries 5 && \
	npm config set registry https://registry.npmjs.org/

# Copiar package.json
COPY package.json ./

# Instalar dependencias usando npm (más confiable que pnpm en contenedores)
RUN npm install

# Copiar código fuente
COPY . .

# Construir la aplicación
RUN npm run build

# === Etapa de producción ===
FROM node:20-alpine AS production
WORKDIR /app

# Configurar variables de entorno
ENV NODE_ENV=production \
	PORT=4321 \
	PUBLIC_API_BASE_URL=http://localhost:8080 \
	HOST=0.0.0.0

# Instalar wget para healthcheck
RUN apk add --no-cache wget

# Configurar npm
RUN npm config set fetch-timeout 120000 && \
	npm config set fetch-retry-mintimeout 20000 && \
	npm config set fetch-retry-maxtimeout 120000 && \
	npm config set fetch-retries 5

# Copiar package.json e instalar dependencias de producción
COPY package.json ./
RUN npm install --only=production

# Copiar la aplicación construida
COPY --from=build /app/dist ./dist

# Exponer puerto
EXPOSE 4321

# Healthcheck mejorado
HEALTHCHECK --interval=30s --timeout=10s --retries=3 --start-period=40s \
	CMD wget --quiet --tries=1 --spider http://localhost:4321/ || exit 1

# Comando de inicio
CMD ["node", "./dist/server/entry.mjs"]
