---
title: Exact search
description: Search an encrypted value with a blind index.
---

# Exact search (blind index)

An encrypted value changes at every encryption: `where email = ?` finds nothing. The solution is to store next to it an HMAC-SHA-256 **fingerprint**, identical for a given value within a tenant.

## Step 1: an index key

```yaml
gdpr:
  blind-index:
    key: ${GDPR_BLIND_INDEX_KEY}   # at least 256 bits in Base64
```

**It must differ from the encryption key.** Without it, a class using `indexedIn` is rejected.

## Step 2: declare the fingerprint field

```java
@PersonalData(category = DataCategory.EMAIL, indexedIn = "emailFingerprint")
@Column(length = 512)
String email;

String emailFingerprint;
```

## Step 3: search

```java
interface CustomerRepository extends JpaRepository<Customer, UUID> {
    List<Customer> findByEmailFingerprintIn(List<String> fingerprints);
}
```

```java
List<String> fingerprints = gdpr.searchFingerprints(
        SubjectId.DEFAULT_TENANT, Customer.class, "email", "jane@example.com");
customers.findByEmailFingerprintIn(fingerprints);
```

**Why a list?** There is one fingerprint per index key: data indexed before a key change can still be found.

## Good to know

- **Exact** equality only: no prefix, sorting or range. Case and spaces matter; normalise the value before `protect` and before searching.
- A fingerprint reveals which rows share the same value. Avoid fields with few possible values (boolean, country).
- Whoever holds the index key can test candidate values.
- **Erasure**: the starter removes fingerprints with JPA and MongoDB; elsewhere, add an [`ErasureStep`](effacement.md#erasure-step).

## Changing the index key

```yaml
gdpr:
  blind-index:
    key: ${NEW_INDEX_KEY}
    previous-keys:
      - ${OLD_INDEX_KEY}
```

Keep the old one until all data has been saved again.
