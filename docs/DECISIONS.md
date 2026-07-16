# Décisions d’architecture

## ADR-001 — Monolithe modulaire

**Décision.** Regrouper les domaines dans une application Spring Boot, avec un package par domaine et des interfaces de service stables.

**Justification.** Le projet doit rester lançable par une seule commande et testable localement. Des microservices séparés dès maintenant ajouteraient réseau, déploiement, contrats et observabilité sans fournir de valeur mesurable pour les quelques domaines simulés.

**Conséquence.** L’isolation est logique et non processuelle. Les packages et événements rendent une extraction ultérieure possible.

## ADR-002 — API versionnée

**Décision.** Les nouveaux endpoints sont exposés sous `/api/v1`. L’ancien endpoint `/api/profils` reste un alias temporaire de compatibilité.

**Justification.** Le versionnement évite de casser les clients lors de l’évolution du contrat.

L’alias `/api/profils` est conservé uniquement pour les clients historiques ; toute nouvelle intégration doit utiliser `/api/v1/profiles`.

## ADR-003 — Validation et erreurs uniformes

**Décision.** Les requêtes utilisent Bean Validation et les erreurs sont converties en un format `ApiError` unique.

**Justification.** Les règles métier doivent être appliquées côté serveur et les clients doivent pouvoir traiter les erreurs sans dépendre des pages d’erreur Spring par défaut.

## ADR-004 — Sécurité par configuration

**Décision.** Conserver HTTP Basic pour le prototype, mais injecter les identifiants depuis l’environnement et distinguer les rôles `USER`, `ADMIN` et `MONITORING`.

**Justification.** Basic est suffisant pour des appels JMeter et un environnement de démonstration. Une identité externe/OIDC est la cible de production.

## ADR-005 — Observabilité pull

**Décision.** L’application expose `/actuator/prometheus`; Prometheus scrape l’application toutes les 15 secondes.

**Justification.** Le modèle pull isole l’application de la disponibilité du collecteur. Les métriques métier ont des labels bornés (`mode`, `rank`) pour éviter une cardinalité incontrôlée ; les identifiants de joueurs restent dans l’API, pas dans les labels Prometheus.

## ADR-006 — Données simulées explicitement identifiées

**Décision.** Les joueurs, matchs, portefeuilles et contenus de démonstration restent en mémoire et sont annoncés comme tels dans l’API et la documentation.

**Justification.** Cela permet de générer une charge reproductible sans confondre les données de test avec le modèle persistant réel. Une prochaine étape pourra introduire des repositories dédiés.
