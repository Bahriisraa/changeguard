# ChangeGuard : gabarit du rapport

Rapport final : PDF de 8 à 12 pages. Assemblage : P1.
Chaque rédacteur envoie sa partie à P1 avant le **dimanche 6 décembre**.

## Plan

| N° | Section | Pages | Rédacteur |
|----|---------|-------|-----------|
| 1 | Le problème et l'idée de ChangeGuard | 0,5 | P1 (proposition) |
| 2 | Architecture et schéma | 1 | P4 (schéma) |
| 3 | Choix de chaque protocole et justification | 1,5 | P1 |
| 4 | change-service : REST, états, vagues, résilience | 2 | P1 |
| 5 | health-service et target-app | 1,5 | P2 |
| 6 | approval-service | 1,5 | P3 |
| 7 | Docker, Compose, résilience, démonstration des pannes | 1,5 | P4 |
| 8 | Tests et scénarios de démonstration | 1 | P1 assemble (proposition) |
| 9 | Difficultés, limites et pistes d'amélioration | 1 | P1 assemble (proposition) |
|   | **Total** | **11,5** | |

Une page correspond à environ 400 mots, moins avec un tableau ou une figure.

## Consignes pour tous

- Écrire au présent, avec des phrases courtes.
- Commencer chaque section par son idée principale.
- Ne pas recopier le cahier commun : résumer et justifier.
- Garder les mêmes noms partout : `api-gateway`, `change-service`, `health-service`, `approval-service`, `target-app`.
- Écrire les états tels quels : `PENDING_APPROVAL`, `APPROVED`, `REJECTED`, `DEPLOYING`, `PAUSED`, `COMPLETED`, `ROLLED_BACK`.
- Écrire les états de santé tels quels : `SAIN`, `DEGRADE`, `EN_PANNE`.
- Donner un titre à chaque figure et à chaque tableau. P1 les numérote à l'assemblage.
- N'annoncer comme réussi que ce qui a été testé, avec la date du test.
- Ne mettre aucun mot de passe ni secret, y compris dans les captures d'écran.

## 1. Le problème et l'idée de ChangeGuard (0,5 page)

- Le problème traité : le risque d'une mise en production.
- L'idée : approbation, déploiement par vagues, surveillance de la santé, pause ou retour arrière.

## 2. Architecture et schéma (1 page)

- Un schéma avec les services, les ports, les bases et les protocoles.
- Quelques phrases : qui appelle qui, et qui détient quelle donnée.

## 3. Choix de chaque protocole et justification (1,5 page)

- REST, gRPC et SOAP : le besoin, la raison du choix, la limite.
- Un tableau de comparaison.

## 4. change-service (2 pages)

- Rôle, structure et API REST.
- États d'un changement et déploiement par vagues.
- Résilience, tests et limites.

## 5. health-service et target-app (1,5 page)

- Le contrat `health.proto` et ses trois appels.
- Le calcul de l'état de santé à partir des mesures.
- Le mode simulé, les tests et les limites.

## 6. approval-service (1,5 page)

- Le contrat XSD et WSDL, écrit avant le code.
- Les opérations `RequestApproval` et `GetChangeStatus`.
- Les règles métier, dont la période de gel et `ChangeFreezeFault`.
- La base de données, les tests et les limites.

## 7. Docker, Compose, résilience et pannes (1,5 page)

- Les images, le Compose, les healthchecks et la gateway.
- Les réglages Resilience4j.
- La démonstration : arrêt de `health-service`, puis de `approval-service`, avec le résultat observé.

## 8. Tests et scénarios de démonstration (1 page)

Chaque membre envoie : le nombre de tests de son service, ce qu'ils couvrent et la date du dernier succès.

| Scénario | Résultat attendu |
|----------|------------------|
| Sain | `COMPLETED` |
| Défectueux | `ROLLED_BACK` |
| `health-service` arrêté | `PAUSED`, réponse 503 |
| `approval-service` arrêté | `PENDING_APPROVAL`, réponse 503 |

## 9. Difficultés, limites et pistes d'amélioration (1 page)

Chaque membre envoie trois points : une difficulté et sa solution, une limite, une amélioration.

- Citer que les vagues sont simulées : aucun trafic réel n'est déplacé.
- Citer les bonus non réalisés.
