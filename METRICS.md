# Métriques disponibles — Fake Data Generator

## Parties (`game.*`)

| Métrique | Type | Tags | Description |
|---|---|---|---|
| `game_sessions_total` | Counter | — | Nombre total de parties jouées depuis le démarrage |
| `game_sessions_by_mode_total` | Counter | `mode` | Nombre de parties jouées par mode |
| `game_score_total` | Counter | `mode` | Score cumulé par mode de jeu |
| `game_duration_seconds` | Summary | `mode` | Durée des parties — expose `_count`, `_sum`, `_max` |

**Modes de jeu** : `ranked`, `casual`, `tournament`, `deathmatch`

**Durée** : entre 2 et 32 minutes par partie

---

## Joueurs — Global (`players.*`)

| Métrique | Type | Tags | Description | Fréquence |
|---|---|---|---|---|
| `players_online` | Gauge | — | Nombre de joueurs connectés en temps réel | toutes les 15s |
| `players_total` | Gauge | — | Taille du pool (50 joueurs fixes) | statique |
| `players_registrations_total` | Counter | — | Inscriptions simulées cumulées (+1 à +2 toutes les 30s) | toutes les 30s |
| `players_logins_total` | Counter | — | Connexions cumulées | toutes les 15s |
| `players_password_resets_total` | Counter | — | Resets de mot de passe cumulés (+1 à +3 toutes les 30s) | toutes les 30s |

---

## Classement et joueurs (`player.*`, `leaderboard.*`)

| Métrique | Type | Tags | Description |
|---|---|---|---|
Les métriques Prometheus n’utilisent pas de nom de joueur comme label : cela éviterait une cardinalité non bornée si le nombre de joueurs augmente. Les statistiques individuelles restent disponibles via `GET /api/v1/players/{username}` ; le dashboard expose le classement par rang.

**50 joueurs** nommés `ShadowWolf0`, `DarkHawk1`, etc.

---

## Leaderboard (`leaderboard.*`)

| Métrique | Type | Tags | Description |
|---|---|---|---|
| `leaderboard_elo` | Gauge | `rank` | ELO du joueur au rang donné, mis à jour en temps réel |

**Rangs disponibles** : `rank=1` à `rank=10`

---

## JVM & Spring Boot (automatiques via Micrometer)

| Métrique | Description |
|---|---|
| `jvm_memory_used_bytes` | Mémoire heap/non-heap utilisée |
| `jvm_gc_*` | Statistiques garbage collector |
| `jvm_threads_*` | Threads actifs, daemon, peak |
| `http_server_requests_*` | Latence, taux d'erreur, throughput par endpoint |
| `hikaricp_connections_*` | Pool BDD : actives, en attente, idle |
| `process_cpu_usage` | CPU de la JVM |

---

## Cadence de mise à jour

```
t=0s   → partie(s) simulée(s), ELO mis à jour, leaderboard change
t=10s  → nouvelle(s) partie(s)
t=15s  → connexions / déconnexions
t=20s  → nouvelle(s) partie(s)
t=30s  → resets mdp + inscriptions
...
```

---

## Consulter les métriques

```bash
# Toutes les métriques brutes
curl http://localhost:8082/actuator/prometheus

# Santé de l'app
curl http://localhost:8082/actuator/health
```
