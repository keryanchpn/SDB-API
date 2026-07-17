# Présentation complète de l’architecture et des décisions

> Ce document sert de support de présentation et de synthèse technique. Il distingue toujours le **prototype réellement livré** de la **cible de production** afin de ne pas présenter une simulation comme une garantie métier.

## Objectif de la présentation

Cette présentation explique les choix effectués **avant et pendant l’implémentation**. Elle ne cherche pas à détailler chaque classe Java, mais à montrer comment le backend a été découpé, comment les flux sont sécurisés et observés, et dans quelles conditions l’architecture pourrait évoluer.

La version complète correspond à environ 15 à 20 minutes. Pour une version courte de 10 à 15 minutes, il est possible de conserver les sections 1, 3, 5, 6, 13 et la conclusion.

## 1. Vision du projet

Nous concevons le backend d’une plateforme dédiée à un jeu vidéo compétitif en ligne. Le backend ne sert pas uniquement à répondre à des requêtes : il doit aussi **surveiller, analyser et piloter** l’activité de la plateforme.

Il doit gérer :

- les joueurs, leurs profils et leur présence ;
- le matchmaking et la création de parties ;
- les classements, l’ELO et la progression ;
- l’économie virtuelle et les portefeuilles ;
- le contenu communautaire créé par les utilisateurs ;
- l’administration, les bannissements et la modération ;
- la collecte de métriques, les alertes et le diagnostic technique.

Le projet ne vise pas l’implémentation exhaustive d’un jeu commercial. Il vise une architecture **réaliste, compréhensible, sécurisée et évolutive**, avec un prototype exécutable qui rend visibles les principaux flux métier et techniques.

## 2. Objectifs pédagogiques et techniques

Le projet doit montrer que nous savons :

- concevoir une architecture backend composée de plusieurs domaines ;
- découper le système selon des responsabilités métier cohérentes ;
- choisir des patterns adaptés au niveau de maturité du projet ;
- distinguer les données persistantes des données simulées ;
- anticiper la montée en charge et identifier les goulots d’étranglement ;
- contrôler la sécurité et la cohérence côté serveur ;
- rendre les flux observables et diagnostiquables ;
- tester les contrats, les règles métier et les flux critiques ;
- justifier les arbitrages entre coût, complexité, résilience et évolutivité ;
- présenter les limites actuelles et une trajectoire crédible vers la production.

## 3. Périmètre architectural global

### 3.1 Périmètre fonctionnel

Le backend est placé entre des clients ou outils de test et plusieurs briques techniques :

```text
Client web / curl / JMeter
            |
            v
       API REST sécurisée
            |
            +-- Profils et joueurs
            +-- Matchmaking et compétition
            +-- Classement et progression
            +-- Économie virtuelle
            +-- Communauté et modération
            +-- Administration
            |
            +-- Persistance MySQL pour les profils
            +-- Métriques Actuator / Micrometer
            +-- Événements métier vers Kafka (cible)
```

La supervision est volontairement extérieure au processus métier :

```text
Application surveillée(s)
          |
          | métriques, healthchecks, logs ou exporters
          v
Collecte autonome : Prometheus / adaptateurs
          |
          +--> règles et seuils --> Alertmanager
          |
          +--> séries et tableaux --> Grafana
          |
          +--> API de diagnostic pour l’exploitation
```

La communication événementielle suit une autre chaîne que la réponse HTTP :

```text
Service métier
      |
      v
Transaction MySQL + outbox transactionnelle
      |
      v
Kafka : événements durables et rejouables
      |
      +--> consommateur classement
      +--> consommateur audit
      +--> consommateur analytics
      +--> consommateur notifications
```

### 3.2 Contraintes temps réel et différé

| Type de traitement | Exemples | Choix du prototype |
|---|---|---|
| Quasi temps réel | rejoindre une file, créer un match, vérifier un bannissement | traitement synchrone dans l’instance Spring Boot |
| Lecture rapide | leaderboard, présence, statistiques | calcul en mémoire ou lecture ciblée |
| Persistant | profils et données qui doivent survivre au redémarrage | MySQL/JPA |
| Différé | alertes, historique de métriques, diagnostic | Prometheus, Alertmanager et Grafana hors application |
| Futur distribué | événements métier, recalculs, traitements lourds | Kafka pour les événements ; workers pour les traitements après mesure du besoin |

Cette distinction évite de traiter tous les flux comme s’ils avaient les mêmes exigences de latence, de cohérence ou de durabilité.

## 4. Contraintes et hypothèses

Avant de choisir une technologie, nous avons retenu les contraintes suivantes :

1. Le projet doit rester facile à lancer localement avec Docker Compose.
2. Chaque domaine doit avoir une responsabilité et un propriétaire identifiables.
3. Les règles importantes doivent être contrôlées par le serveur et non par le client.
4. La supervision ne doit jamais rendre l’application métier dépendante d’un dashboard ou d’un collecteur.
5. Les données simulées doivent être explicitement présentées comme temporaires.
6. Une technologie distribuée ne doit être ajoutée qu’en réponse à une mesure ou à une exigence réelle.
7. La solution doit pouvoir être testée avec curl, JMeter, MockMvc et des tests d’intégration.

### 4.1 Hypothèses de démonstration

Les valeurs suivantes servent à rendre le prototype observable ; elles ne constituent pas des objectifs de production :

- 50 joueurs générés en mémoire au démarrage ;
- une à trois parties simulées toutes les 10 secondes ;
- des changements de présence toutes les 15 secondes ;
- un scraping Prometheus toutes les 15 secondes ;
- un pool Hikari limité à 10 connexions dans l’environnement de développement ;
- un scénario JMeter pouvant mélanger environ 80 % de lectures et 20 % d’écritures.

