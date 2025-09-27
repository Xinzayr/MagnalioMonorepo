---
applyTo: '**'
---
# Magnalio Backend — Integración local con Eureka y PostgreSQL

Objetivo
- Añadir descubrimiento de servicios con Eureka y usar PostgreSQL local (con Flyway) manteniendo un perfil H2 para desarrollo rápido.
- Mantener Swagger, Actuator, DevTools y JPA/Validation como sugerido.
- Dejar la API lista para ser consumida por una interfaz en Astro (sin login por ahora).

Resumen de lo que harás
1) Agregar dependencias (incluye Spring Cloud Eureka, Postgres, Flyway y Swagger).
2) Configurar perfiles: dev (H2) y local-pg (PostgreSQL).
3) Levantar PostgreSQL local (puerto 45432) con Docker.
4) Crear y ejecutar un Eureka Server local.
5) Registrar el backend como Eureka Client.
6) Verificar Swagger y endpoints.

---

## 1) Dependencias (pom.xml)

Asegúrate de tener estas dependencias. Si generaste con Initializr, solo revisa/añade las que falten.

Obligatorias del proyecto:
- spring-boot-starter-web
- spring-boot-starter-data-jpa
- spring-boot-starter-validation
- spring-boot-starter-actuator
- h2
- lombok
- spring-boot-devtools
- org.springdoc:springdoc-openapi-starter-webmvc-ui

PostgreSQL + migraciones:
- postgresql
- flyway-core

Eureka:
- spring-cloud-starter-netflix-eureka-client (en el backend)
- spring-cloud-starter-netflix-eureka-server (en el proyecto del servidor Eureka)

Gestión de versiones Spring Cloud (BOM):
- Agrega el BOM compatible con tu versión de Spring Boot. Con Boot 3.5.x, usa la línea 2024.0.x (o la que Initializr resuelva).
  - Si tu IDE no resuelve 2024.0.x, prueba 2023.0.5.

Ejemplo de sección BOM (aprox):
```xml
<properties>
  <java.version>21</java.version>
  <spring-cloud.version>2024.0.0</spring-cloud.version>
</properties>

<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework.cloud</groupId>
      <artifactId>spring-cloud-dependencies</artifactId>
      <version>${spring-cloud.version}</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```

Dependencias clave (sin versiones explícitas; las resuelve el BOM/Boot):
```xml
<!-- Swagger/OpenAPI -->
<dependency>
  <groupId>org.springdoc</groupId>
  <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
</dependency>

<!-- Eureka Client en el backend -->
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>

<!-- Postgres + Flyway -->
<dependency>
  <groupId>org.postgresql</groupId>
  <artifactId>postgresql</artifactId>
  <scope>runtime</scope>
</dependency>
<dependency>
  <groupId>org.flywaydb</groupId>
  <artifactId>flyway-core</artifactId>
</dependency>
```

Nota
- Mantén H2 para el perfil dev rápido.
- En perfil local-pg, usa Flyway y desactiva cambios automáticos de schema por Hibernate.

---

## 2) Perfiles y configuración (YAML)

Estructura recomendada (tres archivos):
- `src/main/resources/application.yml` (base)
- `src/main/resources/application-dev.yml` (H2)
- `src/main/resources/application-local-pg.yml` (Postgres en localhost:45432)

Base (application.yml):
```yaml
spring:
  application:
    name: magnalio
  jackson:
    serialization:
      WRITE_DATES_AS_TIMESTAMPS: false

server:
  port: ${PORT:8080}

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: always

# CORS pensado para Astro local
cors:
  allowed-origins: "http://localhost:4321"

# Swagger UI accesible en /swagger-ui.html
springdoc:
  api-docs:
    path: /v3/api-docs
  swagger-ui:
    path: /swagger-ui.html

# Eureka client (se sobreescribe si hace falta por perfil)
eureka:
  client:
    enabled: true
    service-url:
      defaultZone: ${EUREKA_SERVER_URL:http://localhost:8761/eureka}
    register-with-eureka: true
    fetch-registry: true
  instance:
    prefer-ip-address: false
    instance-id: ${spring.application.name}:${server.port}
```

Perfil dev (H2): `application-dev.yml`
```yaml
spring:
  datasource:
    url: jdbc:h2:mem:magnalio;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
    username: sa
    password:
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false

# Flyway off en H2 rápido
spring:
  flyway:
    enabled: false
```

Perfil local-pg (Postgres): `application-local-pg.yml`
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:45432/magnalio
    username: magnalio
    password: Unknown201
  jpa:
    hibernate:
      ddl-auto: validate   # valida contra el esquema creado por Flyway
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
    show-sql: false

spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
    validate-on-migrate: true
```

Cómo ejecutar con el perfil deseado:
- H2 (rápido): `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`
- Postgres local: `./mvnw spring-boot:run -Dspring-boot.run.profiles=local-pg`

---

## 3) PostgreSQL local en puerto 45432

Si no tienes Postgres instalado, usa Docker. Crea `docker-compose.yml` en la raíz del repo:

```yaml
services:
  postgres:
    image: postgres:16
    container_name: magnalio-postgres
    restart: unless-stopped
    ports:
      - "45432:5432"
    environment:
      POSTGRES_USER: magnalio
      POSTGRES_PASSWORD: Unknown201
      POSTGRES_DB: magnalio
    volumes:
      - pgdata:/var/lib/postgresql/data
volumes:
  pgdata:
