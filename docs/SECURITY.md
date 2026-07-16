# Sécurité

## Niveau développement

- HTTP Basic est conservé pour les tests manuels et JMeter.
- Les comptes sont en mémoire et les mots de passe sont hachés avec BCrypt au démarrage.
- Les identifiants viennent de `APP_SECURITY_*` ; les valeurs du Compose sont uniquement des valeurs de développement.
- Les routes `/api/v1/admin/**` et les ajustements d’économie exigent le rôle `ADMIN`.
- Les routes d’écriture API ignorent CSRF car elles sont destinées à des clients API authentifiés ; la page HTML transmet explicitement ses identifiants.

## Actuator et monitoring

Les endpoints Actuator sont servis sur le port séparé `8082`. En développement, ce port est lié à `localhost` pour faciliter le diagnostic sans l’exposer sur toutes les interfaces. En production, il doit être accessible uniquement depuis le réseau de supervision, avec authentification ou mTLS.

## Menaces traitées

- injection de contenu : validation des DTO et taille maximale des champs ;
- abus d’administration : séparation de rôle et `@PreAuthorize` ;
- secrets accidentels : `.env` ignoré par Git et `.env.example` sans secret réel ;
- cardinalité métrique : aucun nouveau label basé sur le contenu utilisateur ;
- propriété des ressources : les actions d’écriture sensibles sont limitées au propriétaire authentifié ou à `ADMIN` ;
- exposition de données : les publications non modérées ne sont pas rendues publiques.

## Durcissement obligatoire avant production

1. Remplacer les comptes mémoire par OIDC/JWT ou une identité centralisée.
2. Utiliser un gestionnaire de secrets et supprimer les valeurs par défaut Compose.
3. Restreindre les ports MySQL, Actuator, Prometheus et Grafana au réseau privé.
4. Activer TLS partout où le trafic quitte le réseau de confiance.
5. Remplacer `ddl-auto=update` par des migrations versionnées.
6. Ajouter rate limiting, audit persistant et détection d’abus.