Ces hypothèses sont volontairement explicites : elles permettront de remplacer les suppositions par des mesures lorsque la cible de charge sera connue.

## 5. Le choix principal : un monolithe modulaire

Nous avons choisi un **monolithe modulaire** : une seule application Spring Boot est déployée, mais elle est organisée en modules métier clairement séparés.

```text
                         navigateur / JMeter
                                  |
                    HTTP + Basic Auth, API :8081
                                  v
                    +---------------------------+
                    | SDB API - Spring Boot    |
                    | modules métier           |
                    +------+------+------+------+
                           |      |      |
                           |      |      +--> Actuator :8082
                           |      |                 |
                           |      |                 v
                           |      |          Prometheus / Grafana
                           |      |
                           |      +--> état simulé en mémoire
                           |
                           +--> outbox -> Kafka (cible événements)
                           |
                           +--> MySQL :3306 pour les profils
```

### 5.1 Pourquoi ce choix ?

Le monolithe modulaire répond à plusieurs priorités :

| Priorité | Réponse architecturale |
|---|---|
| Démarrer simplement | un seul artefact Spring Boot et une commande Compose |
| Tester les flux complets | un même contexte applicatif, H2 pour les tests et MockMvc |
| Garder des responsabilités claires | un package, un contrôleur et un service par domaine |
| Préparer l’évolution | frontières explicites, DTO, événements internes et données possédées |
| Découpler les événements | Kafka cible pour plusieurs consommateurs, la reprise et le rejeu |
| Limiter le coût opérationnel | Kafka n’est ajouté que pour les flux qui justifient sa durabilité et son débit |
| Observer sans coupler | port Actuator séparé et supervision hors application |

Ce n’est donc pas un monolithe non structuré. L’isolation est logique aujourd’hui et pourra devenir physique plus tard si les mesures justifient une extraction.

### 5.2 Pourquoi ne pas commencer directement par des microservices ?

Des microservices nécessiteraient immédiatement :

- plusieurs déploiements et plusieurs configurations ;
- des communications réseau et des contrats inter-services ;
- une gestion distribuée des erreurs et des timeouts ;
- une stratégie de découverte, de sécurité et de déploiement ;
- une supervision plus complexe ;
- des problèmes de cohérence entre bases et services.

Pour un prototype dont plusieurs domaines sont encore simulés en mémoire, cette complexité ne produirait pas encore assez de valeur. Nous préférons stabiliser les frontières, les règles et les contrats avant d’extraire un service.

## 6. Découpage par domaines et approche DDD

Le découpage suit les responsabilités métier plutôt que les seules technologies. Chaque domaine doit posséder ses règles et son modèle interne.

| Domaine | Responsabilité | Données principales dans le prototype |
|---|---|---|
| Identité et accès | authentifier, identifier et attribuer les rôles | comptes configurés par l’environnement |
| Joueurs et profils | gérer les profils, la présence et les statistiques | profils en MySQL ; joueurs simulés en mémoire |
| Matchmaking et compétition | gérer les files, les modes et la création de matchs | files locales et `MatchView` en mémoire |
| Classement et progression | calculer l’ELO, trier et limiter le classement | données dérivées du pool joueur |
| Économie virtuelle | contrôler les portefeuilles, crédits et débits | map en mémoire dans le prototype |
| Contenu communautaire / UGC | créer, publier ou rejeter des contenus | publications en mémoire avec statut |
| Administration et modération | bannir, modérer et gérer les opérations sensibles | état en mémoire |
| Observabilité | collecter, agréger, alerter et diagnostiquer | Actuator, Micrometer, Prometheus, Grafana |

Le domaine Sécurité est transversal au code, mais il correspond bien à la responsabilité Identité & Accès du modèle architectural. Le domaine Observabilité reste hors du processus métier pour préserver son indépendance.

### 6.1 Propriété des données

Chaque domaine doit être le propriétaire de ses règles et de son état. Un autre domaine ne doit pas modifier directement ses structures internes.

Par exemple :

- le matchmaking demande au domaine joueur si un joueur existe et s’il peut rejoindre une file ;
- le leaderboard lit une vue ou un résultat calculé, mais ne modifie pas le portefeuille ;
- l’administration déclenche un bannissement via le service prévu, au lieu de modifier une map directement ;
- les métriques réagissent à un événement métier, mais ne deviennent pas la source de vérité du match.

Cette règle simplifie une future extraction en service, car la frontière métier existe avant la frontière réseau.

## 7. Organisation du code et dépendances

```text
Requête HTTP
    |
    v
Controller -> DTO + validation -> Service métier
                                      |
                         +------------+------------+
                         v                         v
                  Repository JPA             état simulé
                  (profil / MySQL)           (pools / maps)

MatchmakingService -- MatchCreatedEvent --> BusinessEventMetrics
GameSimulator ---------------------------> MeterRegistry
Prometheus ------------------------------> Actuator
Service métier -- outbox transactionnelle --> Kafka (cible)
Kafka (cible) -----------------------------> consommateurs indépendants
```

Les règles de dépendance sont les suivantes :

1. Les contrôleurs orchestrent HTTP et ne portent pas les règles métier.
2. Les services ne dépendent pas d’un objet HTTP spécifique.
3. Les DTO d’entrée et de sortie ne sont pas utilisés comme entités JPA.
4. Les entrées externes sont validées par Bean Validation puis par les services métier.
5. Les identifiants de ressource sont vérifiés côté serveur.
6. Les événements internes servent aux effets secondaires locaux ; ils ne promettent pas une livraison distribuée.
7. Les métriques n’utilisent jamais de nom de joueur ou de texte utilisateur comme label.
8. Les secrets proviennent de l’environnement et non du code métier.
9. Les modules ne doivent pas contourner le service propriétaire d’une donnée.

