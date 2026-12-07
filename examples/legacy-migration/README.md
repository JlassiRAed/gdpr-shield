# Exemple : migration de données existantes

Des e-mails enregistrés en clair sont chiffrés par lots, puis relus pour vérification. La progression est enregistrée : une migration interrompue reprend où elle s'était arrêtée.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/legacy-migration/docker-compose.yml up -d
mvn -f examples/legacy-migration/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker : `mvn -f examples/legacy-migration/pom.xml test`

## Résultat attendu

```text
Before:    MigrationReport[scanned=2, pending=2, migrated=0, failed=[], dryRun=true]
Migration: MigrationReport[scanned=2, pending=2, migrated=2, failed=[], dryRun=false]
After:     MigrationReport[scanned=2, pending=0, migrated=0, failed=[], dryRun=true]
```

## Ce qu'il faut retenir

- Élargir les colonnes **avant** de migrer, et sauvegarder la base.
- Arrêter les écritures, ou déployer d'abord une version de l'application qui chiffre déjà les nouvelles données.
- Le curseur apparaît dans les rapports : ne pas y mettre de donnée personnelle.
- Les sauvegardes antérieures à la migration contiennent toujours les valeurs en clair.

`application.yml` contient une clé publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
