# Multi-stage build para eureka-server
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -B dependency:go-offline || (echo "Fallo dependencias" && exit 1)
COPY src ./src
RUN mvn -q -B clean package -DskipTests || (echo "Fallo build" && exit 1)

FROM eclipse-temurin:21-jre
USER root
RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates \
    && rm -rf /var/lib/apt/lists/*
ENV APP_HOME=/app \
    JAVA_OPTS="" \
    SPRING_PROFILES_ACTIVE=default \
    TZ=UTC
WORKDIR ${APP_HOME}
COPY --from=build /workspace/target/*.jar app.jar
RUN useradd -u 10002 -r -s /usr/sbin/nologin eureka && chown eureka:eureka app.jar
USER eureka
EXPOSE 8761
HEALTHCHECK --interval=30s --timeout=5s --start-period=25s --retries=3 CMD curl -f http://localhost:8761/actuator/health || exit 1
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
