# syntax=docker/dockerfile:1
# Imagen de notificaciones-service (corte 3). Multi-stage: se compila con Maven dentro del contenedor y la imagen
# final solo lleva el JRE y el .jar, corriendo con un usuario sin privilegios.

# ---------- etapa 1: compilacion
FROM maven:3.9.9-eclipse-temurin-21 AS compilacion
WORKDIR /fuente
# Primero solo el pom: Docker reutiliza esta capa (dependencias descargadas) mientras el pom no cambie.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests && cp target/notificaciones-service-*.jar /fuente/app.jar

# ---------- etapa 2: ejecucion
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S banco && adduser -S banco -G banco
WORKDIR /app
COPY --from=compilacion /fuente/app.jar app.jar
RUN mkdir -p /app/data && chown -R banco:banco /app
USER banco
EXPOSE 8085

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=10   CMD wget -qO- http://localhost:8085/actuator/health > /dev/null || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
