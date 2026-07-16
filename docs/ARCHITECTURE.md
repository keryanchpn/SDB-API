# Architecture cible — SDB API

## 1. Rôle du backend

SDB API est le backend d’une plateforme de jeu compétitif. Il expose les contrats utilisés par l’interface, les scénarios JMeter et les outils d’exploitation. Son périmètre couvre :

- la gestion des profils et des joueurs ;
- la présence et les statistiques de compétition ;
- le matchmaking par mode de jeu ;
- le classement et la progression ;
- l’économie virtuelle ;
- le contenu communautaire et sa modération ;
- l’administration ;
- la collecte de métriques et le diagnostic.

Le dépôt est un prototype exécutable, pas un système distribué final. L’architecture distingue donc ce qui est réellement persistant de ce qui sert de simulation afin d’éviter de présenter une donnée de démonstration comme une garantie métier.

## 2. Choix de forme architecturale

La cible est un **monolithe modulaire** : les domaines sont isolés par packages, contrôleurs et services, mais déployés dans un seul processus Spring Boot.

Ce choix répond aux contraintes du projet :

| Priorité | Réponse architecturale |
|---|---|
| Lancer le projet simplement | Un seul artefact applicatif et une commande Compose. |
| Faire évoluer plusieurs domaines | Un package métier et un contrat API par domaine. |
| Tester les flux complets | Un contexte Spring, H2 pour les tests et des tests MockMvc. |
| Préparer la croissance | Des frontières explicites, des événements internes et une supervision séparée. |
| Limiter la complexité prématurée | Pas de réseau inter-service ni de broker tant que les volumes ne le justifient pas. |

L’architecture n’est donc pas un monolithe « en vrac » : l’isolation est logique aujourd’hui et pourra devenir processuelle plus tard.

## 3. Vue de contexte et déploiement

```text
                         navigateur / JMeter
                                  |
                127.0.0.1:8081   | HTTP + Basic Auth
                                  v
                    +---------------------------+
                    | SDB API - Spring Boot    |
                    | conteneur :8080          |
                    | modules métier           |
                    +-------------+-------------+
                                  |
                    +-------------+-------------+
                    | MySQL :3306             |
                    | profils persistés       |
                    +-------------------------+

  Spring Boot :8082 /actuator/prometheus
                  |
                  v
       +---------------------+       +------------------+
       | Prometheus :9090    | ----> | Alertmanager     |
       | scrape + règles     |       | :9093            |
       +----------+----------+       +------------------+
                  |
                  v
       +---------------------+
       | Grafana :3000       |
       | dashboards           |
       +---------------------+
```

Dans Compose, les services communiquent par leurs noms DNS (`mysql`, `app`, `prometheus`, `alertmanager`). Les ports API et Actuator sont liés à `localhost` sur la machine de développement ; Prometheus utilise le réseau Docker pour scraper `app:8082`.

## 4. Composants techniques

| Composant | Responsabilité | État / stockage |
|---|---|---|
| Spring Boot | API REST, règles métier, simulation et sécurité | conteneur non-root, Java 17 |
| MySQL | persistance transactionnelle des profils | volume `mysql_data` |
| Prometheus | collecte, historique des séries et évaluation des alertes | volume `prometheus_data` |
| Grafana | tableaux de bord et exploration | volume `grafana_data` |
| Alertmanager | regroupement et routage des alertes | volume `alertmanager_data`, récepteur neutre en dev |

La supervision est hors du processus métier. Un redémarrage de Grafana ne doit pas interrompre l’API ; inversement, l’application ne pousse pas de données vers Prometheus et n’est pas couplée à sa disponibilité.

## 5. Découpage par domaines

