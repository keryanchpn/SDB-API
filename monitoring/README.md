# Plan de supervision

Prometheus charge les cibles depuis `targets/*.yml` grâce à la découverte de fichiers. Le fichier `spring-app.yml` surveille l’Actuator de l’application actuelle, mais il peut être remplacé ou complété pour observer d’autres applications exposant le format Prometheus.

Cette séparation permet de changer une cible sans modifier l’application surveillée. En production, le répertoire doit être alimenté par un déploiement contrôlé et les cibles doivent être limitées au réseau de confiance.
