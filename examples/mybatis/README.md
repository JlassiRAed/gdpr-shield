# Exemple : Spring Boot, MyBatis et PostgreSQL

Un intercepteur MyBatis chiffre l'objet passé à un `insert` ou `update` et déchiffre les objets renvoyés par les requêtes.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/mybatis/docker-compose.yml up -d
mvn -f examples/mybatis/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker : `mvn -f examples/mybatis/pom.xml test`

## Résultat attendu

```text
In the database: gdpr:...
Read back:       jane@example.com
After forget:    The data subject has been erased
```

## Ce qu'il faut retenir

- MyBatis enveloppe les erreurs survenues pendant la lecture : `SubjectErasedException` est la cause racine d'une `MyBatisSystemException`.
- Seul un paramètre qui est lui-même l'objet annoté est protégé : une requête recevant des valeurs séparées, une `Map` ou une liste les écrirait en clair.
- Ajouter la dépendance `gdpr-adapter-mybatis` ; l'intercepteur est alors configuré automatiquement.

`application.yml` contient une clé publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
