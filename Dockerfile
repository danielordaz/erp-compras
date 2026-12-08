# syntax=docker/dockerfile:1

# ---------- Etapa 1: compilación ----------
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace

# Cachea las dependencias de Maven mientras no cambie el pom.xml
COPY pom.xml ./
RUN mvn -B -q -DskipTests dependency:go-offline

# Compila el jar ejecutable (sin tests: los tests usan H2 y se ejecutan fuera de la imagen)
COPY src ./src
RUN mvn -B -Dmaven.test.skip=true package

# ---------- Etapa 2: ejecución ----------
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S spring && adduser -S spring -G spring

WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar

USER spring:spring

EXPOSE 8084

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=5 \
  CMD wget -q -O /dev/null http://127.0.0.1:8084/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
