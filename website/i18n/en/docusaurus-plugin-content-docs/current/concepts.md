---
title: Concepts
description: Data subject, one key per person, envelope, cryptographic erasure, tenant.
---

# Concepts

## Data subject

The person some data belongs to. They are identified by a `SubjectId`:

```java
SubjectId.of("42");                      // tenant "default"
SubjectId.of("42").inTenant("acme");     // person 42 of customer "acme"
```

The identifier must be stable: it designates the key. Prefer a technical identifier (number, UUID) to an e-mail.

:::note
The owner of the data is not necessarily the logged-in user: an administrator editing a customer record does not own it. The library never assumes so.
:::

## One key per person

Each person receives their own **data key** (DEK) the first time their data is encrypted. **Why?** So that one person's key can be destroyed without touching the others.

## Envelope encryption

The data key is never stored in clear: it is encrypted by a **master key** (KEK).

```mermaid
flowchart LR
  KEK["Master key (KEK)<br/>secret or KMS"] -->|encrypts| DEK["Person's key (DEK)<br/>table gdpr_subject_key"]
  DEK -->|encrypts| DATA["Personal values<br/>your tables"]
```

**Why two levels?** The database only holds encrypted keys: stealing it is not enough. And changing the master key only requires re-encrypting the keys, not the data.

A second, **delegated** mode also hands data encryption to an external system (Vault Transit): see [External keys](integrations/kms.md).

## Cryptographic erasure

`forget` destroys the person's key and keeps a **permanent record** (*tombstone*) that forbids creating a new one. The values stay in the database, but nobody can read them any more.

**Why not a simple `DELETE`?** Data is often scattered: several tables, replicas, backups. Destroying a key acts on every encrypted copy at once, provided no copy of the key exists elsewhere. See [the limits](fonctions/effacement.md#limits).

## What an encrypted value looks like

A text starting with `gdpr:` followed by Base64 (`gdpr:p:` if the value is padded to hide its length).

- It is **longer** than the original value: widen your columns.
- Encrypting the same value twice gives two different results.
- It is **bound to the field name**: copying it into another field is rejected, and renaming the field makes the data unreadable.
