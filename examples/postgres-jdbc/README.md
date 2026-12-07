# Exemple : Spring Boot, JDBC et PostgreSQL

L'application écrit son SQL : elle appelle `protect` avant d'écrire et `reveal` après avoir lu. Les clés sont stockées, chiffrées, dans la table `gdpr_subject_key`.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/postgres-jdbc/docker-compose.yml up -d
mvn -f examples/postgres-jdbc/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker : `mvn -f examples/postgres-jdbc/pom.xml test`

## Résultat attendu

```text
In the database: gdpr:...
Read back:       jane@example.com
After forget:    The data subject has been erased
```

## Ce qu'il faut retenir

- La table des clés se crée avec le script `io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql`, fourni par la bibliothèque.
- `protect` modifie l'objet : le repository chiffre une copie.
- Les colonnes chiffrées doivent être plus larges que la valeur en clair.

`application.yml` contient une clé publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
