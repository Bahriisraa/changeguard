# Architecture de la partie P2 (gRPC)

```
 target-app :8084                         health-service :9090 (gRPC) / :8082 (Actuator)        health-db
 ┌──────────────────┐   ReportMetrics     ┌─────────────────────────────────────────────┐      ┌──────────┐
 │ TrafficSimulator │  (unaire, 1 / s)    │ GrpcServerRunner ──► HealthGrpcService       │      │ health_db│
 │ MetricsReporter  │ ──────────────────► │                        │   (ou Mock si profil)│ ───► │ metrics  │
 │ (BAD_CHANGE)     │   deadline 500 ms   │        HealthQueryService ──► HealthEvaluator│      └──────────┘
 └──────────────────┘                     │        MeasureRepository (JPA)  MeasurePurger│
                                          └───────▲───────────────────▲─────────────────┘
                       GetServiceHealth (unaire)  │                   │ StreamMetrics (streaming serveur)
                       deadline 2000 ms           │                   │
                 change-service (P1) ─────────────┘          grpcurl (demonstration)
```

Regle de sante (fenetre glissante de 10 s) :
- taux = somme(erreurs) / somme(requetes) x 100 ; latence = moyenne ponderee par les requetes
- SAIN : < 10 % et < 500 ms | DEGRADE : 10 a 30 % ou >= 500 ms | EN_PANNE : >= 30 % (prioritaire)
