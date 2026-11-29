# Dockerfile modele (a copier dans chaque service : changer le dossier, le port et le COPY)
# Contexte de build = RACINE du depot (contracts/ doit etre accessible)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY contracts/ ./contracts/
COPY health-service/ ./health-service/
RUN mvn -q -f health-service/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /build/health-service/target/health-service.jar app.jar
# 9090 = gRPC, 8082 = Actuator (healthcheck)
EXPOSE 9090 8082
ENTRYPOINT ["java","-jar","/app/app.jar"]
