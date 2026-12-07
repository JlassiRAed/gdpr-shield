# Exemple : Spring Boot et Redis

Redis n'a pas d'adaptateur : l'application appelle `protect` et `reveal` elle-même.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/redis/docker-compose.yml up -d
mvn -f examples/redis/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker : `mvn -f examples/redis/pom.xml test`

## Résultat attendu

```text
In the database: gdpr:...
Read back:       jane@example.com
After forget:    The data subject has been erased
```

## Ce qu'il faut retenir

- **Les clés des personnes sont ici gardées en mémoire** : après un redémarrage, les valeurs stockées dans Redis sont illisibles. En production, déclarer un `SubjectKeyRepository` persistant (JDBC, JPA ou MongoDB).

`application.yml` contient une clé publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
