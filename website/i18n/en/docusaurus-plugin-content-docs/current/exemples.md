---
title: Examples
description: The runnable projects of the examples folder.
---

# Examples

Each folder in `examples/` is a standalone project with its own `README.md`. The data is fictitious and the secrets are demo values, never to be reused.

Always start by installing the library:

```bash
mvn install
```

| Example | What it shows | Why read it | Docker |
|---|---|---|---|
| `plain-java` | Manual wiring | Understand the mechanics | No |
| `spring-boot-basic` | Starter only | First Spring step | No |
| `postgres-jpa` | Transparent encryption, search, export | The most common case | Yes |
| `postgres-jdbc` | Manual `protect` / `reveal` | Hand-written SQL | Yes |
| `mongodb` | Documents | Document database | Yes |
| `redis` | Storage without an adapter | Any storage | Yes |
| `mybatis`, `jooq`, `r2dbc` | Other data access | Depending on your stack | Yes |
| `keycloak-postgres-jpa` | Keycloak users | Secured API, multi-tenant | Yes |
| `vault-postgres-jpa` | Vault in delegated mode | External keys | Yes |
| `keycloak-vault-postgres-jpa` | Both | Complete case | Yes |
| `legacy-migration` | Existing data | Adopting the library | Yes |

## Run an example

Without Docker:

```bash
mvn -f examples/spring-boot-basic/pom.xml spring-boot:run
```

With Docker (replace the name):

```bash
docker compose -f examples/postgres-jpa/docker-compose.yml up -d
mvn -f examples/postgres-jpa/pom.xml spring-boot:run
```

`plain-java` runs with `mvn -f examples/plain-java/pom.xml compile exec:java`.

## Test

The example tests do not need Docker:

```bash
mvn -f examples/postgres-jpa/pom.xml test
```

A suggested path: `plain-java`, then `spring-boot-basic`, then the example for your database, then Keycloak or Vault.
