# Magnalio — Backend de Pagos a Proveedores

Este backend Spring Boot expone una API para gestionar proveedores y pagos, con perfiles para H2 (dev) y PostgreSQL local, migraciones con Flyway, documentación Swagger y registro en Eureka. Incluye tareas de VS Code para ejecutar Eureka y el backend sin Docker.

## Requisitos
- Java 21
- Maven Wrapper (incluido: `mvnw.cmd`/`mvnw`)
- Opcional (para Postgres local): Docker Desktop

## Perfiles y configuración
- `dev` (rápido): H2 en memoria, Hibernate `ddl-auto=update`, Flyway desactivado.
- `local-pg`: Postgres en `localhost:45432`, Hibernate `ddl-auto=validate`, Flyway activado.
- CORS: `http://localhost:4321` permitido (ideal para una UI en Astro).
- Swagger: `/swagger-ui.html` y `/v3/api-docs`.

Archivos clave:
- `src/main/resources/application.yml` (base, Swagger, Actuator, CORS, Eureka)
- `src/main/resources/application-dev.yml` (H2)
- `src/main/resources/application-local-pg.yml` (Postgres)
- Migraciones: `src/main/resources/db/migration/V1__init.sql`

## Base de datos (opcional, con Docker)
`docker-compose.yml` expone Postgres 16 en `45432` con:
- Usuario: `postgres`
- Password: `Unknown201`
- DB: `maglinum`

Comandos:
```powershell
# limpiar y levantar
docker compose down -v
docker compose up -d
# comprobar DB
docker exec -i magnalio-postgres psql -U postgres -lqt | findstr maglinum
```

## Tareas VS Code
Se agregaron tareas en `.vscode/tasks.json`.
- `Run: Eureka Server`: ejecuta el servidor Eureka en `http://localhost:8761`.
- `Run: Backend (dev)`: backend con H2.
- `Run: Backend (local-pg)`: backend con Postgres local.
- `Run: Backend + Eureka (local-pg)`: levanta ambos en paralelo.

Cómo usarlas:
- Abre la paleta de comandos (Ctrl+Shift+P) → “Run Task” → elige la tarea.

## Arranque por consola (alternativa)
- Perfil H2 (rápido):
```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```
- Perfil Postgres + Eureka:
```powershell
# 1) eureka-server
Push-Location .\eureka-server
..\mvnw.cmd spring-boot:run
Pop-Location

# 2) backend
$env:SPRING_PROFILES_ACTIVE='local-pg'; .\mvnw.cmd spring-boot:run
```

## Endpoints principales
- Providers
  - `GET /api/providers`
  - `POST /api/providers` body:
    ```json
    { "companyName": "Acme", "contactName": "Ana", "email": "ana@acme.com", "phone": "555-123" }
    ```
  - `PUT /api/providers/{id}/status?active=true|false`
- Payments
  - `GET /api/payments`
  - `POST /api/payments` body:
    ```json
    { "providerId": "UUID_DEL_PROVIDER", "amount": 120.50, "description": "Factura 123" }
    ```
  - `POST /api/payments/{id}/pay`
  - `POST /api/payments/{id}/cancel`

## Eureka Server (incluido en el repo)
- Proyecto: `eureka-server/`
- Run (VS Code task): `Run: Eureka Server`
- Config: `src/main/resources/application.yml` (puerto 8761)
- Dashboard: `http://localhost:8761`

## Integración con una UI (ej. Astro)
- Origen permitido por CORS: `http://localhost:4321`.
- Consumo típico desde Astro (fetch):
```ts
const res = await fetch('http://localhost:8080/api/providers', {
  method: 'GET',
  headers: { 'Accept': 'application/json' }
});
const providers = await res.json();
```
- Para crear pagos:
```ts
await fetch('http://localhost:8080/api/payments', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ providerId, amount: 120.5, description: 'Factura 123' })
});
```

## Notas
- Compatibilidad Spring Cloud/Boot: Boot 3.5.x requiere Spring Cloud 2025.0.x.
- En `local-pg`, Flyway gestiona el esquema; Hibernate valida (`ddl-auto=validate`).
- Si cambias credenciales/puerto/DB, edita `application-local-pg.yml` y (si usas Docker) `docker-compose.yml`.

## Checklist de verificación
- [ ] Postgres UP en 45432 (opcional) y DB `maglinum` creada.
- [ ] Eureka UP en `http://localhost:8761`.
- [ ] Backend UP con `local-pg` y Flyway ok.
- [ ] Servicio `magnalio` aparece en Eureka.
- [ ] Swagger en `http://localhost:8080/swagger-ui.html`.
- [ ] CORS permite `http://localhost:4321`.

---
¿Quieres que agregue ejemplos de tests para los controladores o un script de seed (datos iniciales) para acelerar las pruebas manuales? Puedo sumarlos rápido.
