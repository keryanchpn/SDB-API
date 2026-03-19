# Justification Architecturale — Microservice de Monitoring

## Pourquoi un microservice indépendant ?

L'observabilité ne doit pas être un composant embarqué dans l'application surveillée. Si le monitoring est couplé à l'app, une dégradation de l'app aveugle aussi le monitoring — exactement au moment où on en a le plus besoin.

En isolant Prometheus et Grafana dans leurs propres conteneurs, on garantit qu'**une panne de l'application n'entraîne pas une panne du système qui doit détecter cette panne**.

---

## Choix du modèle Pull (scraping)

Prometheus collecte les métriques en **allant chercher** l'app toutes les 15s sur `/actuator/prometheus`, plutôt que l'app pousse ses métriques vers Prometheus.

**Pourquoi c'est non-intrusif :**

- L'app ne connaît pas Prometheus. Elle expose un endpoint, c'est tout.
- Si Prometheus tombe, l'app continue de fonctionner sans être impactée.
- Si l'app est surchargée, Prometheus peut rater un scrape sans provoquer d'effet de bord.

**Comparaison avec le Push :**

> En Push, l'app envoie activement ses métriques. Si le collecteur est lent ou indisponible, l'app accumule des requêtes en attente → surcharge → effet cascade. Le Pull évite ce couplage.

---

## Isolation des responsabilités

| Composant    | Rôle                               | Ce qui se passe si il tombe                        |
| ------------ | ----------------------------------- | -------------------------------------------------- |
| Spring Boot  | Servir l'API                        | API indisponible, monitoring toujours actif        |
| Prometheus   | Collecter et stocker les métriques | Pas de nouvelles métriques, API toujours active   |
| Grafana      | Visualiser                          | Plus de dashboard, API et collecte toujours actifs |
| Alertmanager | Envoyer les alertes                 | Plus d'alertes, tout le reste fonctionne           |

Chaque composant peut tomber indépendamment sans propager sa défaillance.

---

## Indépendance vis-à-vis de l'application surveillée

Le microservice de monitoring est **générique**. Il surveille n'importe quelle app qui expose `/actuator/prometheus` ou un endpoint compatible Prometheus. Pour surveiller un nouveau service, on ajoute une target dans la config Prometheus :

```yaml
scrape_configs:
  - job_name: 'api-jeu'
    static_configs:
      - targets: ['spring-app:8080']
  - job_name: 'matchmaking-service'
    static_configs:
      - targets: ['matchmaking:8081']
```

Zéro modification de l'application surveillée.

---

## Résilience du microservice lui-même

- **Redémarrage automatique** : `restart: unless-stopped` dans Docker Compose
- **Persistance des données** : volume Docker dédié pour Prometheus → les métriques survivent à un redémarrage
- **Dashboards versionnés** : les fichiers JSON Grafana sont dans le repo Git → reconstruire l'environnement complet en une commande
- **Backoff naturel** : si une app surveillée est surchargée et répond lentement, Prometheus attend le timeout et passe au prochain cycle sans insister

---

## Intégration dans l'architecture globale

```
┌─────────────────────────────────────────────────────┐
│                  Application (métier)                │
│                                                      │
│   Spring Boot API  ──►  /actuator/prometheus         │
│         │                      ▲                     │
│       MySQL                    │ scrape toutes 15s   │
└────────────────────────────────┼─────────────────────┘
                                 │
┌────────────────────────────────┼─────────────────────┐
│          Microservice Monitoring (indépendant)        │
│                                │                     │
│   Prometheus ◄─────────────────┘                     │
│       │                                              │
│       ├──► Alertmanager ──► (mail / Slack)           │
│       │                                              │
│   Grafana ──► Dashboards                             │
│       │                                              │
│   Loki ◄── Promtail ◄── logs applicatifs             │
└──────────────────────────────────────────────────────┘
```

Les deux blocs communiquent par un seul flux unidirectionnel : **Prometheus scrape l'app**. L'app n'a aucune connaissance du bloc monitoring.

---

## Bénéfices synthétiques

| Critère                    | Bénéfice                                                                                                                                                                                                           |
| --------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Sécurité**        | L'application surveillée est une boîte noire : le microservice de monitoring consomme uniquement les routes qui lui sont exposées, sans accès aux internals ni au code source. Voir section dédiée ci-dessous. |
| **Fiabilité**        | Une panne du monitoring ne dégrade pas l'application surveillée                                                                                                                                                    |
| **Évolutivité**     | Ajouter un nouveau service à surveiller = 3 lignes de config                                                                                                                                                        |
| **Exploitation**      | Métriques, logs et alertes centralisés dans un seul outil (Grafana)                                                                                                                                                |
| **Réutilisabilité** | Le même microservice peut surveiller n'importe quelle app exposant des métriques Prometheus                                                                                                                        |

---

## Sécurisation de l'accès à l'endpoint de métriques

L'application surveillée étant une boîte noire exposée sur internet, l'accès à sa route `/actuator/prometheus` doit être sécurisé. Plusieurs mécanismes existent :

| Mécanisme                     | Principe                                                       | Limite                                         |
| ------------------------------ | -------------------------------------------------------------- | ---------------------------------------------- |
| **Token Bearer**         | Prometheus envoie un token à chaque scrape                    | Token partagé à gérer, révocation complexe |
| **IP Allowlist**         | L'app n'accepte que les requêtes venant de l'IP de Prometheus | Fragile si les IPs changent                    |
| **mTLS**                 | Authentification mutuelle par certificats                      | Infrastructure PKI nécessaire                 |
| **VPN / réseau privé** | Les deux composants sur un réseau isolé                      | Nécessite une infra réseau dédiée          |

**Choix retenu : mTLS**

Prometheus et l'app s'authentifient mutuellement par certificats. Ni token partagé, ni dépendance à une IP fixe. C'est le standard utilisé par Kubernetes pour sécuriser ses endpoints Prometheus internes.

```yaml
scrape_configs:
  - job_name: 'api-jeu'
    scheme: https
    tls_config:
      cert_file: /certs/prometheus.crt
      key_file: /certs/prometheus.key
      ca_file: /certs/ca.crt
    static_configs:
      - targets: ['app:8080']
```

L'app vérifie que le certificat de Prometheus est signé par l'autorité connue — toute autre requête est rejetée.
