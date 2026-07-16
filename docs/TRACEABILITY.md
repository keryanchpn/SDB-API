# Traçabilité du cahier des charges

Cette matrice relie les rubriques du document `Projet d’Architecture Back-End` aux éléments réellement livrés. Elle distingue volontairement un prototype fonctionnel d’une garantie de production.

| Rubrique | Couverture | Preuve / choix |
|---|---|---|
| 1. Vision du projet | ✅ | API de pilotage d’une plateforme compétitive : profils, joueurs, matchmaking, classement, économie, communauté et administration. |
| 2. Objectifs pédagogiques | ✅ | Découpage par domaines, ADR, validation, sécurité, tests, métriques et limites documentées. |
| 3. Périmètre architectural | ✅ | Monolithe modulaire décrit dans [`ARCHITECTURE.md`](ARCHITECTURE.md), avec plan de supervision séparé. |
| 4. Découpage DDD | ✅ prototype | Packages `player`, `matchmaking`, `leaderboard`, `economy`, `community`, `admin` et `securite`. |
| 5. Architecture des services | ✅ | Contrôleurs minces, services métier, événements internes et règles de dépendance. |
| 6. Architecture des API | ✅ | Contrats `/api/v1`, alias legacy `/api/profils`, Basic Auth, rôles et erreurs `ApiError`. |
| 7. Gestion des données | ⚠️ partielle | Profils persistés avec MySQL/JPA ; autres domaines explicitement en mémoire pour la démonstration. |
| 8. Matchmaking et calculs sensibles | ✅ prototype | File synchrone par mode, création de match à deux joueurs, validation des modes et métrique de file. |
| 9. Événements et communication interne | ✅ prototype | `MatchCreatedEvent` et écouteur de métriques ; pas de broker externe revendiqué. |
| 10. Sécurité backend | ✅ développement | BCrypt, comptes configurables, rôles `USER`/`ADMIN`/`MONITORING`, modération et erreurs 401/403 uniformes. OIDC/TLS restent à faire en production. |
| 11. Cohérence métier | ✅ | Bean Validation, règles de solde, joueur banni, statut de modération, transactions JPA et erreurs 422. |
| 12. Scalabilité et performances | ⚠️ cadre livré | Hikari borné, limites de champs, métriques HTTP et scénarios JMeter ; pas de cache ni de réplication dans le prototype. |
| 13. Observabilité et exploitation | ✅ | Actuator, Prometheus, Grafana, Alertmanager, dashboard, règles d’alerte et guide d’exploitation. |
| 14. Tests d’architecture | ✅ | Tests métier, service, API sécurisée, validation et intégration H2 exécutés dans le build Docker. |
| 15. Fiabilité et résilience | ⚠️ partielle | Gestion d’erreurs, healthchecks et redémarrage Compose ; pas encore de réplication, retry distribué ou reprise métier persistante. |
| 16. Hypothèses réalistes | ✅ | Hypothèses de trafic et limites dans [`PERFORMANCE.md`](PERFORMANCE.md). |
| 17. Livrables attendus | ✅ | Schéma de flux, choix justifiés, API, sécurité, performance, exploitation et statut dans `docs/`. |
| 18. Monitoring autonome | ✅ infrastructure | Prometheus, Grafana et Alertmanager sont séparés de l’application, utilisent le modèle pull et peuvent surveiller une autre cible en modifiant la configuration. Le récepteur de développement est neutre. |

## Choix concernant le monitoring autonome

Le monitoring n’est pas une fonctionnalité du domaine jeu. Il est donc déployé hors du conteneur applicatif : une panne de Grafana ou d’Alertmanager ne bloque pas les requêtes API, et Prometheus ne pousse aucune donnée vers l’application. Le scraping se fait sur le port Actuator dédié `8082`, tandis que l’API métier reste exposée sur le port hôte `8081`.

Cette version privilégie des composants standards et réutilisables plutôt qu’un second service Java qui ne ferait que relayer les mêmes métriques. Pour une plateforme de production, il faudra ajouter la haute disponibilité, la rétention, l’authentification réseau et un vrai récepteur d’alertes.
