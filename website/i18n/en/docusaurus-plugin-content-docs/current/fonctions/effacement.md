---
title: Erasure
description: forget, ErasureStep, retries, limits and backup restore.
---

# Erasure

```java
ErasureRecord record = gdpr.forget(SubjectId.of("42"));
```

## What happens

```mermaid
flowchart TD
  A[REQUESTED] --> B[PROCESSING]
  B -->|key not destroyed| F[FAILED]
  B -->|key destroyed| S{ErasureStep steps}
  S -->|all succeeded| C[COMPLETED]
  S -->|one failed| P[PARTIALLY_COMPLETED]
```

1. The request is recorded.
2. The key is destroyed and the permanent record set.
3. The `ErasureStep`s run; one failing does not stop the others.
4. Any result other than `COMPLETED` throws `ErasureIncompleteException`.

The operation is **idempotent**: repeating it is harmless.

## Cleaning up the rest: `ErasureStep` {#erasure-step}

Destroying the key touches neither clear fields nor third-party systems. Declare a step for each.

For **search fingerprints**, the starter adds a step with JPA and MongoDB. It finds the rows through `@DataSubjectId` (and `@BelongsToSubject` with JPA) and fails when it cannot: the erasure is then not reported complete. Disable it with `gdpr.jpa.erase-fingerprints: false` or `gdpr.mongodb.erase-fingerprints: false`. With MongoDB, only `@Document` classes are cleaned.

With other integrations, write the step yourself:

```java
@Component
class FingerprintErasure implements ErasureStep {

    private final JdbcClient jdbc;

    FingerprintErasure(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String name() {
        return "customer-fingerprints";   // no personal data
    }

    @Override
    public void erase(SubjectId subjectId) {
        jdbc.sql("UPDATE customer SET email_fingerprint = NULL WHERE id = ?")
                .param(UUID.fromString(subjectId.value()))
                .update();
    }
}
```

A step must be idempotent, because it is replayed on retry.

## Retrying unfinished erasures

```java
@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
void retryUnfinishedErasures() {
    gdpr.retryErasures();
}
```

Remember `@EnableScheduling`. If [access control](../integrations/keycloak.md#restricting-erasure-and-export) is enabled, this process needs an authentication. Requests survive a restart only with a persistent `ErasureRepository` (JPA, JDBC, MongoDB).

## The record as evidence

`ErasureRecord` holds the request identifier, the person, the dates, the status, the number of attempts and the names of failed steps. No other personal data.

## Purging erased data

After an erasure, the encrypted values are unreadable but remain stored. The purge, **disabled by default**, sets them to `null` after a delay:

```yaml
gdpr:
  purge:
    enabled: true
    delay: 30d            # default
    cron: "0 0 3 * * *"   # default
```

The delay cannot undo an erasure: the key is destroyed immediately.

- Only the encrypted values of `@PersonalData` fields are removed. No row is deleted.
- A `RetentionHold` is honoured (`field` is the path of the field, such as `contact.phone`). The subject is processed again on each run while a value is held.
- On failure (`NOT NULL` column, unknown owner, values a query cannot reach), nothing is marked purged and the next run retries. With JPA no value is changed; with MongoDB, which uses no transaction here, some may already be.
- Rows are found through `@DataSubjectId` and `@BelongsToSubject`, even when a custom `DataSubjectResolver` is declared. With MongoDB only `@Document` classes are processed, and lists of embedded objects or `@DBRef` make the purge fail.
- The starter provides the purge for JPA and MongoDB: the algorithm (`ErasedValuesPurge`) lives in the core, each adapter only implements the `SubjectRecordStore` port. Otherwise (JDBC, Redis, deleting rows), declare an `ErasedDataPurge` bean. To replace the starter's one, declare a bean named `jpaErasedDataPurge` or `mongoErasedDataPurge`.
- After the purge, reading an object no longer throws `SubjectErasedException`: nothing is left to decrypt, the fields are `null`.
- Backups are not cleaned.

Without Spring, call the service from your own scheduler:

```java
var purge = new ErasedValuesPurge(new JpaSubjectRecordStore(entityManagerFactory), List.of());
new ErasedDataPurgeService(erasureRepository, List.of(purge), event -> {}, Duration.ofDays(30), Clock.systemUTC())
        .purge();
```

**Upgrading from an earlier version:** the table `gdpr_erasure` gets the column `purged_at` (`TIMESTAMP WITH TIME ZONE`, nullable). The `schema.sql` script of the JDBC adapter adds it; with JPA, add it with a migration. A custom `ErasureRepository` must implement `findPurgeable`. When first enabled, earlier erasures older than the delay are purged too.

## Limits

| Situation | Consequence |
|---|---|
| Backup or replica of the key table | The wrapped key exists as long as the copy does |
| Delegated mode | The key is deleted in Vault; its backups remain to be managed |
| Key cached in an instance | Unusable as soon as erased, removed from memory on expiry |
| Values already decrypted by the application | Out of reach |
| Unannotated fields or `encrypted = false` | Remain readable |

**Deleting data and destroying a key are two different actions.**

## Several instances

No synchronisation is needed: every operation re-reads the record from the shared repository.

## After restoring a backup

A restore brings back keys erased since the backup **and** removes their records.

1. Keep the list of erasures **outside** the backed-up database.
2. After restoring, before reopening the service, call `forget` again for every person in the list.
