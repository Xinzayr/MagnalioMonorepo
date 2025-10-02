# Despliegue con Podman (Fedora 43 Workspace)

Este documento describe cómo construir y ejecutar el stack (PostgreSQL, Eureka Server y servicio `magnalio`) usando Podman y Podman Compose (compatible con docker-compose). No se usa Docker.

## 1. Requisitos

- Fedora (Workstation / Silverblue / Kinoite) 43+ (pre-release aceptado)
- Podman >= 4.x (`podman --version`)
- Extensión compose (`podman compose version`) – si no, instalar paquete `podman-compose` o usar `podman compose` nativo.
- Java 21 (solo si deseas compilar localmente en lugar de vía build container): `java -version`
- Maven (opcional local) `mvn -version`

## 2. Estructura relevante
```
magnalio/
  Dockerfile                # Servicio principal
  eureka-server/
    Dockerfile              # Eureka Server
  docker-compose.yml        # Orquestación
```

## 3. Variables y perfiles
El servicio `magnalio` usa perfil `local-pg` por defecto (ver `Dockerfile`). Si quieres cambiarlo:
```
SPRING_PROFILES_ACTIVE=dev   # Usará H2 en memoria
```
Puedes exportar variables en un archivo `.env` (Podman Compose las lee igual que Docker Compose):
```
EUREKA_SERVER_URL=http://eureka:8761/eureka
APPROVALS_BASE_URL=http://app:8080
POSTGRES_PASSWORD=Unknown201
```
(Ya están provistas por defecto en `docker-compose.yml` excepto la password que también está.)

## 4. Construir imágenes
Desde la raíz del monorepo:
```bash
podman compose -f magnalio/docker-compose.yml build
```
Esto compilará los JAR dentro de contenedores (multi-stage). No necesitas Maven local.

### 4.1 Build incremental más rápido
Si cambias mucho el código, puedes montar el repo y hacer un build local Maven para acelerar:
```bash
(cd magnalio && mvn -q -DskipTests package)
# Luego reconstruir solo la etapa runtime reutilizando jar (ajustar Dockerfile si quieres COPY directa)
```
Actualmente el Dockerfile construye siempre; para optimización avanzada se podría separar `COPY pom.xml` vs `COPY src` (ya hecho) y usar caché de dependencias.

## 5. Levantar servicios
```bash
podman compose -f magnalio/docker-compose.yml up -d
```
Ver estado:
```bash
podman ps
podman logs -f magnalio-app
```

## 6. Endpoints y puertos
- PostgreSQL: localhost:45432
- Eureka Dashboard: http://localhost:8761
- API magnalio: http://localhost:8080
- Actuator health: http://localhost:8080/actuator/health
- OpenAPI/Swagger UI: http://localhost:8080/swagger-ui.html

## 7. Healthchecks y dependencias
El `docker-compose.yml` (usado por Podman) incluye healthchecks en Postgres y la app. La app espera a Postgres (condición healthy) y a Eureka (start). Si quieres que espere salud de Eureka también reemplaza `service_started` por `service_healthy` y añade healthcheck en eureka (ya existe) — Podman Compose 4.x soporta esto.

## 8. Persistencia
El volumen `pgdata` se crea automáticamente. En Fedora con SELinux se añadió sufijo `:Z` para etiquetado correcto. Si cambias la ruta host manual, asegúrate de aplicar `:Z`.

Para inspeccionar volumen:
```bash
podman volume inspect magnalio_pgdata
```

## 9. Actualizar código y redeploy
```bash
# Cambias código Java
podman compose -f magnalio/docker-compose.yml build app
podman compose -f magnalio/docker-compose.yml up -d app
```
Esto reconstruye solo la imagen del servicio principal.

## 10. Logs
```bash
podman logs -f magnalio-app
podman logs -f magnalio-eureka
podman logs -f magnalio-postgres
```

## 11. Exec dentro de contenedores
```bash
podman exec -it magnalio-app sh
podman exec -it magnalio-postgres psql -U postgres -d maglinum
```

## 12. Parar y limpiar
```bash
podman compose -f magnalio/docker-compose.yml down
# Para remover volumen (¡destruye datos!)
podman compose -f magnalio/docker-compose.yml down -v
```

## 13. Uso con systemd (opcional producción/dev persistente)
Generar unidades:
```bash
cd magnalio
podman compose generate systemd --name magnalio-stack --files
```
Instalar unidades de usuario:
```bash
mkdir -p ~/.config/systemd/user
mv *.service ~/.config/systemd/user/
systemctl --user daemon-reload
systemctl --user enable --now magnalio-stack.target
```
Ver estado:
```bash
systemctl --user status magnalio-stack.target
journalctl --user -u magnalio-app.service -f
```
Deshabilitar:
```bash
systemctl --user disable --now magnalio-stack.target
```

## 14. Ajustes de rendimiento JVM
Puedes añadir en `.env` o compose:
```
JAVA_OPTS=-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp
```
Para ver memoria asignada:
```bash
podman exec -it magnalio-app jcmd 1 VM.flags
```

## 15. Migraciones Flyway
- En perfil `local-pg` Flyway está habilitado y ejecutará scripts en `classpath:db/migration` (V1__, V2__).
- Para nuevos scripts: crear `V<N>__descripcion.sql` y rebuild.

## 16. Seguridad y próximos pasos sugeridos
- Mover credenciales a variables de entorno/archivo `.env` y NO versionarlas.
- Configurar TLS inverso con Traefik / Nginx (fuera de este compose) o añadir un servicio proxy.
- Añadir Prometheus + Grafana para métricas `/actuator/prometheus`.
- Añadir tests de integración para garantizar migraciones correctas.

## 17. Troubleshooting rápido
| Problema | Diagnóstico | Solución |
|----------|-------------|----------|
| App no arranca | `podman logs magnalio-app` muestra error DB | Verifica Postgres healthy y credenciales |
| Eureka sin servicios | Revisar `EUREKA_SERVER_URL` en variables | Asegurar que app puede resolver host `eureka` |
| Flyway error checksum | Cambiaste script ya aplicado | Crear nueva migración incremental |
| Permisos volumen Postgres | SELinux denial en logs | Confirmar sufijo `:Z` en volumen |

## 18. Limpieza de imágenes huérfanas
```bash
podman image prune -f
```

---
Listo. Para cualquier ajuste adicional (TLS, multi-stage optimizaciones, rootless tweaks) indícalo y lo añadimos.

## Quick Start (Presentación / Tesis)

Si solo necesitas levantar todo rápido para la demo:

```bash
./start.sh
```

Esto construye imágenes, espera a que Postgres y el backend estén saludables y muestra los endpoints. Deja tail de logs del backend (Ctrl+C para salir sin tumbar el stack).

Para detener:
```bash
./stop.sh        # detiene contenedores
./stop.sh clean  # detiene y borra volumen de datos (estado limpio)
```

Endpoints mostrados en la presentación:
- Backend API: http://localhost:8080 (Swagger UI: /swagger-ui.html)
- Eureka: http://localhost:8761
- Panel UI: http://localhost:4321

Si necesitas rebuild forzado antes de una demo tras cambios de código:
```bash
podman compose -f magnalio/docker-compose.yml build --no-cache app
./start.sh
```