Le CRUD des profils conserve ses packages historiques pour préserver la compatibilité du projet initial ; les nouveaux domaines suivent le découpage métier.

## 8. Organisation de l’API

L’API est REST et versionnée sous `/api/v1` :

```text
/api/v1/profiles
/api/v1/players
/api/v1/matchmaking
/api/v1/leaderboard
/api/v1/economy
/api/v1/community/posts
/api/v1/admin
```

L’ancienne route `/api/profils` peut rester un alias temporaire de compatibilité, mais les nouveaux clients doivent utiliser `/api/v1`.

### 8.1 Principes du contrat

- Les noms, modes, montants, statuts et contenus sont validés côté serveur.
- Un nom est obligatoire et limité en longueur.
- Un mode de jeu doit appartenir à l’énumération autorisée.
- Un montant doit être positif et compatible avec le solde.
- Un statut de modération doit être connu.
- L’identité de l’auteur d’une publication vient du principal authentifié, pas d’un champ fiable envoyé par le client.
- Un utilisateur ne peut pas agir sur les ressources d’un autre joueur sans autorisation.

### 8.2 Format d’erreur commun

Les erreurs sont transformées en un format `ApiError` commun contenant notamment :

- la date et l’heure ;
- le statut HTTP ;
- un type d’erreur ;
- un message compréhensible ;
- le chemin de la requête ;
- les violations de validation lorsque cela est pertinent.

Les erreurs attendues sont distinguées des erreurs inattendues : 400 pour une requête invalide, 401/403 pour la sécurité, 404 pour une ressource absente, 422 pour une règle métier non respectée et 500 pour une erreur non exposée au client.

## 9. Gestion des données

Nous séparons les données réellement persistantes des données de simulation.

| Donnée | Source | Stratégie de lecture/écriture | Durée de vie |
|---|---|---|---|
| Profil | MySQL/JPA | CRUD transactionnel ; lecture par identifiant | conservée après redémarrage |
| Joueur simulé | `PlayerPool` | génération et lecture en mémoire | régénérée au démarrage |
| File de matchmaking | structures concurrentes | ajout/retrait synchronisé par mode | perdue au redémarrage |
| Match créé | `MatchView` + événement local | création immédiate, pas d’historique | perdue au redémarrage |
| Portefeuille | map en mémoire | crédit/débit contrôlé par le service | réinitialisée |
| Publication | map en mémoire | création `PENDING`, transition contrôlée | perdue au redémarrage |
| Métriques | Micrometer/Prometheus | exposition en pull et stockage temporel | dépend de la rétention |
| Événements métier | Kafka dans la cible | topics append-only, rétention et rejeu | dépend de la rétention et de la réplication |

### 9.1 Pourquoi ne pas tout persister ?

Le projet doit d’abord démontrer les flux métier et la supervision. Il serait prématuré de créer immédiatement un modèle complet pour les matchs, les transactions financières et les publications.

Cette limite est volontaire : les données simulées seront perdues au redémarrage et ne doivent pas être présentées comme un historique fiable.

### 9.2 Données critiques et cible de production

L’économie virtuelle est une donnée sensible. Dans une vraie plateforme, un portefeuille ne devrait pas être une simple valeur remplaçable en mémoire. Il faudrait :

- un ledger de transactions immuable ;
- des identifiants de transaction et des clés d’idempotence ;
- des opérations atomiques et transactionnelles ;
- une protection contre les doubles débits et les courses concurrentes ;
- un audit des opérations administratives ;
- une stratégie de sauvegarde et de restauration.

Le prototype garde donc l’économie en mémoire, mais annonce explicitement cette dette au lieu de la cacher.

## 10. Flux fonctionnels principaux

### 10.1 Création ou modification d’un profil

1. Le client appelle `/api/v1/profiles` avec Basic Auth.
2. Spring valide le DTO : nom obligatoire et longueur limitée.
3. `ProfilService` convertit le DTO en entité.
4. `ProfilRepository` écrit dans MySQL dans une transaction.
5. La réponse reconvertit l’entité en DTO et ne révèle pas de détail Hibernate.
6. Une absence en base devient une erreur 404 structurée.

### 10.2 Entrée dans le matchmaking

1. Le client fournit un joueur et un mode autorisé.
2. Le service vérifie que le joueur existe et n’est pas banni.
3. Le joueur est ajouté à la file correspondante.
4. Lorsque deux joueurs sont disponibles, un match est créé.
5. Un `MatchCreatedEvent` met à jour les métriques métier.
6. La réponse est renvoyée immédiatement au client.

Le traitement est synchrone et local à l’instance. Cela suffit pour le prototype et reste simple à tester.

### 10.3 Opération d’économie

Dans la version de démonstration, le service vérifie le propriétaire, le montant et le solde avant de mettre à jour la map en mémoire.

Dans la cible de production, le débit devrait être une transaction atomique :

```text
Requête de débit
      |
      v
Authentification + propriété
      |
      v
Validation du montant et de l’idempotence
      |
      v
Transaction ledger + nouveau solde
      |
      +--> événement d’audit
      +--> réponse confirmée
```

Il ne faut jamais répondre « débit accepté » avant que la source de vérité ait confirmé l’écriture.

### 10.4 Publication communautaire

