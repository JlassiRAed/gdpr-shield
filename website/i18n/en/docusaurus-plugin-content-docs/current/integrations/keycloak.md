---
title: Keycloak and Spring Security
description: Identify the logged-in person and control erasure and export.
---

# Keycloak and Spring Security

Full code: [`examples/keycloak-postgres-jpa`](../exemples.md). The library tests do not use a real Keycloak server.

## Step 1: dependencies

In addition to the starter, add `spring-boot-starter-security-oauth2-resource-server`. **Why?** Spring Security verifies the token; the library only reads it.

## Step 2: declare the trusted issuers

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

**Why bind a tenant to each issuer?** Two issuers can give the same `sub` to two different people. Tokens from any other issuer are ignored.

## Step 3: store the tenant

```java
@Entity
@DataSubjectId(value = "id", tenant = "tenant")
class Profile {

    @Id
    String id;      // the token's "sub"

    String tenant;

    @PersonalData(category = DataCategory.EMAIL)
    @Column(length = 512)
    String email;
}
```

## Step 4: use `AuthenticatedSubject`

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

`require()` throws without a trusted token; `current()` returns an `Optional`. Here everyone acts on **their own** profile: it is your code that decides the logged-in person is the owner.

## Restricting erasure and export

For operations done on someone else's behalf (support, administrator):

```yaml
gdpr:
  security:
    erasure-authority: ROLE_DPO
    export-authority: ROLE_DPO
```

- **Both properties must be set** to enable the check. Without them, nothing is checked.
- A refusal throws the core's `AccessDeniedException` before anything happens; the starter answers it with a 403.
- A process without an authenticated user (batch) is refused too: give it an authentication.
- The name must match exactly the authority Spring Security builds from the token.
- The rule applies to **every** call: once enabled, a user can no longer erase their own profile without that authority. For another rule, declare your own `AccessPolicy` bean.

## Run the example

```bash
mvn install
docker compose -f examples/keycloak-postgres-jpa/docker-compose.yml up -d
mvn -f examples/keycloak-postgres-jpa/pom.xml spring-boot:run
```

In another terminal (Bash, with `jq`):

```bash
TOKEN=$(curl -s http://localhost:8080/realms/demo/protocol/openid-connect/token \
  -d client_id=demo-app -d grant_type=password -d username=jane -d password=jane | jq -r .access_token)
curl -i -X PUT localhost:8081/profile -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"email":"jane@example.com"}'
curl -i localhost:8081/profile -H "Authorization: Bearer $TOKEN"
curl -i -X DELETE localhost:8081/profile -H "Authorization: Bearer $TOKEN"
curl -i localhost:8081/profile -H "Authorization: Bearer $TOKEN"
```

Result: `204`, `200` with the e-mail, `204`, then `410 Gone`.
