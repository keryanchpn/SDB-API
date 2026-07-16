# Performance et tests de charge

## Hypothèses de démonstration

- 50 joueurs initiaux en mémoire ;
- 1 à 3 parties simulées toutes les 10 secondes ;
- connexions/déconnexions toutes les 15 secondes ;
- scraping Prometheus toutes les 15 secondes ;
- pool Hikari limité à 10 connexions en développement.

Ces valeurs permettent de visualiser les métriques, mais ne constituent pas un objectif de production.

## Scénarios à exécuter avec JMeter

1. `GET /api/v1/players` avec 10 utilisateurs concurrents.
2. `POST /api/v1/profiles` avec des noms valides et invalides.
3. `POST /api/v1/matchmaking/queue` en alternant les quatre modes.
4. `GET /api/v1/leaderboard?limit=10` pendant la simulation.
5. Mélange 80% lecture / 20% écriture pendant 5 minutes.

Chaque appel API doit fournir HTTP Basic avec un utilisateur de développement. Le résultat est observé dans Grafana via `http_server_requests_seconds_count`, `http_server_requests_seconds_bucket`, le CPU JVM, la mémoire et HikariCP.

## Critères de décision

Avant de choisir Redis, Kafka ou une extraction en microservice, mesurer :

- p95 et p99 de latence par endpoint ;
- taux d’erreur 4xx/5xx ;
- saturation Hikari (`pending`, `active`) ;
- CPU et heap JVM ;
- nombre de joueurs en file de matchmaking ;
- débit maximal stable et comportement après saturation.

Les seuils d’alerte de développement sont volontairement simples : p95 HTTP supérieur à 1 seconde pendant 10 minutes ou taux 5xx supérieur à 5% pendant 5 minutes.

## Optimisations déjà appliquées

- pool Hikari borné ;
- `open-in-view=false` ;
- index implicite sur l’identifiant JPA ;
- tags métriques bornés par mode/rang ;
- contrôles de taille des corps entrants ;
- compteur et gauge de file de matchmaking ;
- calcul du classement limité à 50 joueurs.

## Limite

Un benchmark réel doit être exécuté dans un environnement proche de la cible. Les valeurs produites par la simulation ne prouvent pas la capacité d’un futur backend distribué.
