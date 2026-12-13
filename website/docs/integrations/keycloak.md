---
title: Keycloak et Spring Security
description: Identifier la personne connectée et contrôler effacement et export.
---

# Keycloak et Spring Security

Code complet : [`examples/keycloak-postgres-jpa`](../exemples.md). Les tests de la bibliothèque n'utilisent pas de serveur Keycloak réel.

## Étape 1 : dépendances

En plus du starter, ajoutez `spring-boot-starter-security-oauth2-resource-server`. **Pourquoi ?** C'est Spring Security qui vérifie le jeton ; la bibliothèque ne fait que le lire.

## Étape 2 : déclarer les émetteurs de confiance

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8080/realms/demo
gdpr:
  security:
    issuers:
      - uri: http://localhost:8080/realms/demo
        tenant: demo
```

**Pourquoi associer un tenant à chaque émetteur ?** Deux émetteurs peuvent donner le même `sub` à deux personnes différentes. Les jetons d'un autre émetteur sont ignorés.

## Étape 3 : stocker le tenant

```java
@Entity
@DataSubjectId(value = "id", tenant = "tenant")
class Profile {

    @Id
    String id;      // le "sub" du jeton

    String tenant;

    @PersonalData(category = DataCategory.EMAIL)
    @Column(length = 512)
    String email;
}
```

## Étape 4 : utiliser `AuthenticatedSubject`

```java
@PutMapping
@ResponseStatus(HttpStatus.NO_CONTENT)
void write(@RequestBody ProfileBody body) {
    SubjectId subject = authenticated.require();
    profiles.save(new Profile(subject.value(), subject.tenant(), body.email()));
}

@DeleteMapping
@ResponseStatus(HttpStatus.NO_CONTENT)
void forget() {
    gdpr.forget(authenticated.require());
}

@ExceptionHandler(SubjectErasedException.class)
@ResponseStatus(HttpStatus.GONE)
void erased() {
}
```

`require()` lève une exception sans jeton de confiance ; `current()` renvoie un `Optional`. Ici chacun agit sur **son propre** profil : c'est votre code qui décide que la personne connectée est la propriétaire.

## Restreindre l'effacement et l'export

Pour des opérations faites au nom d'autrui (support, administrateur) :

```yaml
gdpr:
  security:
    erasure-authority: ROLE_DPO
    export-authority: ROLE_DPO
```

- **Les deux propriétés doivent être définies** pour activer le contrôle. Sans elles, aucun contrôle n'est fait.
- Un refus lève l'`AccessDeniedException` du cœur avant toute action ; le starter y répond par un 403.
- Un traitement sans utilisateur authentifié (batch) est refusé aussi : donnez-lui une authentification.
- Le nom doit correspondre exactement à l'autorité que Spring Security construit à partir du jeton.
- La règle s'applique à **tous** les appels : une fois activée, un utilisateur ne peut plus effacer son propre profil sans cette autorité. Pour une autre règle, déclarez votre bean `AccessPolicy`.

## Lancer l'exemple

```bash
mvn install
docker compose -f examples/keycloak-postgres-jpa/docker-compose.yml up -d
mvn -f examples/keycloak-postgres-jpa/pom.xml spring-boot:run
```

Dans un autre terminal (Bash, avec `jq`) :

```bash
TOKEN=$(curl -s http://localhost:8080/realms/demo/protocol/openid-connect/token \
  -d client_id=demo-app -d grant_type=password -d username=jane -d password=jane | jq -r .access_token)
curl -i -X PUT localhost:8081/profile -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"email":"jane@example.com"}'
curl -i localhost:8081/profile -H "Authorization: Bearer $TOKEN"
curl -i -X DELETE localhost:8081/profile -H "Authorization: Bearer $TOKEN"
curl -i localhost:8081/profile -H "Authorization: Bearer $TOKEN"
```

Résultat : `204`, `200` avec l'e-mail, `204`, puis `410 Gone`.
