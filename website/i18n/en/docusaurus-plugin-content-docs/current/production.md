---
title: Pre-production checklist
description: Points to check before using the library with real data.
---

# Pre-production checklist

:::warning
The current version is a `SNAPSHOT` without an external audit: assess that risk first.
:::

**Keys**

- [ ] The master key comes from a KMS or a secrets manager, never from the repository.
- [ ] It is backed up separately; losing it makes everything unreadable.
- [ ] The search index key is different.
- [ ] A **persistent** key repository is used (no "in memory" warning at startup).

**Database**

- [ ] The `gdpr_*` tables are created by your migrations, without `ddl-auto`.
- [ ] Encrypted columns are wide enough.
- [ ] The retention period of key table backups is known.

**Code**

- [ ] No native query, bulk or partial update writes a protected field.
- [ ] `SubjectErasedException` is handled.
- [ ] The [inventory](fonctions/audit.md#personal-data-inventory) reports nothing forgotten.
- [ ] No personal data in logs.

**Erasure and access**

- [ ] `ErasureStep`s cover fingerprints, clear fields and third-party systems.
- [ ] `retryErasures()` is scheduled.
- [ ] The list of erasures is kept outside the database, with a tested restore procedure.
- [ ] `forget` and `export` are protected.

**Verification**

- [ ] Tested with your real database and KMS: test doubles are not enough.
