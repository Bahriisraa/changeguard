# syntax=docker/dockerfile:1
# change-service/Dockerfile (contexte de build = racine du dépôt)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY contracts/ contracts/
COPY change-service/pom.xml change-service/pom.xml
COPY change-service/src change-service/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -f change-service/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /build/change-service/target/*.jar app.jar
USER app
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
