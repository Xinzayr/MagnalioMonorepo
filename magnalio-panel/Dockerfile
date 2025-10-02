# Etapa build
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json pnpm-lock.yaml* ./
RUN corepack enable && pnpm install --no-frozen-lockfile
COPY . .
RUN pnpm build

FROM node:20-alpine
WORKDIR /app
ENV NODE_ENV=production \
	PORT=4321 \
	PUBLIC_API_BASE_URL=http://localhost:8080
COPY package.json pnpm-lock.yaml* ./
RUN corepack enable && pnpm install --prod --no-frozen-lockfile
# El adapter Node genera salida en dist/server/ (entry.mjs dentro)
COPY --from=build /app/dist /app/dist
EXPOSE 4321
WORKDIR /app/dist
HEALTHCHECK --interval=30s --timeout=5s --retries=3 CMD wget -qO- http://localhost:4321/ > /dev/null 2>&1 || exit 1
CMD ["node", "./server/entry.mjs"]
