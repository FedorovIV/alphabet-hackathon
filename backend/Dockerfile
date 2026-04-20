FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace/backend

COPY backend/pom.xml pom.xml
COPY backend/.mvn .mvn
COPY backend/mvnw mvnw
COPY backend/mvnw.cmd mvnw.cmd

RUN mvn -q -DskipTests dependency:go-offline

COPY backend/src src

RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /workspace/backend/target/backend-0.0.1-SNAPSHOT.jar app.jar
COPY docs /app/docs
COPY sample-data /app/sample-data

RUN mkdir -p /app/storage/xml

ENV APP_STORAGE_ROOT=/app/storage/xml
ENV APP_VALIDATION_SCHEMA_ROOT=/app/docs/xsd
ENV APP_SAMPLE_DOCUMENTS_ROOT=/app/sample-data

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
