---
title: JPA / Hibernate
description: Transparent entity encryption and key storage in the database.
---

# JPA / Hibernate

With the starter and Hibernate (Spring Data JPA for instance), annotated entities are **encrypted on write and decrypted on read**, without calling `protect` or `reveal`. Full code: [`examples/postgres-jpa`](../exemples.md).

## Step 1: annotate the entity

```java
@Entity
@DataSubjectId("id")
class Customer {

    @Id
    UUID id;

    @PersonalData(category = DataCategory.EMAIL, indexedIn = "emailFingerprint")
    @Column(length = 512)
    String email;

    String emailFingerprint;

    String country;

    protected Customer() {
    }

    Customer(UUID id, String email, String country) {
        this.id = id;
        this.email = email;
        this.country = country;
    }
}
```

| Choice | Why |
|---|---|
| `UUID id` assigned by the application | The owner must be known **before** the insert |
| `@Column(length = 512)` | The encrypted value is longer than the clear one |
| `emailFingerprint` | Allows [searching by e-mail](../fonctions/recherche.md) without decrypting |
| `country` without annotation | Stays in clear, so it can be sorted and filtered |

## Step 2: configure

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/gdpr
    username: gdpr
    password: gdpr          # local demo only
  jpa:
    hibernate:
      ddl-auto: update      # demo: use migrations in production
gdpr:
  local:
    key-encryption-key: ${GDPR_KEY_ENCRYPTION_KEY}
  blind-index:
    key: ${GDPR_BLIND_INDEX_KEY}   # required by indexedIn
```

Two tables are used: `gdpr_subject_key` (encrypted keys and erasure records) and `gdpr_erasure` (erasure requests). In production, create them with your migrations: see [the tables](../reference/api.md#tables).

## Step 3: use the repository as usual

```java
customers.save(new Customer(id, "jane@example.com", "FR"));  // the database holds "gdpr:..."
customers.findById(id).orElseThrow();                        // email = "jane@example.com"

gdpr.forget(SubjectId.of(id.toString()));
customers.findById(id);                                      // throws SubjectErasedException
```

**Why does the read fail after erasure?** The entity is decrypted when loaded and its key no longer exists. Plan for this case (`410 Gone` response, anonymisation or row deletion).

## Limits

| Situation | Effect |
|---|---|
| Native SQL, JPQL projections, bulk updates | Bypass protection: read ciphertext, **write in clear** |
| `where email = ?` | Finds nothing: use the fingerprint |
| Sorting on an encrypted column | Meaningless |
| `@ElementCollection` of personal data | Rejected at startup |
| `@Embedded` object holding personal data | Requires `@ProtectNested` |
| Property (accessor) mapping | Not supported: annotate the fields |
| JTA transactions | The persistence unit must be resource-local |
| Custom `@EntityScan` | Must cover `io.github.jlassiraed.gdpr.adapter.jpa.key.domain` and `io.github.jlassiraed.gdpr.adapter.jpa.erasure.domain` |

Disable transparent protection: `gdpr.jpa.enabled: false`.

## Run the example

```bash
mvn install
docker compose -f examples/postgres-jpa/docker-compose.yml up -d
mvn -f examples/postgres-jpa/pom.xml spring-boot:run
```
