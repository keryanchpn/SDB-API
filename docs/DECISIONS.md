# Décisions d’architecture

Ce document explique les choix qui structurent SDB API. Chaque décision indique le problème traité, la solution retenue, les alternatives écartées et la dette acceptée. Les décisions concernent le prototype livré ; une décision de production devra être réévaluée avec des mesures de charge et de sécurité réelles.

## Critères communs

Les choix sont évalués selon cinq critères :

1. **simplicité de lancement** : le projet doit rester utilisable localement par Compose ;
2. **clarté des responsabilités** : chaque domaine doit avoir un propriétaire identifiable ;
3. **cohérence métier** : les règles ne doivent pas être contournables par le client ;
4. **observabilité** : un incident doit être détectable et diagnostiquer sans modifier le code ;
5. **évolutivité mesurée** : une extraction ou une technologie supplémentaire doit répondre à une contrainte observée.

## ADR-001 — Choisir un monolithe modulaire

**Statut : accepté pour le prototype.**

### Contexte

Le système comporte plusieurs domaines, mais la majorité des données est encore simulée. Déployer immédiatement un service par domaine introduirait des appels réseau, des contrats inter-services, une gestion de configuration distribuée et plusieurs cycles de déploiement.

### Décision

Regrouper l’API dans une application Spring Boot, avec un package et un service par domaine. Les frontières sont explicites dans les contrôleurs, les services, les DTO et les événements internes.

### Pourquoi

- une seule commande suffit pour démarrer le système ;
- les tests peuvent couvrir un flux complet sans broker ni réseau ;
- les erreurs de conception sont visibles avant une extraction ;
- les modules peuvent être observés et refactorés indépendamment dans le même dépôt.

### Alternatives écartées

- **Microservices immédiats** : complexité d’exploitation disproportionnée par rapport aux volumes actuels.
- **Monolithe en couches sans domaines** : démarrage simple, mais responsabilités et dépendances difficiles à contrôler.
- **Fonctions serverless** : inadéquates pour un état de matchmaking et des simulations planifiées.

### Conséquences

L’isolation est logique, pas physique. Une fuite de dépendance entre modules reste possible et doit être contrôlée par revue et tests. L’extraction future devra commencer par un contrat stable et une stratégie de données, pas par un simple déplacement de packages.

## ADR-002 — Versionner le contrat HTTP

**Statut : accepté.**

### Contexte

Les clients de démonstration, l’interface HTML et les scénarios de charge ont besoin d’un contrat qui puisse évoluer sans rupture.

### Décision

Les nouveaux endpoints utilisent le préfixe `/api/v1`. L’ancienne route `/api/profils` reste un alias temporaire vers le CRUD de profils.

### Pourquoi

Le versionnement rend explicite une rupture éventuelle et permet de maintenir une période de migration. Il évite de faire dépendre les clients de la structure interne des packages.

### Alternatives écartées

- **Pas de version** : simple au début, risqué dès la première modification incompatible.
- **Version dans l’en-tête uniquement** : moins visible et plus difficile à tester avec curl/JMeter.
- **Nouvelle URL par fonctionnalité** : mélange versionnement et organisation fonctionnelle.

### Conséquences

Il faudra documenter la durée de vie de l’alias legacy et publier une nouvelle version si un contrat ne peut pas rester compatible. Les clients doivent utiliser `/api/v1/profiles`.

## ADR-003 — Valider les entrées et uniformiser les erreurs

**Statut : accepté.**

### Contexte

Une API de jeu reçoit des noms, modes, montants, statuts et contenus qui ne doivent pas être considérés comme fiables. Les erreurs Spring par défaut sont variables et difficiles à traiter côté client.

### Décision

- utiliser Bean Validation sur les DTO (`@NotBlank`, `@Size`, `@Pattern`, `@DecimalMin`) ;
- appliquer les règles métier dans les services ;
- transformer les erreurs en `ApiError` contenant timestamp, statut, type, message, chemin et violations ;
- distinguer les statuts 400, 401, 403, 404, 405, 422 et 500.

### Pourquoi

La validation de forme protège les limites du contrat ; la validation métier protège l’état du système. Les deux niveaux sont nécessaires : un montant bien formé peut quand même dépasser le solde, et un mode textuellement valide peut correspondre à une file interdite dans une future règle.

### Alternatives écartées

- **Faire confiance au frontend** : contournable par curl ou JMeter.
- **Retourner des exceptions brutes** : fuite d’implémentation et contrat instable.
- **Un seul statut 400 pour tout** : perte de précision pour le client et l’exploitation.

### Conséquences

Les nouveaux endpoints doivent réutiliser les DTO validés et ne pas reconstruire un format d’erreur local. Les erreurs inattendues restent volontairement génériques pour ne pas exposer la stack trace.

