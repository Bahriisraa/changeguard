# ChangeGuard

ChangeGuard déploie un changement **par vagues (1 %, 10 %, 100 %)**, surveille la santé du service cible après chaque vague et **annule automatiquement** le changement si le taux d'erreurs dépasse le seuil.

Mini-projet *Architecture SOA et Services Web* : trois services métier qui utilisent trois protocoles différents (REST, gRPC, SOAP), une API gateway, une application cible pour la démonstration, le tout orchestré par Docker Compose.

**Équipe :BAHRI ISRAA - REJICHI LINA - GODHBENI MOHAMED AZIZ - AMAMI IHEB 

## Architecture

```
Client (Postman, curl, grpcurl)
        │
        ▼
api-gateway :8080
        │
        ▼
change-service :8081 ──► change-db (change_db)
        │
        ├── SOAP ──► approval-service :8083 ──► approval-db (approval_db)
        │
        └── gRPC ──► health-service :9090 (Actuator :8082) ──► health-db (health_db)
                          ▲
                          │ ReportMetrics (gRPC, chaque seconde)
                     target-app :8084
```

| Service | Protocole | Rôle |
|---|---|---|
| `api-gateway` | REST | Point d'entrée unique, route `/api/v1/**` vers change-service (timeout de réponse 60 s) |
| `change-service` | REST | Orchestre : approbation, trois vagues, lecture de santé, décision (continuer, pause, rollback) |
| `approval-service` | SOAP | Simule un système d'approbation (contrat XSD/WSDL, période de gel, SOAP Fault) |
| `health-service` | gRPC | Reçoit les mesures de target-app, calcule l'état de santé sur les 10 dernières secondes |
| `target-app` | HTTP | Application « déployée » : trafic simulé, mode `BAD_CHANGE` |

