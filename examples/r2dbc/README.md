# Exemple : Spring Boot, R2DBC et PostgreSQL

Code réactif avec `ReactiveGdpr` ; les clés sont stockées par R2DBC.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/r2dbc/docker-compose.yml up -d
mvn -f examples/r2dbc/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker : `mvn -f examples/r2dbc/pom.xml test`

## Résultat attendu

```text
In the database: gdpr:...
Read back:       jane@example.com
After forget:    The data subject has been erased
```

## Ce qu'il faut retenir

- `ReactiveGdpr` exécute le travail sur le scheduler `boundedElastic` : la boucle d'événements n'est pas bloquée, mais le cœur reste bloquant.
- Les enregistrements d'effacement restent en mémoire avec R2DBC.
- Ajouter la dépendance `gdpr-adapter-r2dbc`.

`application.yml` contient une clé publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
