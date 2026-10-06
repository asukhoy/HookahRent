# syntax=docker/dockerfile:1

# Сборка: зависимости берутся из Maven Central; тесты (когда появятся) запускаются отдельно через mvn verify
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# Запуск: только JRE и собранный jar, процесс работает не от root
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /src/target/dymsher.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
