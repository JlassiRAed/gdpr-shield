# Exemple : Spring Boot et MongoDB

Les documents sont chiffrés de façon transparente par des callbacks Spring Data. Les clés sont stockées, chiffrées, dans la collection `gdpr_subject_key`.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/mongodb/docker-compose.yml up -d
mvn -f examples/mongodb/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker : `mvn -f examples/mongodb/pom.xml test`

## Résultat attendu

```text
In the database: gdpr:...
Read back:       jane@example.com
After forget:    The data subject has been erased
```

## Ce qu'il faut retenir

- L'identifiant du propriétaire doit être attribué par l'application avant l'enregistrement.
- Les mises à jour partielles (`updateFirst`, `findAndModify`, écritures en masse) ne passent pas par les callbacks et enregistreraient des valeurs en clair : utiliser `save`.

`application.yml` contient une clé publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
