# Multi-stage build para servicio magnalio
# Etapa de build
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace

# Copiamos pom y descargamos dependencias primero (capa caché)
COPY pom.xml .
# Nota: se elimina cache mount BuildKit para compatibilidad con docker-compose externo
RUN mvn -q -B dependency:go-offline || (echo "Fallo descargando dependencias" && exit 1)

# Copiamos el código fuente
COPY src ./src

# Compilamos (skip tests para rapidez en build container)
RUN mvn -q -B clean package -DskipTests || (echo "Fallo build Maven" && exit 1)

# Etapa runtime (JRE slim)
FROM eclipse-temurin:21-jre
USER root
RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates \
    && rm -rf /var/lib/apt/lists/*

ENV APP_HOME=/app \
    JAVA_OPTS="" \
    SPRING_PROFILES_ACTIVE=local-pg \
    TZ=UTC

WORKDIR ${APP_HOME}

# Copiamos el jar construido
COPY --from=build /workspace/target/*.jar app.jar

# Usuario no root
RUN useradd -u 10001 -r -s /usr/sbin/nologin appuser \
    && mkdir -p /app/logs \
    && chown -R appuser:appuser /app
USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
