# syntax=docker/dockerfile:1

# Сборка: зависимости берутся из Maven Central; тесты запускаются отдельно через mvn verify
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# Запуск: только JRE и собранный jar, процесс работает не от root
FROM gcr.io/distroless/java21-debian13@sha256:249e69f52732caa6fe4d316fbad209a624ca9652f9c3f61a0dfc91105bdee0e3
WORKDIR /app
ENV BIND_ADDRESS=0.0.0.0
COPY --from=build /src/target/dymsher.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