Chaque service a sa propre base PostgreSQL (`target-app` n'en a pas). Les services communiquent par leur nom sur le réseau Docker `changeguard-net`.

### Pourquoi trois protocoles

- **REST (change-service)** : API exposée aux clients, ressources claires, codes HTTP standard, spécification OpenAPI.
- **gRPC (health-service)** : échange interne rapide, contrat strict (`.proto`) et flux continu de mesures (streaming).
- **SOAP (approval-service)** : simule un système hérité ou partenaire, avec un contrat formel (XSD/WSDL) et des SOAP Faults pour les erreurs métier.

### Résilience

Chaque appel entre services est protégé par un timeout (ou une deadline), un retry avec backoff exponentiel, un circuit breaker (Resilience4j) et un repli qui produit une réponse 503 propre. Les erreurs métier (gel, refus, état invalide) ne comptent pas comme des pannes. La configuration est dans `change-service/src/main/resources/application-resilience.yml`.

## Prérequis

- Docker et Docker Compose v2 (commande `docker compose`).
- Ports libres sur la machine : **8080** (gateway), **8083** (SOAP) et **9090** (gRPC).
- Pour lancer les tests ou les services hors Docker : Java 17 et Maven (change-service fournit `./mvnw`).

## Lancement

```bash
git clone <url-du-depot>
cd changeguard
cp .env.example .env
docker compose up -d --build
docker compose ps
```

Le premier démarrage est long (téléchargement des images, compilation Maven). Attends que les **8 conteneurs** soient `(healthy)` (environ 1 à 2 minutes). Pour arrêter : `docker compose down` (ajouter `-v` pour effacer aussi les données des bases).

Si `docker compose up` affiche une erreur « copiez .env.example en .env », le fichier `.env` n'existe pas : refais la commande `cp`.

## Ports

| Composant | Port | Publié sur la machine |
|---|---|---|
| api-gateway | 8080 | oui (point d'entrée) |
| change-service | 8081 | non |
| health-service (Actuator) | 8082 | non |
| health-service (gRPC) | 9090 | oui (pour grpcurl) |
| approval-service (SOAP) | 8083 | oui (pour tester le SOAP) |
| target-app | 8084 | non |

## API REST (`/api/v1`, via la gateway sur `localhost:8080`)

| Méthode et URI | Rôle | Réponses |
|---|---|---|
| `POST /changes` | Crée un changement (état `PENDING_APPROVAL`) | 201 + `Location`, 400 |
| `GET /changes` | Liste les changements | 200 |
| `GET /changes/{id}` | Consulte un changement | 200, 404 |
| `POST /changes/{id}/deployments` | Lance le déploiement par vagues (synchrone, environ 15 s) ou le reprend s'il est en pause | 200, 404, 409, 503 |
| `POST /changes/{id}/rollbacks` | Annule un changement (depuis `PAUSED` ou `COMPLETED`) | 200, 404, 409 |
| `GET /changes/{id}/waves` | Liste les vagues | 200, 404 |

Codes : **400** requête invalide, **404** inconnu, **409** état invalide, refus ou période de gel, **503** service dépendant indisponible.

### États d'un changement

`PENDING_APPROVAL` → `APPROVED` → `DEPLOYING` → `COMPLETED`, avec les sorties `REJECTED` (refus ou gel), `PAUSED` (santé dégradée ou health-service indisponible, reprise possible) et `ROLLED_BACK` (panne détectée ou rollback manuel).

### Santé (calculée sur les 10 dernières secondes)

| État | Condition | Action de change-service |
|---|---|---|
| `SAIN` | erreurs < 10 % et latence < 500 ms | vague suivante |
| `DEGRADE` | erreurs entre 10 et 30 %, ou latence ≥ 500 ms | `PAUSED` |
| `EN_PANNE` | erreurs ≥ 30 % | `ROLLED_BACK` automatique |

Les seuils se règlent par `ERROR_THRESHOLD`, `LATENCY_THRESHOLD_MS` et `DOWN_ERROR_THRESHOLD` dans `.env`.

### Exemples d'appels

```bash
BASE=http://localhost:8080/api/v1

# Créer un changement (201 + en-tête Location)
curl -i -X POST $BASE/changes -H "Content-Type: application/json" \
  -d '{"title":"Mise à jour du panier v2","targetService":"target-app","requestedBy":"alice"}'

# Déployer (environ 15 s), puis voir les vagues
curl -i --max-time 70 -X POST $BASE/changes/1/deployments
curl -s $BASE/changes/1/waves

# Rollback manuel
curl -i -X POST $BASE/changes/1/rollbacks
```

Le `targetService` d'un changement doit valoir `target-app` pour la démonstration.

## Scénarios de démonstration

Quatre scripts dans `postman/scripts/`, à lancer avec la stack démarrée. Laisser environ 30 secondes entre deux scénarios.

| Script | Scénario | Résultat attendu |
|---|---|---|
| `01_sain.sh` | Déploiement sain | `COMPLETED`, 3 vagues `SUCCEEDED` |
| `02_defectueux.sh` | `BAD_CHANGE=true` : la santé passe à `EN_PANNE` | `ROLLED_BACK` dès la 1re vague |
| `04_panne_approval.sh` | `docker compose stop approval-service` | 503, le changement reste `PENDING_APPROVAL` |
| `03_panne_health.sh` | `docker compose stop health-service` | 503, le changement passe `PAUSED` |

```bash
./postman/scripts/01_sain.sh
./postman/scripts/02_defectueux.sh
./postman/scripts/04_panne_approval.sh
./postman/scripts/03_panne_health.sh
```

Après la panne de health-service, attendre environ 2 minutes avant de refaire un déploiement (le circuit breaker et la reconnexion gRPC ont besoin de ce délai).

## Tester les services

### gRPC (health-service)

`grpcurl` installé par `snap` peut bloquer sur certaines machines : la version Docker fonctionne partout.

```bash
alias grpcurl='docker run --rm --network host fullstorydev/grpcurl'

grpcurl -plaintext localhost:9090 list
grpcurl -plaintext -d '{"service_name":"target-app"}' localhost:9090 \
  changeguard.health.v1.HealthService/GetServiceHealth
grpcurl -plaintext -d '{"service_name":"target-app","interval_ms":1000}' localhost:9090 \
  changeguard.health.v1.HealthService/StreamMetrics   # flux en direct, Ctrl+C pour arrêter
```

Autres scripts : `postman/grpcurl/`.

### SOAP (approval-service)

Requêtes d'exemple dans `postman/soap/` (`request-approval.xml`, `get-change-status.xml`, `bad-request.xml`), à envoyer en POST sur `http://localhost:8083/ws` avec l'en-tête `Content-Type: text/xml`. Le WSDL est servi sur `http://localhost:8083/ws/approval.wsdl`.

### Collection Postman

`postman/change-service.postman_collection.json` : importer dans Postman, variable `baseUrl = http://localhost:8080`, timeout de requête 60 s.

## Tests automatiques

Chaque service a ses tests unitaires et un test d'intégration (H2 en mémoire, sans Docker ni réseau). Sans installer Java ni Maven, on peut les lancer avec Docker :

```bash
docker run --rm -v "$PWD":/w -v ~/.m2:/root/.m2 -w /w maven:3.9-eclipse-temurin-17 mvn -f change-service/pom.xml test
docker run --rm -v "$PWD":/w -v ~/.m2:/root/.m2 -w /w maven:3.9-eclipse-temurin-17 mvn -f approval-service/pom.xml test
docker run --rm -v "$PWD":/w -v ~/.m2:/root/.m2 -w /w maven:3.9-eclipse-temurin-17 mvn -f health-service/pom.xml test
docker run --rm -v "$PWD":/w -v ~/.m2:/root/.m2 -w /w maven:3.9-eclipse-temurin-17 mvn -f target-app/pom.xml test
```

Avec Java 17 et Maven installés, `mvn test` dans le dossier du service suffit. Résultat attendu : `BUILD SUCCESS` pour chaque service (respectivement 52, 17, 22 et 4 tests). Un message `ERROR ... Unique index or primary key violation` dans les logs d'approval-service est normal : un test vérifie volontairement qu'un même changement ne peut pas être approuvé deux fois.

## Développement sans Docker

change-service démarre avec les profils `local` (base H2 dans un fichier) et `mock` (faux clients) par défaut :

```bash
cd change-service && ./mvnw spring-boot:run
```

Dans Docker, le profil actif est `docker,resilience` : PostgreSQL, vrais clients SOAP et gRPC, configuration Resilience4j.

## Contrats

Dossier `contracts/` : `health.proto` (gRPC, version `v1`), `approval.xsd` et `approval.wsdl` (SOAP), `openapi.yaml` (REST). Chaque service génère ses classes à partir de ce dossier : le contexte de build Docker est donc la **racine du dépôt**.

Règle du groupe : personne ne modifie un contrat seul ; toute décision est notée dans `docs/DECISIONS.md`.

## Configuration

Toute la configuration passe par des variables d'environnement lues dans `.env` (copie de `.env.example`). Seul `.env.example` est versionné ; aucun secret n'est dans le dépôt.

## Dépannage

| Symptôme | Cause et solution |
|---|---|
| `Bind for 0.0.0.0:9090 failed: port is already allocated` | Un autre conteneur ou programme utilise le port. Voir qui : `docker ps` et `sudo ss -ltnp \| grep 9090`, puis l'arrêter. |
| Erreur « copiez .env.example en .env » | Le fichier `.env` est absent : `cp .env.example .env`. |
| Un service reste `starting` | Attendre 1 à 2 minutes (démarrage Java), puis `docker compose logs <service> \| tail -40`. |
| `grpcurl` répond `context deadline exceeded` | `grpcurl` installé par snap : utiliser l'alias Docker ci-dessus. |
| Un déploiement répond 503 juste après le redémarrage de health-service | Le circuit breaker et le canal gRPC se rétablissent en environ 2 minutes. |
| Repartir de bases vides | `docker compose down -v` puis `docker compose up -d`. |

## Limites connues

- Les vagues sont **simulées** : le pourcentage est enregistré, mais target-app ne répartit pas de vrai trafic. Le rollback change l'état du changement, sans restaurer une ancienne version.
- Le déploiement est **synchrone** (environ 15 s) : un déploiement interrompu par un plantage peut rester en `DEPLOYING`.
- Les bases utilisent `ddl-auto: update` (pas de migrations).
- La configuration Resilience4j est activée par le Compose (`SPRING_PROFILES_ACTIVE=docker,resilience`) ; elle pourrait être chargée depuis l'`application.yaml` du service pour s'appliquer aussi hors Docker.

## Structure du dépôt

```
api-gateway/  change-service/  health-service/  approval-service/  target-app/
contracts/    postman/ (collection, scripts, requêtes SOAP, scripts grpcurl)
docs/         docker-compose.yml  .env.example  README.md
```
