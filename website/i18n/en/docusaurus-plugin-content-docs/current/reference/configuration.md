---
title: Configuration
description: All gdpr.* properties and replaceable beans.
---

# Configuration

## Properties

| Property | Default | Role |
|---|---|---|
| `gdpr.local.key-encryption-key` | — | 256-bit master key in Base64 |
| `gdpr.local.previous-key-encryption-keys` | `[]` | Old keys, during a rotation |
| `gdpr.blind-index.key` | — | HMAC key (256 bits minimum), enables search |
| `gdpr.blind-index.previous-keys` | `[]` | Old index keys |
| `gdpr.cache.time-to-live` | — | Key cache duration; absent = no cache |
| `gdpr.cache.maximum-size` | `1000` | Maximum number of cached keys |
| `gdpr.jpa.enabled` | `true` | Transparent encryption of JPA entities |
| `gdpr.mongodb.enabled` | `true` | Transparent encryption of documents |
| `gdpr.jpa.erase-fingerprints` | `true` | Removes fingerprints on erasure |
| `gdpr.mongodb.erase-fingerprints` | `true` | Removes fingerprints on erasure |
| `gdpr.purge.enabled` | `false` | Enables the purge of erased data |
| `gdpr.purge.delay` | `30d` | Delay after the erasure |
| `gdpr.purge.cron` | `0 0 3 * * *` | When the purge runs |
| `gdpr.audit.jdbc` | `false` | Audit into the `gdpr_audit` table; requires `gdpr.blind-index.key` |
| `gdpr.metrics.enabled` | `true` | `gdpr.operations` counter |
| `management.health.gdpr.enabled` | `true` | Health indicator |
| `gdpr.security.issuers[].uri` | — | Trusted JWT issuer |
| `gdpr.security.issuers[].tenant` | — | Tenant of that issuer |
| `gdpr.security.erasure-authority` | — | Authority required to erase (with the next one) |
| `gdpr.security.export-authority` | — | Authority required to export |
| `gdpr.vault.address` | — | Enables Vault |
| `gdpr.vault.token` / `token-file` | — | Token; prefer the file |
| `gdpr.vault.mode` | `envelope` | `envelope` or `delegated` |
| `gdpr.vault.key-name` | `gdpr` | Transit key in envelope mode |
| `gdpr.vault.timeout` | `5s` | Maximum delay |
| `gdpr.azure.key-id` / `timeout` | — / `5s` | Enables Azure Key Vault |
| `gdpr.aws.key-id` / `timeout` | — / `5s` | Enables AWS KMS |
| `gdpr.gcp.key-name` | — | Enables Google Cloud KMS |

## Beans to declare to extend or replace

| Type | Effect |
|---|---|
| `Gdpr` | Replaces the whole facade |
| `SubjectCipher` | Replaces all encryption |
| `CipherEngine` | Another local algorithm |
| `KeyManagementProvider` | Another key protection |
| `SubjectKeyRepository` | Another key storage |
| `ErasureRepository` | Another erasure storage |
| `DataSubjectResolver` | Another owner rule (only one) |
| `ValueCodec<T>` | New type |
| `ErasureStep` | Additional cleanup; to replace the starter's fingerprint erasure, name the bean `jpaFingerprintErasure` or `mongoFingerprintErasure` |
| `ErasedDataPurge` | Purge of erased data; to replace the starter's one, name the bean `jpaErasedDataPurge` or `mongoErasedDataPurge` |
| `AuditSink` | Audit destination (several allowed) |
| `PersonalDataSource` | Export source (several allowed) |
| `BlindIndexer` | Another fingerprint computation |
| `AccessPolicy` | Another access control; a refusal throws the core's `AccessDeniedException` |

## Choice of key storage

Your `SubjectKeyRepository` bean takes priority; otherwise JPA, then JDBC, MongoDB, R2DBC depending on what is present; failing that, memory (with a warning).
