## 2026-11-29 : approval-service (P3)

| Sujet | Décision | Contrat modifié ? | Prévenus |
|---|---|---|---|
| Exceptions du client SOAP | On réutilise `ChangeFreezeException` et `DependencyUnavailableException` (package `com.changeguard.change.error`, écrites par P1) au lieu de créer `ApprovalUnavailableException` dans `client.approval`. Écart avec le point 7 des décisions validées. | Non | P4 (accord le 29/11), P1 (à informer) |
| Variables du client SOAP | `APPROVAL_SOAP_URL` (défaut `http://localhost:8083/ws`) et `APPROVAL_SOAP_TIMEOUT_MS` (défaut 2000) | Non | P4 (accord le 29/11) |
| Profil du client | Le client SOAP réel n'est actif que hors profil `mock` (`@Profile("!mock")`). Dans le Compose, définir `SPRING_PROFILES_ACTIVE`. | Non | P4 |
| `changeId` | `xs:string` dans l'XSD ; le client convertit le `Long` de `ApprovalClient` avec `String.valueOf` | Non | P1 (PR #3) |
| Unicité des approbations | Colonne `approved_change_id` avec contrainte unique : deux demandes simultanées ne peuvent pas être approuvées toutes les deux | Non (interne au service) | P1 (PR #17 en revue) |