1. Le client authentifié envoie le contenu.
2. L’auteur est déduit de l’identité Basic Auth.
3. La publication est créée en statut `PENDING`.
4. Un administrateur la passe à `PUBLISHED` ou `REJECTED`.
5. Le endpoint public ne retourne que les publications publiées.

Ce flux permet de séparer création, décision de modération et exposition publique.

## 11. Événements et communication interne avec Kafka

Les événements métier servent à découpler les effets secondaires et à permettre à plusieurs consommateurs de réagir au même changement d’état.

### 11.1 Situation actuelle du prototype

Dans le prototype, `ApplicationEventPublisher` est synchrone et intra-processus :

```text
MatchmakingService
        |
        | MatchCreatedEvent
        v
BusinessEventMetrics
        |
        +--> compteur de matchs
        +--> métriques par mode
        +--> gauge de file
```

Cette solution est suffisante pour une seule instance. Elle ne fournit cependant ni stockage d’événements, ni reprise après crash, ni consommation par un autre processus.

### 11.2 Architecture cible Kafka

Kafka est ajouté comme **bus d’événements métier**, et non comme remplacement de MySQL, de la file de matchmaking ou de Prometheus.

```text
Service métier
      |
      +--> écriture de l’état dans MySQL
      +--> écriture de l’événement dans l’outbox
                    |
                    v
             Publisher Kafka
                    |
                    v
              Topic Kafka
          +---------+----------+
          v                    v
   Consumer group A      Consumer group B
   classement/audit      analytics/notifications
```

L’outbox transactionnelle évite le cas où MySQL confirme une modification alors que la publication Kafka échoue. L’application écrit l’état métier et l’événement dans la même transaction ; un publisher séparé publie ensuite l’événement et marque l’outbox comme traitée.

### 11.3 Topics et clés de partition

Les topics proposés sont des exemples de cible, à créer seulement avec des consommateurs identifiés :

| Topic | Clé de partition | Consommateurs possibles | Donnée métier |
|---|---|---|---|
| `game.match.created` | `matchId` | classement, analytics, audit | match créé |
| `player.banned` | `playerId` | sécurité, audit, notifications | joueur banni |
| `wallet.transaction.created` | `walletId` | audit, analytics, relevé | crédit ou débit confirmé |
| `community.post.moderated` | `postId` | publication, analytics, notifications | statut de modération |
| `player.presence.changed` | `playerId` | présence, analytics | changement de présence |

La clé permet de conserver l’ordre des événements d’un même agrégat dans une partition. Il ne faut pas supposer un ordre global entre toutes les partitions.

### 11.4 Contrat d’un événement

Chaque événement Kafka doit avoir une enveloppe stable :

```json
{
  "eventId": "uuid",
  "eventType": "game.match.created",
  "schemaVersion": 1,
  "occurredAt": "2026-07-17T12:00:00Z",
  "aggregateId": "match-123",
  "correlationId": "request-456",
  "payload": {}
}
```

Le contrat doit être versionné. Les consommateurs doivent accepter les évolutions compatibles et refuser explicitement les versions qu’ils ne savent pas traiter.

### 11.5 Livraison, idempotence et erreurs

La stratégie de base est **au moins une livraison** : un événement peut être relu après un timeout ou un redémarrage. Les consommateurs doivent donc être idempotents grâce à `eventId`, une table de déduplication ou une opération métier naturellement répétable.

Chaque consumer group doit prévoir :

- des retries avec délai progressif ;
- un dead-letter topic pour les événements non traitables ;
- des métriques de lag et de taux d’échec ;
- une procédure de rejeu contrôlé ;
- une gestion des événements hors ordre lorsque plusieurs partitions sont utilisées.

Les transactions et l’Exactly Once Semantics de Spring Kafka peuvent sécuriser certains flux Kafka `read -> process -> write`, mais elles ne rendent pas automatiquement une transaction MySQL, Kafka et service externe atomique. L’outbox, l’idempotence et l’audit restent nécessaires.

### 11.6 Ce que Kafka ne doit pas faire dans cette architecture

- Kafka ne remplace pas MySQL comme source de vérité des profils ou des portefeuilles.
- Kafka ne doit pas être utilisé comme une simple file de matchmaking synchrone.
- Kafka ne remplace pas Prometheus pour les métriques techniques et les alertes.
- Une requête HTTP ne doit pas attendre inutilement un consommateur Kafka non critique.
- Un événement `wallet.transaction.created` ne doit être publié qu’après confirmation de la transaction métier.

Kafka est donc utilisé pour propager les faits métier, pas pour masquer l’absence de modèle transactionnel.

## 12. Sécurité backend

### 12.1 Authentification et rôles

Pour le prototype, nous utilisons HTTP Basic avec des comptes configurables par l’environnement et des mots de passe hachés avec BCrypt.

Les rôles sont :

- `USER` : utilisateur standard ;
- `ADMIN` : administration, bannissement, économie sensible et modération ;
- `MONITORING` : accès prévu pour les opérations de supervision.

Basic Auth est adapté à curl, JMeter et Spring Security. En production, elle devra être remplacée par OIDC ou JWT avec TLS et gestionnaire de secrets.

### 12.2 Autorisation par rôle et par contexte

Le rôle ne suffit pas toujours. Une action doit également respecter le contexte de propriété :

- un utilisateur peut agir sur son propre profil, joueur ou portefeuille ;
- un administrateur peut agir sur les ressources des autres joueurs ;
- les opérations de modération sont réservées à l’administration ;
- un identifiant dans une URL ne constitue jamais une preuve de propriété.

### 12.3 Abus et comportements à risque

Le prototype couvre la validation, les rôles, le bannissement et la modération. Pour la production, il faut ajouter :

