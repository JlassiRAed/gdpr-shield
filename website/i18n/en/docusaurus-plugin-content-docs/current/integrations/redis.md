---
title: Redis and other stores
description: Use protect and reveal with any storage.
---

# Redis and other stores

Redis has no adapter: `protect` and `reveal` work with **any storage** (cache, message queue, file). Full code: [`examples/redis`](../exemples.md).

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

:::danger Persist the keys
In the example, keys stay **in memory**: after a restart, values stored in Redis are unreadable. In production, add a persistent repository (JDBC, JPA or MongoDB).
:::
