# Exemple : Keycloak, JPA et PostgreSQL

Les utilisateurs sont gérés par Keycloak. Chacun lit, modifie et efface son propre profil ; l'e-mail est chiffré dans la base avec une clé propre à cet utilisateur.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/keycloak-postgres-jpa/docker-compose.yml up -d
mvn -f examples/keycloak-postgres-jpa/pom.xml spring-boot:run
```

Dans un autre terminal (Bash, avec `jq`) :

```shell
TOKEN=$(curl -s http://localhost:8080/realms/demo/protocol/openid-connect/token \
  -d client_id=demo-app -d grant_type=password -d username=jane -d password=jane | jq -r .access_token)
curl -i -X PUT localhost:8081/profile -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"email":"jane@example.com"}'
curl -i localhost:8081/profile -H "Authorization: Bearer $TOKEN"
curl -i -X DELETE localhost:8081/profile -H "Authorization: Bearer $TOKEN"
curl -i localhost:8081/profile -H "Authorization: Bearer $TOKEN"
```

Tests de l'exemple, sans Docker : `mvn -f examples/keycloak-postgres-jpa/pom.xml test`

## Résultat attendu

`204`, puis `200` avec `{"email":"jane@example.com"}`, puis `204`, puis `410 Gone` : les données sont devenues illisibles.

## Ce qu'il faut retenir

- `gdpr.security.issuers` associe chaque émetteur de confiance à un tenant. Les jetons d'un autre émetteur sont ignorés.
- `AuthenticatedSubject` donne la personne connectée. La bibliothèque ne suppose jamais que cette personne est propriétaire des données : c'est ici le code qui le décide.
- Les mots de passe et la clé de démonstration ne conviennent qu'à une machine locale.
