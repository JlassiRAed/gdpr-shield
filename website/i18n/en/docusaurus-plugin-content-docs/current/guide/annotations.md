---
title: Annotations
description: PersonalData, DataSubjectId, BelongsToSubject, ProtectNested and RetentionPeriod.
---

# Annotations

## `@PersonalData`

Marks a field that holds personal data.

| Attribute | Default | Role |
|---|---|---|
| `category` | `CUSTOM` | `EMAIL`, `PHONE`, `NAME`, `ADDRESS`, `CUSTOM`; used by the inventory |
| `purpose` | `""` | Reason for processing; documentation, reported by the inventory |
| `encrypted` | `true` | `false`: exported, subject to retention and inventoried, but kept in clear |
| `storedIn` | `""` | `String` field receiving the encrypted value; mandatory if the field is not a `String` |
| `indexedIn` | `""` | `String` field receiving a fingerprint for [exact search](../fonctions/recherche.md) |
| `paddedTo` | `0` | Pads the value to a multiple of N bytes to hide its length |

```java
@PersonalData(category = DataCategory.NAME, purpose = "billing", paddedTo = 32)
private String fullName;

@PersonalData(encrypted = false, purpose = "statistics")
private String city;
```

### Encrypt in place or with `storedIn`

| | In place | With `storedIn` |
|---|---|---|
| Field type | `String` | Any supported type |
| After `protect` | The field holds `gdpr:...` | The field is `null`, the companion holds `gdpr:...` |
| After `reveal` | The value comes back | The value comes back, the companion is cleared |

:::caution
With `storedIn`, always call `protect` again before saving an object you have just read.
:::

## `@DataSubjectId`

On the class: names the field that identifies the owner.

```java
@DataSubjectId("id")                              // tenant "default"
@DataSubjectId(value = "id", tenant = "tenant")   // multi-tenant
```

The named fields must be `String`s, numbers or `UUID`s. A tenant that is declared but empty never falls back to `default`: the owner is considered unknown.

## `@BelongsToSubject`

For an object that does not hold the identifier itself but references its owner.

```java
class Invoice {

    @BelongsToSubject
    private Customer customer;     // Customer carries @DataSubjectId

    @PersonalData(category = DataCategory.ADDRESS)
    private String billingAddress;
}
```

Only one `@BelongsToSubject` field per class.

## `@ProtectNested`

Asks to also protect the objects held in a field (object, collection, array or `Map`), **with the same person's key**.

```java
@ProtectNested
private List<Address> addresses;
```

**Why explicit?** To avoid walking a whole object graph by surprise. Nested objects must be mutable: `record`s are rejected.

## `@RetentionPeriod`

Retention duration in ISO-8601 format (`P3Y`, `P6M`). See [Retention](../fonctions/retention.md).

```java
@PersonalData
@RetentionPeriod("P3Y")
private String phone;
```

## Checked rules

An encrypted field can be neither `static`, nor `final`, nor of a primitive type. The field named by `storedIn` or `indexedIn` must exist, be a `String` without `@PersonalData`, and be used only once. A violation throws `InvalidMappingException`. Without Spring, check at startup with `gdpr.validate(Customer.class)`.
