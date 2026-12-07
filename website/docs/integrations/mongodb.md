---
title: MongoDB
description: Chiffrement transparent des documents Spring Data MongoDB.
---

# MongoDB

Les documents Spring Data annotés sont chiffrés à l'enregistrement et déchiffrés à la lecture. Les clés sont dans la collection `gdpr_subject_key`. Code complet : [`examples/mongodb`](../exemples.md).

```java
@Document("customer")
@DataSubjectId("id")
class Customer {

    @Id
    final String id;   // attribué par l'application, avant save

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

:::danger Les mises à jour partielles écrivent en clair
`updateFirst`, `findAndModify` et les écritures en masse ne passent pas par les callbacks de Spring Data. Utilisez `save`.
:::

Désactiver la protection transparente : `gdpr.mongodb.enabled: false`.
