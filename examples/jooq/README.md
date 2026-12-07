# Exemple : Spring Boot, jOOQ et PostgreSQL

La protection est explicite : `JooqProtection.write` remplit un record avec les valeurs chiffrées, `reading` construit des objets déchiffrés.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/jooq/docker-compose.yml up -d
mvn -f examples/jooq/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker : `mvn -f examples/jooq/pom.xml test`

## Résultat attendu

```text
In the database: gdpr:...
Read back:       jane@example.com
After forget:    The data subject has been erased
```

## Ce qu'il faut retenir

- Un convertisseur jOOQ ne sait pas à qui appartient la valeur qu'il convertit : on protège donc l'objet entier.
- Ajouter la dépendance `gdpr-adapter-jooq`.

`application.yml` contient une clé publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
