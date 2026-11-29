# Guide P2 — lancer, tester, livrer

## Ouvrir dans IntelliJ
File > Open > selectionner le dossier du zip (racine). Dans la fenetre Maven, "+" puis choisir
`health-service/pom.xml` et `target-app/pom.xml` (deux projets Maven independants, pas de module partage).
SDK : Java 17. Si IntelliJ ne voit pas les classes gRPC : clic droit sur le pom > Maven > Generate Sources and Update Folders.

## Lancer avec Docker Compose (toujours Compose, jamais `docker run` seul)
```
cp .env.example .env            # puis adapter HEALTH_DB_PASSWORD
docker compose up -d --build    # base + health-service + target-app
docker compose ps               # les 3 services doivent etre "healthy"
bash postman/grpcurl/01_list.sh
docker compose down             # arret (ajouter -v pour effacer la base)
```

## Lancer depuis IntelliJ / Maven (base seule via Compose)
```
docker compose up -d health-db
export HEALTH_DB_USER=health_user HEALTH_DB_PASSWORD=changeme
cd health-service
SPRING_PROFILES_ACTIVE=mock mvn spring-boot:run     # serveur simule
mvn spring-boot:run                                 # vrai service
cd ../target-app && mvn spring-boot:run             # envoie les mesures
```
Dans IntelliJ : variables d'environnement HEALTH_DB_USER / HEALTH_DB_PASSWORD dans la Run Configuration.

## Dockerfile modele
Chaque service a son Dockerfile (contexte = racine du depot). Pour un nouveau service : copier le
Dockerfile dans son dossier et changer le nom du dossier, le port (EXPOSE) et le `COPY contracts/`.

## Tests
`mvn test` dans chaque service (H2 en memoire, aucun PostgreSQL requis).

## Regles du mock (a donner a P1)
nom contient : vide -> INVALID_ARGUMENT | inconnu -> NOT_FOUND | panne -> EN_PANNE 50 % |
degrade -> DEGRADE 20 % | lent -> repond apres 5 s | autre -> SAIN.
