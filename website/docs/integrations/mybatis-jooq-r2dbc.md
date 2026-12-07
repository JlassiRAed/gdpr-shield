---
title: MyBatis, jOOQ et R2DBC
description: Trois adaptateurs à ajouter à la demande.
---

# MyBatis, jOOQ et R2DBC

Ces modules ne sont pas dans le starter : ajoutez la dépendance, la configuration est automatique.

## MyBatis (`gdpr-adapter-mybatis`)

Un intercepteur chiffre l'objet passé à `insert` ou `update` et déchiffre les résultats. Le mapper reste ordinaire.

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
Seul un paramètre **qui est l'objet annoté** est protégé. Des valeurs séparées, une `Map` ou une liste sont écrites en clair.
:::

Une erreur de déchiffrement arrive enveloppée : `SubjectErasedException` est la cause racine d'une `MyBatisSystemException`.

## jOOQ (`gdpr-adapter-jooq`)

La protection est explicite, via `JooqProtection`.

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

**Pourquoi pas un `Converter` jOOQ ?** Un convertisseur ne sait pas à qui appartient la valeur : on protège donc l'objet entier. `write` laisse votre objet en clair.

## R2DBC (`gdpr-adapter-r2dbc`)

`ReactiveGdpr` expose `protect`, `reveal` et `forget` sous forme de `Mono`.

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

- Script de la table des clés : `classpath:io/github/jlassiraed/gdpr/adapter/r2dbc/schema.sql`.
- Le travail s'exécute sur le scheduler `boundedElastic` : la boucle d'événements n'est pas bloquée, mais le cœur reste bloquant.
- Il n'y a pas de dépôt des demandes d'effacement R2DBC : elles restent en mémoire.

Exemples : `examples/mybatis`, `examples/jooq`, `examples/r2dbc`.
