# Suivi de couverture du cahier des charges

| Exigence | Couverture cible | Preuve attendue |
|---|---|---|
| Architecture claire | ✅ Livré | `docs/ARCHITECTURE.md` et `docs/DECISIONS.md` |
| Domaines métier | ✅ Prototype livré | packages `player`, `matchmaking`, `leaderboard`, `economy`, `community`, `admin` |
| API versionnée | ✅ Livré | `/api/v1` et `docs/API.md` |
| Persistance | Partielle | profil en MySQL, domaines simulés explicitement |
| Sécurité | ✅ Dev / durcissement prod restant | rôles configurables, contrôle de propriété et secrets d’environnement |
| Validation/erreurs | ✅ Livré | Bean Validation + `ApiError` |
| Observabilité | ✅ Livré | Micrometer agrégé, découverte de cibles Prometheus, Grafana, Alertmanager et règles |
| Résilience | Partielle | healthchecks, redémarrage, limites documentées |
| Tests | ✅ Livré | tests unitaires, API sécurisée et intégration H2 |
| Performance | ✅ Cadre livré | métriques, pool Hikari, scénarios de charge documentés |

Ce fichier est mis à jour à chaque phase afin de distinguer ce qui est réellement livré de ce qui reste une évolution.
