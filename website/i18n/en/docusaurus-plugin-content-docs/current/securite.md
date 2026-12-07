---
title: Security
description: Guarantees, limits and possible bypasses.
---

# Security

## Guarantees

- AES-256-GCM, a fresh nonce on every call, one data key per person.
- A failure blocks the operation: nothing is written in clear instead.
- A value copied into another field, or altered, is rejected.
- Error messages contain neither personal values nor keys.

The library has had **no external security audit**.

## Possible bypasses

| Path | Effect |
|---|---|
| Native SQL, JPQL bulk updates | Read and write without protection |
| MongoDB partial updates | Write in clear |
| MyBatis with separate parameters, `Map` or list | Write in clear |
| Field without `@PersonalData` | Not protected; check with the [inventory](fonctions/audit.md#personal-data-inventory) |
| Application logs, caches and exports | Out of reach |

## What encryption does not hide

- Identifiers and unencrypted fields.
- The approximate length of a value, except with `paddedTo`.
- Equality between two values, if the field has a search fingerprint.

## Access

`forget`, `retryErasures` and `export` are checked **only if** both authorities are configured or you declare an `AccessPolicy` bean. `protect` and `reveal` are not checked: it is up to your application to authorise reads.

See also [Erasure](fonctions/effacement.md#limits) and [Search](fonctions/recherche.md#good-to-know).
