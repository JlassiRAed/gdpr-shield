# Exemple : Keycloak, Vault, JPA et PostgreSQL

Les utilisateurs sont gérés par Keycloak. Chacun lit, modifie et efface son propre profil ; l'e-mail est chiffré dans la base avec une clé propre à cet utilisateur.

## Prérequis

- JDK 23 et Maven
- Docker

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/keycloak-vault-postgres-jpa/docker-compose.yml up -d
mvn -f examples/keycloak-vault-postgres-jpa/pom.xml spring-boot:run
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

Tests de l'exemple, sans Docker : `mvn -f examples/keycloak-vault-postgres-jpa/pom.xml test`

## Résultat attendu

`204`, puis `200` avec `{"email":"jane@example.com"}`, puis `204`, puis `410 Gone` : les données sont devenues illisibles.

## Ce qu'il faut retenir

- `gdpr.security.issuers` associe chaque émetteur de confiance à un tenant. Les jetons d'un autre émetteur sont ignorés.
- `AuthenticatedSubject` donne la personne connectée. La bibliothèque ne suppose jamais que cette personne est propriétaire des données : c'est ici le code qui le décide.
- Les mots de passe et le jeton de démonstration ne conviennent qu'à une machine locale.

## Purge des données effacées

Après `DELETE /profile`, l'e-mail est illisible mais sa valeur chiffrée reste dans PostgreSQL. La purge, activée dans `application.yml`, la met à `null` 30 jours plus tard (passage tous les jours à 3 h).

Pour la voir sans attendre, lancer l'application avec un délai nul et un passage toutes les 30 secondes :

```shell
GDPR_PURGE_DELAY=0s GDPR_PURGE_CRON="*/30 * * * * *" \
  mvn -f examples/keycloak-vault-postgres-jpa/pom.xml spring-boot:run
```

Après les commandes `curl`, attendre 30 secondes puis regarder la base :

```shell
docker compose -f examples/keycloak-vault-postgres-jpa/docker-compose.yml \
  exec postgres psql -U gdpr -c "select email from profile"
```

La colonne est vide, le journal affiche `GDPR Shield purge: 1 purged, 0 held, 0 failed`, et `GET /profile` répond `404` au lieu de `410`.

## Clés dans Vault

Vault chiffre lui-même les données (mode `delegated`) : chaque personne a sa propre clé Transit, qui ne sort jamais de Vault et que `forget` supprime. La base ne garde que le nom de la clé et la trace des effacements.

En production, le jeton de l'application ne doit pas pouvoir créer une clé en chiffrant, sinon un chiffrement concurrent d'un effacement pourrait la recréer :

```hcl
path "transit/encrypt/gdpr-subject-*" { capabilities = ["update"] }
path "transit/decrypt/gdpr-subject-*" { capabilities = ["update"] }
path "transit/keys/gdpr-subject-*"    { capabilities = ["create", "read", "update", "delete"] }
path "transit/keys/gdpr-subject-*/config" { capabilities = ["update"] }
```
