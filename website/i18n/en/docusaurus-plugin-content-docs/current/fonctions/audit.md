---
title: Audit, metrics and health
description: Trace operations and monitor the library.
---

# Audit, metrics and health

## Audit events

The `PROTECT`, `REVEAL`, `FORGET` and `EXPORT` operations produce an `AuditEvent`: date, action, person, object type, success. No personal value. An export produces an `EXPORT`, then a `REVEAL` per exported object.

### Your own destination

```java
@Bean
AuditSink auditLog() {
    return event -> log.info("{} {} {} success={}",
            event.at(), event.action(), event.dataType(), event.successful());
}
```

`SubjectId.toString()` masks the identifier. To record it, use `event.subjectId().value()` deliberately, in a protected store.

### In the database with JDBC

```yaml
gdpr:
  audit:
    jdbc: true
  blind-index:
    key: ${GDPR_BLIND_INDEX_KEY}   # required with the JDBC audit
```

The `gdpr_audit` table must exist (it is in the [JDBC script](../reference/api.md#tables)).

The `subject_id` column holds an HMAC fingerprint of the identifier, computed with the blind index key, never the identifier itself: the table outlives erasures. To find the events of a person, search for all of their fingerprints: `subject_id IN (jdbcAuditSink.subjectFingerprints(subjectId))`, which also covers former keys.

**Upgrading from an earlier version:** rows already written hold the identifier in clear. Delete or purge them according to your retention policy.

:::caution
An exception in an `AuditSink` propagates to the caller: an operation that cannot be traced is not reported as successful. With JPA, `REVEAL` is traced on every entity load: plan for the volume.
:::

## Metrics

With Micrometer (`spring-boot-starter-actuator`), the `gdpr.operations` counter is fed, with the tags `action` and `outcome` (`success`, `failure`). Disable: `gdpr.metrics.enabled: false`.

## Health

The `gdpr` indicator encrypts then decrypts a throwaway key to check that the key provider answers, and shows its capabilities. It applies when a `KeyManagementProvider` exists (envelope mode). Disable: `management.health.gdpr.enabled: false`.

## Personal data inventory

```java
CoverageReport report = PersonalDataInventory.of(Customer.class, Order.class);

report.declared();   // annotated fields: type, category, purpose, retention, encrypted, searchable
report.suspected();  // fields with a suspicious name and no annotation
```

`suspected` relies on English field names (`email`, `phone`, `address`...): it can miss data and raise false alarms. It is a help, not a guarantee.
