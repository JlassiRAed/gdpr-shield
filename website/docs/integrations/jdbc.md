---
title: JDBC
description: Protection explicite avec du SQL écrit à la main.
---

# JDBC

Avec du SQL manuel, rien n'est automatique : **vous appelez `protect` avant d'écrire et `reveal` après avoir lu**. La bibliothèque stocke les clés dans votre base. Code complet : [`examples/postgres-jdbc`](../exemples.md).

## Étape 1 : créer les tables

La bibliothèque fournit le script (PostgreSQL et H2 ; adaptez le type binaire ailleurs) :

```yaml
spring:
  sql:
    init:
      mode: always   # démonstration : utilisez des migrations en production
      schema-locations: classpath:schema.sql,classpath:io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql
```

Votre propre table doit avoir des colonnes assez larges :

```sql
CREATE TABLE IF NOT EXISTS customer (
    id    VARCHAR(36)  PRIMARY KEY,
    email VARCHAR(512)
);
```

## Étape 2 : écrire le repository

```java
@Repository
class CustomerRepository {

    private final JdbcClient jdbc;
    private final Gdpr gdpr;

    CustomerRepository(JdbcClient jdbc, Gdpr gdpr) {
        this.jdbc = jdbc;
        this.gdpr = gdpr;
    }

    void insert(Customer customer) {
        Customer encrypted = gdpr.protect(new Customer(customer.id, customer.email));
        jdbc.sql("INSERT INTO customer (id, email) VALUES (?, ?)")
                .params(encrypted.id, encrypted.email)
                .update();
    }

    Optional<Customer> findById(String id) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id = ?")
                .param(id)
                .query((row, number) -> new Customer(row.getString("id"), row.getString("email")))
                .optional()
                .map(gdpr::reveal);
    }
}
```

**Pourquoi chiffrer une copie ?** `protect` modifie l'objet reçu. Sans copie, l'appelant se retrouverait avec un e-mail chiffré.

Si aucun dépôt JPA n'est présent, une `DataSource` suffit pour que les clés et les effacements soient stockés par JDBC.
