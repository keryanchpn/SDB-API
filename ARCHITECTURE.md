# Architecture

La documentation de référence de l’implémentation est désormais organisée dans le dossier [`docs/`](docs/).

- [Architecture cible](docs/ARCHITECTURE.md)
- [Décisions d’architecture](docs/DECISIONS.md)
- [Contrat API](docs/API.md)
- [Exploitation](docs/OPERATIONS.md)
- [Suivi de couverture](docs/IMPLEMENTATION_STATUS.md)
- [Traçabilité du cahier des charges](docs/TRACEABILITY.md)
- [Présentation architecture et décisions](docs/PRESENTATION_ARCHITECTURE.md)

Le projet est un monolithe modulaire Spring Boot : les domaines métier sont séparés dans le code, tandis que Prometheus, Grafana et Alertmanager sont déployés séparément pour préserver l’indépendance de la supervision.
