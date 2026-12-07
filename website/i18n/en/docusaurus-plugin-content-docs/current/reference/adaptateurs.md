---
title: Architecture and adapters
description: Hexagonal architecture and writing an adapter.
---

# Architecture and adapters

The library follows a hexagonal architecture: the core depends only on the JDK, and each technology is an adapter.

| Modules | Role |
|---|---|
| `gdpr-core` | Domain, interfaces and use cases |
| `gdpr-crypto` | AES-256-GCM and HMAC |
| `gdpr-provider-{local,vault,azure,aws,gcp}` | Key protection |
| `gdpr-adapter-{jpa,jdbc,mongodb,r2dbc,mybatis,jooq}` | Persistence |
| `gdpr-security-spring` | Logged-in user and access control |
| `gdpr-export-json`, `gdpr-actuator` | JSON export, metrics and health |
| `gdpr-spring-boot-autoconfigure`, `gdpr-spring-boot-starter` | Spring Boot wiring |

## Writing an adapter

An adapter fills one or two distinct roles.

### Role 1: protect the application's objects

1. Skip classes for which `gdpr.hasPersonalData(type)` is false.
2. Before writing: `gdpr.protect(entity)`, write, then `gdpr.reveal(entity)` in a `finally`.
3. After reading: `gdpr.reveal(entity)`.
4. Never write if `protect` failed.
5. Document the operations that bypass the interception.

### Role 2: store the keys

Implement `SubjectKeyRepository`: a single key per person even under concurrency, tenant isolation, permanent erasure records, no personal data in errors.

Verify it with the shared contract test, published in the `gdpr-core` `test-jar`:

```java
class MySubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    @Override
    protected SubjectKeyRepository newRepository() {
        return new MySubjectKeyRepository(emptyStore());
    }
}
```

Then declare the implementation as a Spring bean.