- du rate limiting par utilisateur, adresse ou clé de client ;
- une protection contre le brute force et les essais de connexion répétés ;
- des limites de taille et de fréquence sur les contenus ;
- un audit persistant des actions administratives et financières ;
- une détection d’anomalies sur les crédits, débits et comportements de jeu ;
- des règles anti-triche et une séparation entre données de confiance et données déclarées par le client.

## 13. Monitoring autonome et indépendant

Cette partie répond à l’exigence la plus importante du cahier des charges : la surveillance doit être une brique réutilisable et ne doit jamais devenir une dépendance de l’application surveillée.

### 13.1 Principe d’indépendance

Le monitoring est déployé hors du conteneur métier. Il doit pouvoir surveiller :

- l’API du jeu ;
- une autre API backend ;
- un service externe ;
- un job ou un worker ;
- une file ou une base de données ;
- plusieurs applications en même temps.

Une panne, une surcharge ou un déploiement raté du monitoring ne doit pas empêcher l’application surveillée de traiter ses requêtes. L’application ne doit pas appeler Grafana ou Alertmanager pour répondre à une requête métier.

### 13.2 Architecture de la brique de monitoring

```text
                 +------------------------------+
                 | Applications surveillées     |
                 | jeu / API / job / service     |
                 +---------------+--------------+
                                 |
             +-------------------+-------------------+
             |                                       |
       Actuator / exporter                  healthcheck / adapter
       format Prometheus                    pour systèmes externes
             |                                       |
             +-------------------+-------------------+
                                 v
                 +------------------------------+
                 | Collecte autonome            |
                 | Prometheus / agents          |
                 +------+---------------+-------+
                        |               |
                        v               v
              règles + seuils       stockage temporel
                        |               |
                        v               v
                 Alertmanager       Grafana / API
                        |
                        v
               équipe d’exploitation
```

Dans le prototype, cette brique est composée de composants standards indépendants : Actuator/Micrometer côté application, Prometheus pour la collecte, Alertmanager pour les alertes et Grafana pour les tableaux de bord. Nous ne créons pas un second service Java qui ne ferait que relayer les mêmes métriques ; cette décision réduit la duplication et le coût opérationnel.

### 13.3 Flux et protocoles

Pour l’application Spring Boot actuelle :

1. l’API métier écoute sur le port `8080` dans le conteneur et est publiée sur `8081` en développement ;
2. Actuator expose les métriques sur le port de management `8082` ;
3. Prometheus effectue un scrape HTTP en lecture seule toutes les 15 secondes ;
4. les cibles sont découvertes par les fichiers `monitoring/targets/*.yml` ;
5. Prometheus évalue les règles d’alerte ;
6. Alertmanager regroupe et route les alertes ;
7. Grafana lit les séries Prometheus et affiche les tableaux de bord.

Pour une application qui ne parle pas Prometheus, un exporter ou un adaptateur peut traduire ses métriques. Le contrat d’observation doit rester extérieur au code métier autant que possible.

### 13.4 Responsabilités

La brique de monitoring doit assurer :

- la collecte de latence, taux d’erreur, volume, disponibilité, état des files et ressources ;
- la conservation de séries temporelles ;
- le calcul de seuils et le déclenchement d’alertes ;
- l’exposition d’une API de diagnostic ;
- des tableaux de bord pour l’exploitation ;
- la recherche de la cause d’un incident à partir des métriques et logs ;
- la possibilité d’ajouter une cible sans modifier l’application surveillée.

Les métriques principales du prototype sont :

- nombre de parties ;
- parties par mode ;
- joueurs en ligne ;
- taille des files de matchmaking ;
- latence HTTP et percentiles ;
- taux d’erreurs 4xx/5xx ;
- mémoire et CPU de la JVM ;
- état du pool de connexions MySQL ;
- disponibilité du broker Kafka ;
- lag des consumer groups ;
- débit des producteurs et consommateurs ;
- erreurs de publication, retries et dead-letter topics.

Les noms de joueurs, publications et contenus libres ne doivent jamais être utilisés comme labels Prometheus : cela provoquerait une cardinalité excessive.

### 13.5 Seuils et alertes

Les seuils de démonstration sont volontairement simples :

- p95 HTTP supérieur à une seconde pendant 10 minutes ;
- taux de réponses 5xx supérieur à 5 % pendant 5 minutes ;
- cible Actuator indisponible ;
- saturation ou attente du pool de connexions ;
- file de matchmaking anormalement longue.

Un seuil ne remplace pas un diagnostic : chaque alerte doit être reliée à un tableau de bord, à une procédure et à un propriétaire.

### 13.6 Non-intrusion et protection de l’application surveillée

Le collecteur ne doit pas surcharger les cibles. Il doit utiliser :

- des timeouts courts et bornés ;
- une fréquence de collecte configurable ;
- une limitation du nombre de requêtes ;
- du backoff en cas d’échec répété ;
- un circuit breaker ou une désactivation temporaire d’une cible défaillante ;
- un cache pour les informations qui ne nécessitent pas une lecture permanente ;
- des endpoints de métriques séparés des opérations métier.

La collecte doit rester en lecture seule. Prometheus ne pousse aucune donnée vers l’application et l’application n’attend pas la disponibilité du monitoring pour répondre.

### 13.7 Résilience de la supervision

