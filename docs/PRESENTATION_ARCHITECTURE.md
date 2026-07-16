# Présentation de l’architecture et des décisions

## Objectif de la présentation

Cette présentation explique les choix **avant l’implémentation**. L’objectif n’est pas de détailler le code, mais de montrer comment nous avons réfléchi à la structure du backend.

Durée conseillée : 10 à 15 minutes.

## 1. Le besoin

> Nous devons concevoir le backend d’une plateforme de jeu compétitif en ligne.

Le backend doit gérer :

- les joueurs et leurs profils ;
- le matchmaking ;
- les classements et la progression ;
- l’économie virtuelle ;
- le contenu communautaire ;
- l’administration et la modération ;
- la supervision technique de la plateforme.

Le système doit être simple à lancer, compréhensible, sécurisé et capable d’évoluer.

## 2. Les contraintes identifiées

Avant de choisir une technologie, nous avons retenu quatre contraintes :

1. Le projet doit rester facilement testable et lançable localement.
2. Chaque domaine métier doit avoir une responsabilité claire.
3. Les règles importantes doivent être contrôlées par le serveur.
4. La supervision ne doit pas dégrader l’application surveillée.

Nous avons aussi voulu éviter de créer une architecture distribuée trop complexe avant d’avoir des mesures de charge réelles.

## 3. Le choix principal : un monolithe modulaire

> Nous avons choisi un monolithe modulaire.

Cela signifie qu’il n’y a qu’une seule application Spring Boot à déployer, mais qu’elle est organisée en plusieurs modules métier séparés.

```text
Client / JMeter
       |
       v
API Spring Boot
       |
       +-- Joueurs et profils
       +-- Matchmaking
       +-- Classement
       +-- Économie
       +-- Communauté
       +-- Administration
       |
       +-- MySQL pour les profils
       |
       +-- Actuator -> Prometheus -> Grafana / Alertmanager
```

### Pourquoi ne pas commencer par des microservices ?

Les microservices nécessiteraient immédiatement :

- plusieurs déploiements ;
- des communications réseau ;
- des contrats entre services ;
- une supervision plus complexe ;
- une gestion distribuée des erreurs.

Pour un prototype, cette complexité n’apporte pas encore assez de valeur. Le monolithe modulaire permet de commencer simplement tout en gardant des frontières qui pourront devenir des services indépendants plus tard.

## 4. Les modules métier

Chaque module possède une responsabilité précise :

| Module | Rôle |
|---|---|
| Joueurs / profils | Gérer l’identité fonctionnelle, la présence et les statistiques. |
| Matchmaking | Placer les joueurs dans une file et créer un match. |
| Classement | Calculer le classement à partir de l’ELO et des résultats. |
| Économie | Gérer les portefeuilles et contrôler les crédits/débits. |
| Communauté | Créer, publier ou rejeter des contenus. |
| Administration | Bannir les joueurs et modérer les publications. |
| Sécurité | Authentifier les utilisateurs et vérifier leurs rôles. |
| Observabilité | Exposer les métriques et surveiller la santé du système. |

Cette séparation évite d’avoir un seul service contenant toute la logique du projet.

## 5. L’organisation de l’API

L’API sera REST et versionnée avec `/api/v1`.

```text
/api/v1/players
/api/v1/matchmaking
/api/v1/leaderboard
/api/v1/economy
/api/v1/community
/api/v1/admin
```

Le versionnement permet de faire évoluer le contrat sans casser immédiatement les clients existants.

Les données reçues sont validées côté serveur :

- un nom est obligatoire et limité en longueur ;
- un mode de jeu doit être autorisé ;
- un montant doit être positif ;
- un statut de modération doit être connu ;
- un utilisateur ne peut pas modifier les ressources d’un autre joueur.

Les erreurs utilisent un format commun afin que les clients puissent les traiter facilement.

## 6. Le choix de stockage

Nous séparons les données réellement persistantes des données simulées.

- Les profils seront stockés dans MySQL avec JPA.
- Les joueurs de démonstration seront générés en mémoire.
- Les files de matchmaking seront d’abord locales à l’application.
- Les portefeuilles et les publications seront simulés en mémoire dans le prototype.
- Les métriques seront conservées par Prometheus.

### Pourquoi ce choix ?

Le projet doit d’abord démontrer les flux métier et la supervision. Il serait prématuré de créer immédiatement un modèle complet pour les matchs, les transactions financières et les publications.

Cette limite est volontaire et doit être annoncée clairement : les données simulées seront perdues au redémarrage de l’application.

## 7. Le fonctionnement du matchmaking

Lorsqu’un joueur rejoint une file :

1. le serveur vérifie que le joueur existe ;
2. il vérifie que le joueur n’est pas banni ;
3. il vérifie que le mode est valide ;
4. il ajoute le joueur à la file correspondante ;
5. lorsque deux joueurs sont disponibles, il crée un match.

