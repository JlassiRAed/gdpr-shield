---
title: API, exceptions and tables
description: Gdpr operations, exceptions and SQL schemas.
---

# API, exceptions and tables

## `Gdpr`

`Gdpr` gathers three interfaces: `DataProtection`, `SubjectErasure` and `SubjectExport`. A component that only needs one part can depend on the matching interface.

| Method | Role |
|---|---|
| `protect(entity, subjectId)` / `protect(entity)` | Encrypts, modifies and returns the same instance |
| `reveal(entity, subjectId)` / `reveal(entity)` | Decrypts |
| `hasPersonalData(type)` | Does the class have anything to encrypt? |
| `isProtected(entity)` | No clear value left in the fields to encrypt? |
| `validate(type)` | Checks annotations without touching data |
| `personalData(entity)` | Current personal values of the object |
| `searchFingerprints(tenant, type, field, value)` | Fingerprints to search for |
| `forget(subjectId)` | Erases |
| `retryErasures()` | Retries unfinished erasures |
| `export(subjectId)` | Stream of the data in clear |

`protect` and `reveal` are **all or nothing**: on error, the object is left unchanged. Encrypting twice has no effect.

## Exceptions

Functional errors extend `GdprException`.

| Exception | Cause |
|---|---|
| `InvalidMappingException` | Incorrect annotations |
| `SubjectResolutionException` | Owner not found or ambiguous |
| `SubjectErasedException` | The person has been erased |
| `CryptoException` | Encryption or decryption impossible, altered data |
| `KeyManagementException` | Key unavailable (KMS, repository) |
| `StorageException` | Storage of erasures or audit |
| `ErasureIncompleteException` | Erasure not finished; `record()` gives the detail |

Messages contain neither personal values nor keys. Access control throws `AccessDeniedException` (`core.access.domain`), turned into a 403 by the starter in a web application.

## Tables

Script for PostgreSQL and H2 (`io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql`). Adapt the binary type for another database.

```sql
CREATE TABLE IF NOT EXISTS gdpr_subject_key (
    tenant      VARCHAR(128) NOT NULL,
    subject_id  VARCHAR(128) NOT NULL,
    wrapped_key BYTEA,
    erased      BOOLEAN      NOT NULL,
    PRIMARY KEY (tenant, subject_id)
);

CREATE TABLE IF NOT EXISTS gdpr_erasure (
    id           VARCHAR(36)   PRIMARY KEY,
    tenant       VARCHAR(128)  NOT NULL,
    subject_id   VARCHAR(128)  NOT NULL,
    status       VARCHAR(32)   NOT NULL,
    requested_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts     INTEGER       NOT NULL,
    failed_steps VARCHAR(1000) NOT NULL
);

CREATE TABLE IF NOT EXISTS gdpr_audit (
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    action      VARCHAR(32)  NOT NULL,
    tenant      VARCHAR(128) NOT NULL,
    subject_id  VARCHAR(128) NOT NULL,
    data_type   VARCHAR(256) NOT NULL,
    successful  BOOLEAN      NOT NULL
);
```

A person's tenant and identifier are limited to 128 characters.
