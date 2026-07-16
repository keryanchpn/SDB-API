# SDB-API

Backend Spring Boot modulaire pour une plateforme de jeu compétitif, avec API REST, simulation de charge métier et observabilité Prometheus/Grafana.

## Démarrer

```bash
cp .env.example .env
docker compose up --build
```

L’API est disponible sur http://localhost:8081, Prometheus sur http://localhost:9090, Grafana sur http://localhost:3000 et Alertmanager sur http://localhost:9093.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Décisions d’architecture](docs/DECISIONS.md)
- [Contrat API](docs/API.md)
- [Exploitation](docs/OPERATIONS.md)
- [Sécurité](docs/SECURITY.md)
- [Performance et charge](docs/PERFORMANCE.md)
- [Suivi de couverture](docs/IMPLEMENTATION_STATUS.md)
- [Traçabilité du cahier des charges](docs/TRACEABILITY.md)
- [Présentation architecture et décisions](docs/PRESENTATION_ARCHITECTURE.md)