| Panne | Effet attendu sur l’application métier | Réponse du monitoring |
|---|---|---|
| Grafana indisponible | aucune interruption des requêtes | redémarrage ou remplacement du dashboard |
| Alertmanager indisponible | l’API continue à fonctionner | stockage/reprise des alertes selon la cible de production |
| Prometheus indisponible | l’application continue, perte temporaire de collecte | redémarrage, rétention et réplication à prévoir |
| Actuator indisponible | les routes métier restent indépendantes si le port est séparé | alerte de cible indisponible |
| application surveillée lente | pas de file d’attente infinie côté application | timeout, backoff et circuit breaker |
| surcharge du collecteur | aucune surcharge volontaire des cibles | limitation, sharding ou réplication |
| Kafka indisponible | les requêtes critiques restent découplées si l’événement est asynchrone | retry, outbox persistante et alerte de lag |
| consumer Kafka bloqué | l’application productrice continue selon sa politique de saturation | pause, retry, dead-letter topic et reprise contrôlée |

En développement, Docker Compose fournit déjà `restart: unless-stopped` et les healthchecks de base. En production, il faudra ajouter réplication Kafka, rétention adaptée, sauvegarde, authentification réseau, chiffrement, surveillance du consumer lag et un vrai récepteur d’alertes.

### 13.8 Pourquoi une infrastructure standard plutôt qu’un microservice Java ?

Un microservice personnalisé peut être pertinent s’il doit agréger des sources hétérogènes, gérer un onboarding multi-tenant ou appliquer une logique métier de supervision spécifique. Dans notre prototype, Prometheus, Grafana et Alertmanager fournissent déjà la collecte, l’historique, les alertes et les dashboards.

La décision est donc de satisfaire le besoin de **monitoring autonome** avec une infrastructure indépendante et générique. L’extraction d’un service personnalisé sera réévaluée si les besoins dépassent les capacités des composants standards.

## 14. Cohérence et intégrité métier

Les règles doivent rester non contournables même si le client est compromis.

### Règles déjà appliquées dans le prototype

- validation de forme sur les DTO ;
- validation métier dans les services ;
- contrôle de joueur existant et de joueur banni ;
- contrôle des modes autorisés ;
- contrôle du propriétaire ou du rôle administrateur ;
- contrôle des montants et des soldes ;
- transitions de modération contrôlées ;
- transactions JPA pour les profils ;
- erreurs métier uniformisées en 422 lorsque nécessaire.

### Règles à renforcer pour la production

- transactions atomiques pour l’économie ;
- verrouillage ou contrôle optimiste en cas d’écriture concurrente ;
- idempotence des opérations de débit et de création de match ;
- contraintes et migrations de schéma ;
- outbox transactionnelle pour publier un événement Kafka après une écriture ;
- audit des changements d’état sensibles ;
- prévention des doubles soumissions et des replays.

## 15. Scalabilité et performances

### 15.1 Points critiques identifiés

- files de matchmaking locales à l’instance ;
- contention possible lors des entrées et sorties simultanées ;
- calcul du classement sur le pool de joueurs ;
- accès MySQL et saturation du pool Hikari ;
- cardinalité et volume des métriques ;
- coût des écritures et opérations financières si elles deviennent persistantes ;
- débit Kafka, taille des topics et retard des consumer groups ;
- coût des retries et des événements bloqués en dead-letter topic.

### 15.2 Scénarios de charge

Les scénarios JMeter à exécuter sont :

1. `GET /api/v1/players` avec plusieurs utilisateurs concurrents ;
2. `POST /api/v1/profiles` avec des noms valides et invalides ;
3. `POST /api/v1/matchmaking/queue` en alternant les modes ;
4. `GET /api/v1/leaderboard?limit=10` pendant la simulation ;
5. un mélange lecture/écriture pendant plusieurs minutes.

Les mesures importantes sont :

- p95 et p99 par endpoint ;
- taux d’erreurs 4xx/5xx ;
- débit maximal stable ;
- CPU et heap JVM ;
- connexions actives et en attente dans Hikari ;
- taille des files de matchmaking ;
- comportement après saturation ;
- coût du scraping et de la génération de métriques.

### 15.3 Stratégies d’évolution

- utiliser un cache pour les lectures réellement répétitives ;
- partager les files avec Redis si plusieurs instances sont nécessaires ;
- répartir le trafic HTTP derrière un reverse proxy ;
- limiter et partitionner les calculs de classement ;
- persister l’économie avec un modèle transactionnel ;
- distribuer les événements métier avec Kafka lorsque plusieurs consommateurs, le rejeu ou la montée en charge le justifient ;
- partitionner les topics par agrégat et surveiller le consumer lag ;
- extraire un domaine si son débit, son cycle de déploiement ou sa résilience l’exige.

Nous n’extrayons pas les microservices uniquement parce que cela semble moderne : nous le faisons lorsque les mesures montrent un besoin indépendant.

## 16. Tests d’architecture

Le plan de tests doit couvrir plus que le démarrage de l’application.

| Niveau | Objectif | Exemple |
|---|---|---|
| Unitaire | vérifier une règle isolée | ELO, validation d’un mode, contrôle de solde |
| Domaine/service | vérifier les transitions métier | joueur banni, matchmaking, modération |
| Contrat API | vérifier statuts et format de réponse | `ApiError`, 400/401/403/404/422 |
| Sécurité | vérifier rôles et propriété | USER contre ADMIN, ressource d’un autre joueur |
| Intégration | vérifier le flux complet | Spring + H2 + MockMvc |
| Événement | vérifier les effets secondaires | `MatchCreatedEvent` et métriques |
| Kafka | vérifier sérialisation, publication et consommation | topic `game.match.created` et consumer group de test |
| Outbox | vérifier la cohérence MySQL/Kafka | événement publié après commit, rejeu sans doublon |
| Consommateur | vérifier la reprise et l’idempotence | retry, dead-letter topic, redémarrage et offsets |
| Non-régression | protéger les contrats existants | alias legacy et endpoints `/api/v1` |
| Charge | mesurer la saturation | JMeter, p95/p99, Hikari, JVM |
| Résilience | vérifier le comportement lors d’une panne | MySQL, monitoring, cible lente ou indisponible |

