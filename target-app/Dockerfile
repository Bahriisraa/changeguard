# Dockerfile modele (a copier dans chaque service : changer le dossier, le port et le COPY)
# Contexte de build = RACINE du depot (contracts/ doit etre accessible)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY contracts/ ./contracts/
COPY target-app/ ./target-app/
RUN mvn -q -f target-app/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /build/target-app/target/target-app.jar app.jar
# 8084 = HTTP (/ping, healthcheck)
EXPOSE 8084
ENTRYPOINT ["java","-jar","/app/app.jar"]
