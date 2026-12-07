---
title: JDBC
description: Explicit protection with hand-written SQL.
---

# JDBC

With manual SQL, nothing is automatic: **you call `protect` before writing and `reveal` after reading**. The library stores the keys in your database. Full code: [`examples/postgres-jdbc`](../exemples.md).

## Step 1: create the tables

The library provides the script (PostgreSQL and H2; adapt the binary type elsewhere):

```yaml
spring:
  sql:
    init:
      mode: always   # demo: use migrations in production
      schema-locations: classpath:schema.sql,classpath:io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql
```

Your own table needs wide enough columns:

```sql
CREATE TABLE IF NOT EXISTS customer (
    id    VARCHAR(36)  PRIMARY KEY,
    email VARCHAR(512)
);
```

## Step 2: write the repository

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

**Why encrypt a copy?** `protect` modifies the object it receives. Without a copy, the caller would end up with an encrypted e-mail.

If no JPA repository is present, a `DataSource` is enough for keys and erasures to be stored through JDBC.
