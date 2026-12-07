---
title: Retention
description: Remove values whose retention period has expired.
---

# Retention

The library purges nothing by itself: you declare the durations, provide the objects and launch the purge.

## Step 1: declare the durations

```java
@PersonalData
@RetentionPeriod("P3Y")
String phone;
```

## Step 2: provide the objects

```java
class CustomerRetentionSource implements RetentionSource {

    private final CustomerRepository customers;

    CustomerRetentionSource(CustomerRepository customers) {
        this.customers = customers;
    }

    @Override
    public Stream<RetainedObject> candidates() {
        return customers.findAll().stream()
                .map(customer -> new RetainedObject(
                        customer, SubjectId.of(customer.id.toString()), customer.createdAt));
    }

    @Override
    public void save(Object entity) {
        customers.save((Customer) entity);
    }
}
```

The `retainedSince` date (here an `Instant createdAt` field of your entity) is where the period starts: that is a business decision. `findAll` is fine for a demo; paginate on real volumes.

## Step 3: simulate, then purge

```java
RetentionService retention = new RetentionService(List.of(), Clock.systemUTC());

RetentionReport preview = retention.dryRun(source);   // nothing is modified
RetentionReport result = retention.purge(source);     // removes and saves
```

**Always start with `dryRun`**: a purge is irreversible. It clears the field, its encrypted version (`storedIn`) and its fingerprint (`indexedIn`). A primitive field cannot be cleared.

## Holding a purge

For a dispute, for instance:

```java
RetentionHold legalHold = (subjectId, type, field) -> disputes.isOpenFor(subjectId.value());

new RetentionService(List.of(legalHold), Clock.systemUTC());
```

Here `disputes` is a service of your application. Held fields appear in the report with `held = true`.