```

Levantar:
```bash
docker compose up -d
# Ver estado
docker compose ps
```

Verificar conexión:
```bash
PGPASSWORD=Unknown201 psql -h localhost -p 45432 -U magnalio -d magnalio -c "\dt"
```

---

## 4) Migraciones con Flyway

Crea el directorio: `src/main/resources/db/migration/`

Archivo inicial mínimo: `V1__init.sql` (ajústalo a tu modelo real)

```sql
-- Proveedores
CREATE TABLE IF NOT EXISTS providers (
    id UUID PRIMARY KEY,
    company_name VARCHAR(255) NOT NULL,
    contact_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(64),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Pagos
CREATE TABLE IF NOT EXISTS payments (
    id UUID PRIMARY KEY,
    provider_id UUID NOT NULL REFERENCES providers(id) ON DELETE RESTRICT,
    amount NUMERIC(19,2) NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    paid_at TIMESTAMP WITH TIME ZONE NULL,
    description VARCHAR(512)
);

-- Índices útiles
CREATE INDEX IF NOT EXISTS idx_payments_status ON payments(status);
CREATE INDEX IF NOT EXISTS idx_payments_provider ON payments(provider_id);
CREATE INDEX IF NOT EXISTS idx_providers_company ON providers(company_name);
```

Notas
- En perfil `local-pg`, Flyway ejecuta estas migraciones automáticamente al iniciar.
- Ajusta nombres de columnas para que coincidan con tus entidades (o usa @Column en el código).

---

## 5) Eureka Server (proyecto aparte, simple)

Crea un proyecto Spring Boot mínimo llamado `eureka-server` con:
- Dependencia: `spring-cloud-starter-netflix-eureka-server`
- Web (opcional) para servir el dashboard (lo incluye).
- Versión de Spring Cloud alineada al backend (mismo BOM).

Clase principal:
```java
package com.example.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {
  public static void main(String[] args) {
    SpringApplication.run(EurekaServerApplication.class, args);
  }
}
```

`src/main/resources/application.yml`:
```yaml
server:
  port: 8761

spring:
  application:
    name: eureka-server

eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
  server:
    wait-time-in-ms-when-sync-empty: 0
```

Ejecuta:
```bash
./mvnw spring-boot:run
# Dashboard en: http://localhost:8761
```

---

## 6) Registrar el backend como Eureka Client

En el backend (Magnalio):
- Ya añadiste `spring-cloud-starter-netflix-eureka-client`.
- Opcional: anotar tu clase @SpringBootApplication con `@EnableDiscoveryClient` (con Spring Cloud reciente se auto-habilita; es opcional pero explícito).

Config ya incluida en `application.yml`:
```yaml
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_SERVER_URL:http://localhost:8761/eureka}
```

Asegúrate de arrancar primero el Eureka Server y luego el backend:
```bash
# 1) Eureka
cd eureka-server && ./mvnw spring-boot:run

# 2) Backend con Postgres
cd ../Magnalio && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local-pg
```

Verás tu servicio `magnalio` registrado en el dashboard de Eureka.

---

## 7) Swagger, Actuator y CORS

- Swagger UI: http://localhost:8080/swagger-ui.html
- API docs: http://localhost:8080/v3/api-docs
- Actuator health: http://localhost:8080/actuator/health
- CORS: Mantén permitido el origen `http://localhost:4321` para integrar con Astro.

Si usas un filtro/config CORS en código, verifica que use la prop `cors.allowed-origins` o que incluya explícitamente `http://localhost:4321`.

Ejemplo rápido (si lo gestionas en WebMvcConfigurer):
```java
registry.addMapping("/api/**")
  .allowedOrigins("http://localhost:4321")
  .allowedMethods("GET","POST","PUT","DELETE","OPTIONS")
  .allowedHeaders("*");
```

---

## 8) Comandos útiles

- Compilar rápido sin tests:
  ```bash
  ./mvnw -DskipTests package
  ```
- Ejecutar perfil H2:
  ```bash
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
  ```
- Ejecutar perfil Postgres:
  ```bash
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=local-pg
  ```
- Variables de entorno (alternativa):
  ```bash
  export SPRING_PROFILES_ACTIVE=local-pg
  export EUREKA_SERVER_URL=http://localhost:8761/eureka
  ```

---

## 9) Checklist de verificación

- [ ] `docker compose ps` muestra Postgres en 45432.
- [ ] `http://localhost:8761` muestra Eureka Server en UP.
- [ ] Backend inicia con `local-pg` sin errores de schema (Flyway ok).
- [ ] Backend aparece en Eureka como `magnalio`.
- [ ] Swagger UI responde en `http://localhost:8080/swagger-ui.html`.
- [ ] Endpoints `/api/**` operativos con Postgres.
- [ ] CORS permite `http://localhost:4321`.

---

## 10) Notas y recomendaciones

- Hibernate DDL:
  - En Postgres usa `ddl-auto=validate` (o `none`) y deja a Flyway gestionar el esquema.
  - En H2 (dev) puedes usar `update` para velocidad.
- Conexión JDBC:
  - Si cambias el puerto/usuario/DB, actualiza `application-local-pg.yml`.
- Escalabilidad futura:
  - Para múltiples servicios, cada uno se registra en Eureka con un `spring.application.name` único.
  - Considera Spring Cloud Gateway si planeas un API Gateway delante de múltiples servicios.

Listo. Con esto puedes trabajar localmente con Eureka y PostgreSQL y mantener H2 para un ciclo dev rápido. Cuando quieras, preparo el archivo de instrucciones para la interfaz Astro consumiendo este backend (sin login).