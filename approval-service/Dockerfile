# syntax=docker/dockerfile:1
# approval-service/Dockerfile (contexte de build = racine du dépôt)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY contracts/ contracts/
COPY approval-service/pom.xml approval-service/pom.xml
COPY approval-service/src approval-service/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -f approval-service/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /build/approval-service/target/*.jar app.jar
USER app
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