## ADR-004 — Utiliser Basic Auth configurable pour le prototype

**Statut : accepté pour le développement, à remplacer en production.**

### Contexte

Les appels manuels et JMeter ont besoin d’une authentification facilement reproductible. Le projet ne dispose pas encore d’un fournisseur d’identité.

### Décision

Utiliser HTTP Basic avec des comptes en mémoire, BCrypt au démarrage et trois rôles : `USER`, `ADMIN`, `MONITORING`. Les noms et mots de passe viennent de l’environnement ou du fichier `.env` local.

### Pourquoi

Basic est supporté nativement par curl, JMeter et Spring Security. Il permet de démontrer l’autorisation par rôle sans ajouter un serveur IAM dans le périmètre.

### Alternatives écartées pour cette étape

- **OIDC/JWT** : meilleur choix de production, mais nécessite un fournisseur d’identité, des tokens, des rotations et une configuration supplémentaire.
- **Session web** : inadaptée aux appels API et aux scénarios de charge sans état.
- **Identifiants en dur dans Java** : rejeté pour éviter une fuite dans le dépôt.

### Conséquences

Les secrets `change-me-*` sont uniquement des valeurs locales. Avant production, il faut OIDC/JWT, TLS, un gestionnaire de secrets, du rate limiting et un audit des actions administratives. Les ports de développement restent liés à localhost.

## ADR-005 — Séparer le port de management et utiliser le modèle pull

**Statut : accepté.**

### Contexte

Les métriques et healthchecks ne doivent pas être mélangés avec les routes métier. La supervision ne doit pas obliger l’application à connaître la disponibilité de Grafana ou Prometheus.

### Décision

Spring expose Actuator sur `8082`, tandis que l’API écoute `8080` dans le conteneur et `8081` sur l’hôte. Prometheus scrape `/actuator/prometheus` toutes les 15 secondes.

### Pourquoi

- le port métier peut rester derrière un reverse proxy ;
- le port de diagnostic est filtrable indépendamment ;
- le modèle pull permet à Prometheus de gérer la fréquence et les erreurs de collecte ;
- Grafana lit les séries sans dépendance directe de l’application.

### Alternatives écartées

- **Métriques poussées par l’application** : couplage avec le collecteur et gestion des échecs d’envoi.
- **Logs seuls** : moins adaptés aux alertes et aux agrégations temporelles.
- **Actuator sur le même port public** : surface d’exposition inutilement large.

### Conséquences

Prometheus doit avoir un accès réseau à `app:8082`. Les métriques utilisent uniquement des labels bornés comme `mode` et `rank`; les noms de joueurs restent des données API et ne deviennent pas des séries Prometheus.

## ADR-006 — Garder les données de simulation en mémoire

**Statut : accepté pour le prototype.**

### Contexte

Le cahier des charges demande des flux de jeu observables, mais ne nécessite pas encore un historique de matchs ou un ledger financier complet. La simulation doit être reproductible et simple à réinitialiser.

### Décision

- `PlayerPool` génère 50 joueurs au démarrage ;
- `GameSimulator` génère des parties et met à jour les statistiques ;
- le matchmaking, les portefeuilles, les publications et les bannissements utilisent des structures en mémoire ;
- seuls les profils utilisent MySQL/JPA dans cette version.

### Pourquoi

Cette séparation rend visible la frontière entre démonstration et persistance critique. Elle permet aussi de réinitialiser l’état de jeu en redémarrant l’API, sans supprimer les profils persistés.

### Alternatives écartées

- **Tout persister immédiatement** : modèle et migrations lourds avant d’avoir stabilisé les règles.
- **Tout garder en mémoire** : impossible de démontrer la persistance JPA demandée pour les profils.
- **Écrire directement dans Prometheus** : les métriques ne remplacent pas une base métier.

### Conséquences

Les matchs créés ne sont pas consultables après leur réponse et les portefeuilles sont réinitialisés au redémarrage. Une évolution sérieuse devra introduire des repositories, des identifiants idempotents, des migrations et une stratégie de concurrence.

## ADR-007 — Utiliser un événement interne pour les effets secondaires locaux

**Statut : accepté pour le prototype.**

### Contexte

La création d’un match doit alimenter les métriques sans faire dépendre directement le service de matchmaking de chaque futur consommateur.

### Décision

`MatchmakingService` publie `MatchCreatedEvent`. `BusinessEventMetrics` l’écoute et met à jour le compteur de matchs et la gauge de file.

### Pourquoi

Le service conserve une responsabilité métier simple : créer un match. Les effets secondaires locaux sont découplés et un nouveau consommateur pourra être ajouté sans modifier le contrôleur.

