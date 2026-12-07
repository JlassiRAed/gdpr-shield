---
title: MongoDB
description: Transparent encryption of Spring Data MongoDB documents.
---

# MongoDB

Annotated Spring Data documents are encrypted on save and decrypted on read. Keys are in the `gdpr_subject_key` collection. Full code: [`examples/mongodb`](../exemples.md).

```java
@Document("customer")
@DataSubjectId("id")
class Customer {

    @Id
    final String id;   // assigned by the application, before save

    @PersonalData(category = DataCategory.EMAIL)
    String email;

    Customer(String id, String email) {
        this.id = id;
        this.email = email;
    }
}
```

```yaml
spring:
  mongodb:
    uri: mongodb://localhost:27017/gdpr
gdpr:
  local:
    key-encryption-key: ${GDPR_KEY_ENCRYPTION_KEY}
```

:::danger Partial updates write in clear
`updateFirst`, `findAndModify` and bulk writes do not go through Spring Data callbacks. Use `save`.
:::

Disable transparent protection: `gdpr.mongodb.enabled: false`.