La création du match produit aussi un événement interne pour mettre à jour les métriques.

### Pourquoi un traitement synchrone au départ ?

Le traitement synchrone est suffisant pour une seule instance et il est facile à tester. Si plusieurs instances sont nécessaires, nous pourrons utiliser Redis pour partager les files et un broker pour distribuer les événements.

## 8. La sécurité

Pour le prototype, nous utiliserons HTTP Basic avec des comptes configurables par l’environnement.

Les rôles sont :

- `USER` : utilisateur standard ;
- `ADMIN` : administration et modération ;
- `MONITORING` : supervision.

Un utilisateur pourra agir sur ses propres ressources. Un administrateur pourra agir sur les ressources des autres joueurs.

### Pourquoi Basic Auth ?

Basic Auth est simple à utiliser avec curl, JMeter et Spring Security. Il permet de démontrer les règles d’autorisation sans ajouter immédiatement un serveur d’identité.

En production, il faudra le remplacer par OIDC ou JWT, avec TLS et un gestionnaire de secrets.

## 9. La supervision

La supervision sera séparée de l’application métier :

```text
Application
    |
    v
Actuator / Prometheus
    |
    +-- Grafana       -> visualisation
    +-- Alertmanager  -> alertes
```

Prometheus viendra lire les métriques de l’application. L’application n’aura pas besoin d’appeler Grafana ou Alertmanager.

Les métriques principales seront :

- nombre de parties ;
- parties par mode ;
- joueurs en ligne ;
- taille des files de matchmaking ;
- latence HTTP ;
- taux d’erreurs 5xx ;
- mémoire et CPU de la JVM ;
- état du pool de connexions MySQL.

Les noms de joueurs ne seront pas utilisés comme labels Prometheus afin d’éviter une cardinalité excessive.

## 10. Les décisions importantes résumées

| Décision | Justification simple |
|---|---|
| Monolithe modulaire | Simple à déployer, mais organisé pour évoluer. |
| API `/api/v1` | Permet de faire évoluer le contrat. |
| Validation serveur | Le client ne doit jamais être considéré comme fiable. |
| MySQL pour les profils | Les profils sont les premières données persistantes. |
| Données simulées en mémoire | Permet de tester rapidement les flux du jeu. |
| Événements internes | Découple les effets secondaires locaux. |
| Prometheus en pull | La supervision reste indépendante de l’application. |
| Basic Auth configurable | Suffisant pour le prototype et JMeter. |
| Contrôle propriétaire/admin | Empêche l’accès arbitraire aux ressources sensibles. |

## 11. Comment l’architecture évoluera

Nous n’extrairons pas les microservices uniquement parce que cela semble moderne. Nous le ferons si les mesures montrent un besoin réel.

L’évolution probable serait :

1. persister les matchs et les portefeuilles ;
2. utiliser Redis pour un matchmaking partagé ;
3. introduire un broker pour les événements distribués ;
4. extraire le matchmaking ou l’économie ;
5. remplacer Basic Auth par OIDC/JWT ;
6. ajouter la haute disponibilité, les sauvegardes et la reprise après incident.

## 12. Conclusion à dire à l’oral

> Notre architecture privilégie d’abord la clarté, la simplicité et la possibilité d’évoluer.
>
> Nous avons choisi un monolithe modulaire parce qu’il correspond à la taille actuelle du projet. Les domaines sont séparés, l’API est versionnée, les accès sont sécurisés et la supervision est indépendante.
>
> Cette solution permet de livrer rapidement un prototype cohérent, tout en conservant une trajectoire claire vers une architecture distribuée si la charge et les besoins métier le justifient.

## Questions probables

### Pourquoi ne pas avoir choisi directement les microservices ?

Parce que les microservices ajoutent de la complexité réseau et opérationnelle. Nous voulons d’abord mesurer les besoins avant de distribuer les composants.

### Que se passe-t-il si le nombre de joueurs augmente ?

Nous persistons les données critiques, partageons les files avec Redis et extrayons les domaines qui ont besoin de scaler indépendamment.

### Pourquoi certaines données sont-elles en mémoire ?

Parce qu’il s’agit d’un prototype. Les données simulées servent à démontrer les flux et les métriques, mais sont clairement identifiées comme non persistantes.

### Pourquoi séparer Prometheus et Grafana de l’API ?

Pour qu’une panne de la supervision ne bloque pas l’application de jeu et pour pouvoir surveiller d’autres applications avec la même infrastructure.

### Quelle est la principale limite actuelle ?

Le système n’est pas encore distribué : le matchmaking, l’économie et les publications sont locales à l’instance de l’application. C’est une évolution prévue, pas une fonctionnalité cachée.