### Limite

`ApplicationEventPublisher` reste synchrone et intra-processus. Il n’y a ni stockage, ni retry, ni garantie de livraison après crash.

### Évolution

Lorsque les matchs seront persistés ou consommés par un autre service, remplacer l’événement local par un message avec identifiant, version, horodatage, clé d’idempotence et stratégie de reprise.

## ADR-008 — Protéger la propriété des ressources sensibles

**Statut : accepté.**

### Contexte

Un identifiant dans une URL ou un JSON ne prouve pas que l’utilisateur a le droit d’agir sur la ressource. Cela concerne notamment les portefeuilles, la présence et la file de matchmaking.

### Décision

Les actions sensibles sont limitées au propriétaire authentifié ou au rôle `ADMIN`. L’auteur d’une publication est déduit du principal Spring Security et non accepté comme identité fiable du client.

### Pourquoi

Cette règle empêche un utilisateur authentifié de modifier ou consulter arbitrairement l’état d’un autre joueur. Elle garde les endpoints de consultation générale, comme le leaderboard, séparés des opérations personnelles.

### Conséquences

Les clients doivent utiliser leur propre username pour créer un joueur, changer sa présence, rejoindre une file ou consulter son portefeuille. Les scripts d’administration utilisent le compte `ADMIN`.

## ADR-009 — Découvrir les cibles Prometheus par fichiers

**Statut : accepté.**

### Contexte

Le plan de supervision doit pouvoir observer une autre application sans modifier le code métier ni reconstruire toute la configuration principale.

### Décision

Prometheus charge les fichiers `monitoring/targets/*.yml`. La cible SDB actuelle est déclarée dans `spring-app.yml` et peut être complétée par d’autres cibles compatibles Prometheus.

### Pourquoi

Les cibles sont séparées des règles d’alerte et du code applicatif. Un déploiement peut ajouter ou retirer une cible avec un changement de configuration contrôlé.

### Alternatives écartées

- **Cible codée directement dans `prometheus.yml`** : fonctionnel, mais moins réutilisable.
- **Découverte cloud immédiate** : dépendante d’un fournisseur et inutile en local.
- **Service Java de collecte personnalisé** : duplication de fonctionnalités déjà robustes dans Prometheus.

### Conséquences

La supervision reste une infrastructure autonome et générique, mais elle ne fournit pas encore de haute disponibilité, de rétention longue durée ou d’interface d’onboarding multi-tenant.

## ADR-010 — Garder la persistance critique hors de la simulation

**Statut : accepté comme garde-fou de prototype.**

### Contexte

Un portefeuille ou un historique de compétition pourrait être interprété comme fiable alors qu’il n’est qu’un double de démonstration. Les règles de production ne sont pas encore définies.

### Décision

Documenter explicitement les données en mémoire, limiter l’économie à des opérations bornées et réserver MySQL aux profils jusqu’à la définition d’un modèle transactionnel complet.

### Pourquoi

Un faux ledger persistant serait plus dangereux qu’une fonctionnalité clairement temporaire. La transparence facilite la reprise du projet et évite une migration implicite de données de test.

### Prochaine décision nécessaire

Pour une vraie économie, choisir un ledger append-only, une devise et une précision, des clés d’idempotence, une politique de compensation, un audit et une stratégie de verrouillage avant d’exposer des transactions réelles.

## ADR-011 — Définir la frontière de production

**Statut : à traiter avant déploiement réel.**

Le Compose local fournit des valeurs pratiques pour démarrer, mais elles ne constituent pas une configuration sûre de production. Les travaux obligatoires sont :

- supprimer les mots de passe par défaut et utiliser un gestionnaire de secrets ;
- créer un utilisateur MySQL applicatif non-root ;
- remplacer `ddl-auto=update` par des migrations versionnées ;
- activer TLS et une identité OIDC/JWT ;
- restreindre Actuator, MySQL, Prometheus et Grafana au réseau privé ;
- remplacer le récepteur Alertmanager neutre par un webhook, email ou autre canal d’astreinte ;
- ajouter sauvegarde/restauration, réplication et tests de reprise.

Cette liste n’est pas un oubli de l’architecture locale : elle marque la limite entre un environnement pédagogique exécutable et une plateforme opérée.

## Synthèse des choix

```text
Simplicité locale       -> monolithe modulaire
Contrat évolutif        -> /api/v1
Entrées non fiables     -> validation + ApiError
Prototype authentifié   -> Basic configurable + rôles
Supervision découplée   -> Actuator + Prometheus pull
Données de démonstration-> mémoire explicitement documentée
Effets secondaires      -> événements internes
Évolution               -> extraction seulement après mesure
```
