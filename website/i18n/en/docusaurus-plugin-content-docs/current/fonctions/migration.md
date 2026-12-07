---
title: Migrating existing data
description: Encrypt in batches data already stored in clear.
---

# Migrating existing data

Full code: [`examples/legacy-migration`](../exemples.md).

## Before you start

1. **Back up** the database.
2. **Widen** the columns.
3. Stop writes, or first deploy a version that encrypts new data.

## Step 1: describe the source

```java
@Repository
class CustomerMigrationSource implements MigrationSource {

    private final JdbcClient jdbc;

    CustomerMigrationSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String name() {
        return "customers";
    }

    @Override
    public List<MigrationCandidate> nextBatch(Optional<String> after, int size) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id > ? ORDER BY id FETCH FIRST ? ROWS ONLY")
                .params(after.map(Long::parseLong).orElse(0L), size)
                .query((row, number) -> new MigrationCandidate(Long.toString(row.getLong("id")), read(row)))
                .list();
    }

    @Override
    public void save(Object entity) {
        Customer customer = (Customer) entity;
        jdbc.sql("UPDATE customer SET email = ? WHERE id = ?")
                .params(customer.email, customer.id)
                .update();
    }

    @Override
    public Object reload(String cursor) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id = ?")
                .param(Long.parseLong(cursor))
                .query((row, number) -> read(row))
                .single();
    }

    private static Customer read(ResultSet row) throws SQLException {
        return new Customer(row.getLong("id"), row.getString("email"));
    }
}
```

| Method | Why |
|---|---|
| `nextBatch` | Reads in batches in a **stable** order, so it can resume |
| `save` | Writes the encrypted object |
| `reload` | Re-reads what was written, to **verify** it |

The cursor appears in reports: put no personal data in it.

## Step 2: keep the progress

Implement `MigrationCheckpoint` (`load`, `save`) and persist it: an interrupted migration resumes where it stopped.

## Step 3: simulate, migrate, check

```java
Migration migration = new Migration(gdpr, checkpoint, 100);

migration.scan(source);      // pending=2, nothing is modified
migration.migrate(source);   // migrated=2, failed=[]
migration.scan(source);      // pending=0
```

Already protected objects are skipped. An encryption or verification failure does not stop the others: its cursor is in `failed`.

:::caution
Progress advances even for failed objects. Fix the cause, then process the listed cursors (or reset the progress: already encrypted objects will be skipped).
:::

Backups taken before the migration still hold the values **in clear**.
