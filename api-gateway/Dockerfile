# syntax=docker/dockerfile:1
# api-gateway/Dockerfile (contexte de build = racine du dépôt)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY api-gateway/src api-gateway/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -f api-gateway/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /build/api-gateway/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