| Domaine / package | Endpoints principaux | Responsabilité | Données possédées |
|---|---|---|---|
| Profil (`controller`, `service`, `dao`, `entity`) | `/api/v1/profiles` | CRUD, validation des noms et mapping DTO/entity | MySQL/JPA |
| Player (`player`) | `/api/v1/players` | consultation, inscription, présence et statistiques | `PlayerPool` en mémoire |
| Matchmaking (`matchmaking`) | `/api/v1/matchmaking` | files par mode, constitution d’un match à deux joueurs | files en mémoire |
| Leaderboard (`leaderboard`) | `/api/v1/leaderboard` | tri ELO et limitation du résultat | dérivé du pool joueur |
| Economy (`economy`) | `/api/v1/economy` | portefeuille et crédits/débits contrôlés | map en mémoire |
| Community (`community`) | `/api/v1/community/posts` | création en attente et lecture des publications publiées | map en mémoire |
| Admin (`admin`) | `/api/v1/admin` | bannissement et modération | état en mémoire |
| Security (`securite`) | transversal | Basic Auth, rôles, 401/403 | configuration/environnement |
| Metrics (`metrics`, `fake`) | Actuator | compteurs métier, gauge de file et simulation | Micrometer puis Prometheus |

Le CRUD des profils conserve ses packages historiques pour préserver la compatibilité du projet initial. Les nouveaux domaines suivent le découpage métier ; ce déplacement progressif évite un renommage mécanique sans bénéfice fonctionnel.

## 6. Dépendances et règles de code

```text
HTTP request
     |
     v
Controller -> DTO + validation -> Service métier
                                      |
                         +------------+------------+
                         v                         v
                  Repository JPA             état simulé
                  (profil/MySQL)             (pools/maps)

MatchmakingService -- MatchCreatedEvent --> BusinessEventMetrics
GameSimulator ---------------------------> MeterRegistry
Prometheus ------------------------------> Actuator
```

Règles appliquées :

1. Les contrôleurs orchestrent HTTP et ne portent pas les règles métier.
2. Les services ne dépendent pas d’un objet HTTP spécifique.
3. Les DTO d’entrée/sortie ne sont pas utilisés comme entités JPA.
4. Les identifiants de ressource sont vérifiés côté serveur ; une action sensible est réservée au propriétaire ou à `ADMIN`.
5. Toute entrée externe est validée par Bean Validation avant traitement.
6. Les événements internes servent aux effets secondaires locaux, pas à promettre une livraison distribuée.
7. Les métriques n’utilisent pas de nom de joueur comme label Prometheus.
8. Les secrets viennent de `.env`/de l’environnement et non du code métier.

## 7. Flux fonctionnels importants

### 7.1 Création et modification d’un profil

1. Le client appelle `/api/v1/profiles` avec Basic Auth.
2. Spring valide le DTO (`name` obligatoire, longueur limitée).
3. `ProfilService` convertit le DTO en `Profil`.
4. `ProfilRepository` écrit dans MySQL dans une transaction.
5. La réponse reconvertit l’entité en DTO et ne révèle pas de détail Hibernate.

La modification suit le même chemin avec `PUT /api/v1/profiles/{id}`. Une absence en base devient une erreur 404 structurée.

### 7.2 Entrée dans le matchmaking

1. Le client fournit un joueur et un mode autorisé.
2. Le service vérifie que le joueur existe et n’est pas banni.
3. Le joueur est ajouté à la file du mode ; l’opération est synchronisée dans le processus.
4. Dès que deux joueurs sont disponibles, un `MatchView` est créé.
5. Le résultat est renvoyé au client et un `MatchCreatedEvent` met à jour les métriques.

Le match n’est pas enregistré dans MySQL dans cette version. Après redémarrage, les files et les matchs temporaires disparaissent.

### 7.3 Publication communautaire

1. Le client authentifié envoie le contenu.
2. L’auteur est pris dans l’identité Basic Auth, pas dans un champ fiable fourni par le client.
3. La publication est créée avec le statut `PENDING`.
4. Un administrateur la passe à `PUBLISHED` ou `REJECTED`.
5. Le endpoint public ne retourne que les publications `PUBLISHED`.

