# syntax=docker/dockerfile:1

# Сборка: зависимости берутся из Maven Central; тесты запускаются отдельно через mvn verify
FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# Запуск: только JRE и собранный jar, процесс работает не от root
FROM cgr.dev/chainguard/jre@sha256:c10c2e887cb6348524ed9017cecbaf73819dec8012ca7a05cf7a1eac0e11c73e AS runtime
WORKDIR /app
ENV BIND_ADDRESS=0.0.0.0
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# CI packages the exact JAR produced by clean verify.
FROM runtime AS verified
COPY target/dymsher.jar app.jar

# Default Compose builds always compile the source.
FROM runtime AS server
COPY --from=build /src/target/dymsher.jar app.jar
