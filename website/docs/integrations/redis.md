---
title: Redis et autres stockages
description: Utiliser protect et reveal avec n'importe quel stockage.
---

# Redis et autres stockages

Redis n'a pas d'adaptateur : `protect` et `reveal` fonctionnent avec **n'importe quel stockage** (cache, file de messages, fichier). Code complet : [`examples/redis`](../exemples.md).

```java
void save(Customer customer) {
    Customer encrypted = gdpr.protect(new Customer(customer.id, customer.email));
    redis.opsForValue().set("customer:" + encrypted.id + ":email", encrypted.email);
}

Optional<Customer> findById(String id) {
    return Optional.ofNullable(redis.opsForValue().get("customer:" + id + ":email"))
            .map(email -> gdpr.reveal(new Customer(id, email)));
}
```

:::danger Persistez les clés
Dans l'exemple, les clés restent **en mémoire** : après un redémarrage, les valeurs stockées dans Redis sont illisibles. En production, ajoutez un dépôt persistant (JDBC, JPA ou MongoDB).
:::