### 7.4 Supervision

1. Spring expose les métriques sur le port de management `8082`.
2. Prometheus découvre la cible depuis `monitoring/targets/*.yml` et la scrape toutes les 15 secondes.
3. Les règles détectent indisponibilité, erreurs 5xx et latence élevée.
4. Alertmanager reçoit les alertes ; en développement, le routage est neutre.
5. Grafana lit Prometheus et n’est pas appelé par l’application métier.

## 8. Données, cohérence et durée de vie

| Donnée | Source | Cohérence | Après redémarrage |
|---|---|---|---|
| Profil | MySQL/JPA | transactionnelle | conservée |
| Joueur simulé | constructeur de `PlayerPool` | cohérente dans un processus | régénéré |
| Match en file | `ConcurrentHashMap` + ensembles synchronisés | cohérente dans un processus | perdu |
| Match créé | `MatchView` + événement local | réponse immédiate, pas d’historique | perdu |
| Portefeuille | `ConcurrentHashMap` | opérations synchronisées | réinitialisé |
| Publication | `ConcurrentHashMap` | statut contrôlé côté service | perdu |
| Compteurs de supervision | Micrometer/Prometheus | séries temporelles | dépend du volume Prometheus |

Cette séparation est intentionnelle : MySQL représente le seul domaine réellement persistant, tandis que les autres modèles servent à tester les flux et la supervision sans prétendre être un ledger ou un historique de compétition.

## 9. Sécurité et frontières de confiance

- Les routes API sont protégées par HTTP Basic ; les mots de passe sont hachés avec BCrypt en mémoire.
- `USER` peut agir pour son propre joueur ; `ADMIN` peut administrer les autres joueurs et modérer le contenu.
- Les réponses d’authentification et d’autorisation sont structurées en 401/403.
- L’Actuator est séparé sur `8082` et lié à localhost en développement ; en production, il doit rester sur un réseau de supervision.
- Les valeurs de `.env` sont des secrets de développement uniquement ; OIDC/JWT, TLS, gestionnaire de secrets et audit persistent restent nécessaires en production.

## 10. Scalabilité et trajectoire d’évolution

### Ce qui scale correctement dans le prototype

- le trafic HTTP peut être réparti derrière un reverse proxy ;
- Prometheus et Grafana sont découplés du cycle de l’API ;
- les labels métriques restent bornés (`mode`, `rank`) ;
- le pool Hikari est limité et observable ;
- les contrats `/api/v1` fournissent une frontière stable.

### Ce qui ne scale pas encore

- les files de matchmaking sont locales à une instance ;
- les portefeuilles et publications ne sont pas persistés ;
- les événements ne sont ni rejouables ni distribués ;
- le classement repose sur un pool de 50 joueurs simulés.

### Ordre d’extraction recommandé

1. Persister les matchs et les états de file, puis mesurer la contention.
2. Introduire Redis pour une file partagée si plusieurs instances sont nécessaires.
3. Persister l’économie avec un ledger immuable et des transactions idempotentes.
4. Remplacer l’événement Spring par un broker seulement lorsqu’un consommateur indépendant est justifié.
5. Extraire matchmaking, economy ou community après mesure du débit, de la latence et des besoins de déploiement indépendants.

## 11. Limites assumées

- Le projet livre un prototype fonctionnel couvrant les domaines, pas une plateforme de production complète.
- Le matchmaking, l’économie, la communauté et l’administration restent en mémoire.
- Le monitoring est un plan autonome de composants standards, configurable par cibles ; ce n’est pas un service Java métier supplémentaire.
- Alertmanager évalue les alertes mais ne notifie personne avec le récepteur neutre de développement.
- Les paramètres MySQL, Basic Auth et `ddl-auto=update` doivent être durcis avant toute exposition réelle.
