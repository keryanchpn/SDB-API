# Contrat API v1

Base URL : `http://localhost:8081/api/v1` avec Docker Compose.

Toutes les routes d’écriture nécessitent une authentification HTTP Basic. Les erreurs suivent la forme :

```json
{
  "timestamp": "2026-07-16T12:00:00Z",
  "status": 400,
  "error": "Validation failed",
  "message": "Le nom est obligatoire",
  "path": "/api/v1/profiles"
}
```

## Profils

| Méthode | Route | Rôle |
|---|---|---|
| `POST` | `/profiles` | créer un profil |
| `GET` | `/profiles` | lister les profils |
| `GET` | `/profiles/{id}` | lire un profil |
| `PUT` | `/profiles/{id}` | modifier un profil |
| `DELETE` | `/profiles/{id}` | supprimer un profil |

Exemple :

```bash
curl -u "$APP_SECURITY_USER_USERNAME:$APP_SECURITY_USER_PASSWORD" \
  -H 'Content-Type: application/json' \
  -d '{"name":"NebulaPlayer"}' \
  http://localhost:8081/api/v1/profiles
```

## Joueurs et classement

- `GET /players`
- `GET /players/{username}`
- `POST /players` avec `{ "username": "ali", "subscription": "FREE" }` — le nom doit correspondre à l’utilisateur authentifié, sauf pour `ADMIN`
- `POST /players/{username}/presence` avec `{ "online": true }`
- `GET /leaderboard?limit=10`

## Matchmaking

- `POST /matchmaking/queue` avec `{ "username": "ShadowWolf0", "mode": "ranked" }`
- `DELETE /matchmaking/queue/{username}`
- `GET /matchmaking/queue/{mode}`

Les modes autorisés sont `ranked`, `casual`, `tournament` et `deathmatch`.

## Économie

- `GET /economy/{username}` — réservé au propriétaire authentifié ou à `ADMIN`
- `POST /economy/{username}/transactions` — réservé à `ADMIN` pour cette version

## Communauté et administration

- `GET /community/posts`
- `POST /community/posts` avec `{ "content": "..." }` — l’auteur est déduit de l’identité authentifiée
- `PATCH /admin/community/posts/{id}` — réservé à `ADMIN`
- `POST /admin/players/{username}/ban` — réservé à `ADMIN`
- `DELETE /admin/players/{username}/ban` — réservé à `ADMIN`

## Actuator

- `GET /actuator/health` est public pour les healthchecks.
- `GET /actuator/info` est public.
- `GET /actuator/prometheus` est destiné au réseau interne de supervision.