Les tests doivent également vérifier que les métriques restent à cardinalité bornée et qu’une panne du monitoring ne bloque pas une requête métier.

## 17. Fiabilité, résilience et exploitation

### 17.1 Gestion des erreurs

Un gestionnaire global transforme les erreurs attendues en réponses stables. Les erreurs inattendues sont journalisées côté serveur, mais le détail de la stack trace n’est pas renvoyé au client.

### 17.2 Healthchecks et démarrage

MySQL doit être sain avant le démarrage de l’application. Les services Compose disposent de redémarrages automatiques de développement. Les vérifications principales sont :

```text
GET http://localhost:8082/actuator/health
GET http://localhost:8082/actuator/prometheus
GET http://localhost:9090/-/ready
GET http://localhost:9093/-/ready
```

### 17.3 Reprise et continuité

Pour la production, il faut définir :

- les objectifs RTO et RPO ;
- les sauvegardes et tests de restauration MySQL ;
- la rétention et la sauvegarde des données de monitoring ;
- la réplication des composants critiques ;
- les procédures de rollback et de migration ;
- la reprise des événements non traités ;
- la gestion des opérations partiellement effectuées.

Pour Kafka, l’exploitation doit également définir la rétention par topic, le nombre de partitions, la réplication, les règles de compatibilité de schéma, les droits producteurs/consommateurs et la procédure de rejeu. Un seul broker local sert au développement ; il ne constitue pas une haute disponibilité.

Le prototype ne fournit pas encore une reprise métier persistante pour les files, les matchs, les portefeuilles ou les publications. Cette limite est une décision annoncée, pas un comportement caché.

## 18. Décisions importantes résumées

| Décision | Justification |
|---|---|
| Monolithe modulaire | simplicité de déploiement et frontières préparées pour évoluer |
| Découpage par domaines | responsabilités et données plus faciles à comprendre |
| API `/api/v1` | évolution du contrat sans casser immédiatement les clients |
| Validation serveur | le client ne doit jamais être considéré comme fiable |
| Erreurs `ApiError` | traitement uniforme par les clients et l’exploitation |
| MySQL pour les profils | première donnée réellement persistante |
| Données simulées en mémoire | démonstration rapide des flux, avec limite explicitement annoncée |
| Événements internes | solution actuelle simple pour les effets secondaires locaux |
| Kafka ciblé | événements durables, plusieurs consommateurs et possibilité de rejeu |
| Outbox transactionnelle | éviter la divergence entre MySQL et Kafka |
| Kafka hors matchmaking synchrone | conserver une réponse rapide et un état de file maîtrisé |
| Actuator sur port séparé | isolation entre API métier et diagnostic |
| Prometheus en pull | supervision indépendante et non intrusive |
| Cibles Prometheus par fichiers | ajout d’autres applications sans modifier leur code |
| Basic Auth configurable | simplicité pour curl, JMeter et Spring Security |
| Contrôle propriétaire/admin | protection contre les accès arbitraires aux ressources |
| Pas de microservices immédiats | éviter une complexité distribuée sans mesure de charge |

## 19. Trajectoire d’évolution

L’évolution prévue est progressive :

1. mesurer les flux actuels avec JMeter et les métriques p95/p99 ;
2. persister les matchs et les portefeuilles critiques ;
3. introduire des transactions idempotentes et un audit financier ;
4. partager les files avec Redis si plusieurs instances sont nécessaires ;
5. introduire Kafka pour `match.created`, puis ajouter d’autres topics seulement avec des consommateurs identifiés ;
6. mettre en place l’outbox, l’idempotence, les retries et les dead-letter topics ;
7. renforcer le monitoring avec réplication, rétention, consumer lag et authentification réseau ;
8. remplacer Basic Auth par OIDC/JWT et activer TLS ;
9. extraire le matchmaking, l’économie ou la communauté uniquement si les mesures le justifient ;
10. mettre en place sauvegardes, reprise après incident et haute disponibilité ;
11. réévaluer les frontières après chaque extraction au lieu de distribuer tout le système d’un coup.

## 20. Livrables et limites

Les livrables attendus sont :

- un schéma d’architecture global ;
- une vue de contexte et de déploiement ;
- un découpage des domaines et responsabilités ;
- une description des contrats API ;
- un diagramme de flux et un diagramme de séquence pour les cas critiques ;
- un diagramme de publication et de consommation Kafka ;
- la liste des topics, clés de partition, consumer groups et règles de rétention ;
- un diagramme de composants du monitoring autonome ;
- la justification des choix techniques et des alternatives écartées ;
- les règles de sécurité, cohérence et propriété ;
- les métriques, seuils, dashboards et procédures d’exploitation ;
- un plan de tests et de charge ;
- une liste claire des limites du prototype et de la trajectoire de production ;
- une présentation orale de type comité technique.

### Limites assumées

- l’architecture actuelle n’est pas encore distribuée ;
- Kafka est décrit comme une cible d’intégration et n’est pas encore exécuté dans le prototype actuel ;
- le matchmaking, l’économie, la communauté et l’administration restent en mémoire ;
- le monitoring est autonome grâce à des composants standards, mais n’a pas encore de haute disponibilité complète ;
- Alertmanager utilise un récepteur neutre en développement ;
- les paramètres de développement, notamment les comptes par défaut et `ddl-auto=update`, doivent être durcis avant production ;
- les hypothèses de charge ne remplacent pas un benchmark dans un environnement cible ;
- l’absence de persistance des données simulées interdit de les considérer comme une preuve historique ou financière.

