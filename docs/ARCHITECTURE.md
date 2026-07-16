# Architecture cible — SDB API

## Positionnement

Le dépôt fournit un backend de démonstration pour une plateforme de jeu compétitif. La cible retenue est un **monolithe modulaire** : les domaines sont isolés par packages et contrats, mais déployés dans une seule application Spring Boot. Cette forme conserve une mise en production simple tout en préparant une extraction ultérieure en microservices.

La supervision est volontairement séparée de l’application métier : Prometheus collecte les métriques, Grafana les visualise et Alertmanager reçoit les alertes. Une panne de la supervision ne doit pas empêcher l’API de servir ses utilisateurs.

## Vue des flux

```text
Client / JMeter
      |
      v
Spring Boot conteneur :8080 (hôte :8081)
  |-- /api/v1/profiles       -> Profiles & Players
  |-- /api/v1/matchmaking    -> Matchmaking & Competition
  |-- /api/v1/leaderboard    -> Ranking & Progression
  |-- /api/v1/economy        -> Virtual Economy
  |-- /api/v1/community      -> Community / UGC
  |-- /api/v1/admin          -> Administration & Moderation
  |-- /actuator/prometheus  <---- Prometheus ---- Grafana
  |                              |
  +--> MySQL                  Alertmanager
```

## Modules et responsabilités

| Module | Responsabilité | État des données |
|---|---|---|
| `profil` | CRUD de profils, validation des noms | MySQL/JPA |
| `player` | Vue joueur, présence, statistiques de compétition | mémoire simulée dans cette version |
| `matchmaking` | File d’attente par mode et création de matchs | mémoire, événement interne |
| `leaderboard` | Classement ELO des joueurs | dérivé du pool simulé |
| `economy` | Portefeuille et transactions bornées | mémoire de démonstration |
| `community` | Publication et modération de contenu | mémoire de démonstration |
| `admin` | Actions d’administration et modération | mémoire de démonstration |
| `security` | Basic Auth configurable, rôles USER/ADMIN/MONITORING | configuration/environnement |
| `metrics` | Compteurs métier et exposition Micrometer | Prometheus |

Les modules en mémoire sont explicitement des doubles de domaine destinés aux tests de charge et à la démonstration. Ils ne prétendent pas remplacer une persistance distribuée de production.

Le CRUD des profils conserve encore ses packages historiques `controller`, `service`, `dao`, `dto` et `entity` afin de préserver la compatibilité du projet initial ; les nouveaux domaines suivent directement le découpage par package métier. Cette migration progressive évite un déplacement mécanique sans valeur fonctionnelle.

## Règles de dépendance

1. Les contrôleurs ne contiennent pas de logique métier.
2. Les services de domaine ne dépendent pas de HTTP.
3. Les DTO d’API ne sont pas réutilisés comme entités persistées.
4. Les événements internes découplent les effets secondaires locaux.
5. Toute donnée acceptée par l’API est validée côté serveur.
6. Les secrets viennent de l’environnement, jamais du code source.
7. Une ressource sensible est limitée à son propriétaire authentifié ou à `ADMIN`.

## Évolution vers des microservices

Les frontières `matchmaking`, `economy`, `community` et `admin` sont les candidats naturels à une extraction. L’extraction ne doit intervenir qu’après mesure de la charge et stabilisation des contrats `/api/v1`. Les événements internes pourront alors être remplacés par un broker sans modifier les contrôleurs.

## Limites assumées

- Le matchmaking et l’économie ne sont pas encore persistés : ils servent de simulateurs déterministes.
- Les événements restent intra-processus ; aucune garantie de livraison inter-service n’est revendiquée.
- Alertmanager est provisionné avec un récepteur neutre en développement ; la destination réelle est une décision d’exploitation.
