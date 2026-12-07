---
title: MyBatis, jOOQ and R2DBC
description: Three adapters to add on demand.
---

# MyBatis, jOOQ and R2DBC

These modules are not in the starter: add the dependency, configuration is automatic.

## MyBatis (`gdpr-adapter-mybatis`)

An interceptor encrypts the object passed to `insert` or `update` and decrypts results. The mapper stays ordinary.

```java
@Mapper
interface CustomerRepository {

    @Insert("INSERT INTO customer (id, email) VALUES (#{id}, #{email})")
    void insert(Customer customer);

    @Select("SELECT id, email FROM customer WHERE id = #{id}")
    Optional<Customer> findById(String id);
}
```

:::danger
Only a parameter **that is the annotated object** is protected. Separate values, a `Map` or a list are written in clear.
:::

A decryption error arrives wrapped: `SubjectErasedException` is the root cause of a `MyBatisSystemException`.

## jOOQ (`gdpr-adapter-jooq`)

Protection is explicit, through `JooqProtection`.

```java
jooq.insertInto(CUSTOMER)
        .set(protection.write(customer, jooq.newRecord(ID, EMAIL)))
        .execute();

jooq.select(ID, EMAIL)
        .from(CUSTOMER)
        .where(ID.eq(id))
        .fetchOptional()
        .map(record -> protection.<Record2<String, String>, Customer>reading(Customer.class).map(record));
```

**Why not a jOOQ `Converter`?** A converter does not know who the value belongs to: so the whole object is protected. `write` leaves your object in clear.

## R2DBC (`gdpr-adapter-r2dbc`)

`ReactiveGdpr` exposes `protect`, `reveal` and `forget` as `Mono`s.

```java
Mono<Void> insert(Customer customer) {
    Customer copy = new Customer(customer.id, customer.email);
    return gdpr.protect(copy, SubjectId.of(copy.id))
            .flatMap(encrypted -> database.sql("INSERT INTO customer (id, email) VALUES (:id, :email)")
                    .bind("id", encrypted.id)
                    .bind("email", encrypted.email)
                    .then());
}
```

- Key table script: `classpath:io/github/jlassiraed/gdpr/adapter/r2dbc/schema.sql`.
- Work runs on the `boundedElastic` scheduler: the event loop is not blocked, but the core stays blocking.
- There is no R2DBC repository for erasure requests: they stay in memory.

Examples: `examples/mybatis`, `examples/jooq`, `examples/r2dbc`.
