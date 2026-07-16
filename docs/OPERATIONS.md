# Exploitation

## Démarrage local recommandé

Copier `.env.example` vers `.env`, renseigner les secrets puis lancer :

```bash
docker compose up --build
```

En développement, les ports hôte sont liés à `localhost` :

- API : `8081`
- Actuator : `8082` (à réserver au réseau de supervision en production)
- Prometheus : `9090`
- Grafana : `3000`
- Alertmanager : `9093`

Arrêt sans supprimer les volumes :

```bash
docker compose down
```

La suppression des volumes (`docker compose down -v`) efface les données MySQL, Prometheus et Grafana.

## Vérifications

```bash
curl http://localhost:8082/actuator/health
curl http://localhost:8082/actuator/prometheus
curl http://localhost:9090/-/ready
curl http://localhost:9093/-/ready
```

## Principes d’exploitation

- Les images et les volumes sont séparés par responsabilité.
- MySQL est attendu `healthy` avant le démarrage de l’application.
- Prometheus utilise des règles d’alerte pour la disponibilité, les erreurs HTTP et la latence.
- En développement, Alertmanager évalue les alertes mais les envoie vers un récepteur neutre ; aucune notification externe n’est activée par défaut.
- Les secrets sont fournis par l’environnement ou un gestionnaire de secrets en production.
- Les métriques doivent rester à cardinalité bornée ; ne pas ajouter de label basé sur un texte utilisateur.

## Passage en production

Avant une mise en production, remplacer HTTP Basic par OIDC, restreindre l’accès Actuator au réseau de supervision, configurer un vrai récepteur Alertmanager, désactiver `ddl-auto=update`, utiliser des images signées et fournir une stratégie de sauvegarde/restauration MySQL.