## 21. Conclusion à dire à l’oral

> Notre architecture privilégie d’abord la clarté, la simplicité et la possibilité d’évoluer.
>
> Nous avons choisi un monolithe modulaire parce qu’il correspond à la taille et au niveau de maturité actuels du projet. Les domaines sont séparés, les données ont une durée de vie explicitement documentée, l’API est versionnée, les règles sont contrôlées par le serveur et les erreurs sont uniformisées.
>
> La supervision est indépendante de l’application métier. Prometheus collecte les métriques en pull, Grafana les rend lisibles et Alertmanager déclenche les alertes. Cette brique peut surveiller plusieurs applications sans bloquer celle qu’elle observe.
>
> Le prototype ne cache pas ses limites : les files, les matchs, l’économie et les publications ne sont pas encore persistants, et Kafka est encore une cible d’intégration. Si les mesures montrent une croissance réelle, nous pourrons partager les files avec Redis, publier les événements métier dans Kafka avec une outbox, renforcer la persistance transactionnelle, remplacer Basic Auth par OIDC/JWT et extraire certains domaines.
>
> La solution permet donc de livrer rapidement un backend cohérent tout en conservant une trajectoire claire vers une architecture distribuée, résiliente et exploitable.

## Questions probables

### Pourquoi ne pas avoir choisi directement les microservices ?

Parce qu’ils ajoutent immédiatement de la complexité réseau, opérationnelle et transactionnelle. Nous voulons d’abord mesurer les besoins et stabiliser les contrats avant de distribuer les composants.

### Pourquoi ajouter Kafka si l’application reste un monolithe ?

Kafka permet de découpler les événements métier sans imposer immédiatement un service par domaine. Le monolithe peut publier `game.match.created`, tandis que le classement, l’audit ou l’analytics le consomment indépendamment. Kafka sera introduit progressivement, avec une outbox et des consommateurs idempotents, uniquement si le rejeu, le débit ou le nombre de consommateurs le justifie.

### Kafka remplace-t-il la base de données ou le matchmaking ?

Non. MySQL reste la source de vérité des données persistantes. Le matchmaking doit conserver un état de file maîtrisé et une réponse synchrone ; Kafka reçoit les événements produits par ce traitement. Prometheus reste dédié aux métriques techniques et aux alertes.

### Que se passe-t-il si le nombre de joueurs augmente ?

Nous mesurons d’abord les percentiles, la saturation de la JVM et du pool SQL, le débit et la taille des files. Ensuite, nous pouvons partager les files avec Redis, répartir le trafic, persister les domaines critiques et extraire les composants qui doivent scaler indépendamment.

### Pourquoi certaines données sont-elles en mémoire ?

Parce qu’il s’agit d’un prototype. Les données simulées servent à démontrer les flux et les métriques, mais elles sont clairement identifiées comme non persistantes. L’économie réelle nécessiterait un ledger transactionnel et un audit.

### Comment garantissez-vous qu’un client ne triche pas ?

Le client n’est jamais une source de vérité. Le serveur valide les modes, montants, statuts, propriétaires et rôles. En production, il faudrait compléter cela par rate limiting, audit, détection d’anomalies et mécanismes anti-triche.

### Pourquoi séparer Prometheus et Grafana de l’API ?

Pour qu’une panne de la supervision ne bloque pas l’application de jeu. L’application expose ses métriques, mais elle ne dépend pas de Grafana ou d’Alertmanager pour traiter une requête.

### Le monitoring est-il vraiment générique ?

Oui au niveau de l’architecture : les cibles sont configurables par fichiers et peuvent être des APIs, jobs ou services différents. Une application qui n’expose pas Prometheus peut être observée via un exporter ou un adaptateur. Le monitoring utilise des timeouts, du backoff et une limitation de fréquence pour rester non intrusif.

### Que se passe-t-il si Prometheus tombe ?

L’API continue à fonctionner. La collecte est interrompue temporairement et une alerte de disponibilité doit être déclenchée depuis une supervision externe ou un mécanisme redondant. En production, il faut ajouter réplication, rétention et sauvegarde.

### Que se passe-t-il si Kafka tombe ?

Les événements sont conservés dans l’outbox et peuvent être republiés lorsque Kafka revient. Les opérations synchrones critiques ne doivent pas attendre un consommateur non critique. Le système doit surveiller le lag, appliquer des retries et isoler les événements impossibles dans un dead-letter topic.

### Quelle est la principale limite actuelle ?

Le système n’est pas encore distribué et plusieurs états métier sont locaux à l’instance. C’est une limite annoncée et documentée, avec une trajectoire d’évolution mesurable, pas une fonctionnalité cachée.

## Documents de référence du dépôt

- [`ARCHITECTURE.md`](ARCHITECTURE.md) : vue détaillée des composants et des flux ;
- [`DECISIONS.md`](DECISIONS.md) : décisions, alternatives et conséquences ;
- [`API.md`](API.md) : contrats HTTP et exemples ;
- [`SECURITY.md`](SECURITY.md) : menaces et durcissement ;
- [`PERFORMANCE.md`](PERFORMANCE.md) : hypothèses et scénarios de charge ;
- [`OPERATIONS.md`](OPERATIONS.md) : démarrage, vérifications et passage en production ;
- [`TRACEABILITY.md`](TRACEABILITY.md) : couverture du cahier des charges.
