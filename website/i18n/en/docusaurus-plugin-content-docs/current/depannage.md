---
title: Troubleshooting
description: Common errors, causes and solutions.
---

# Troubleshooting

| Symptom | Cause | Solution |
|---|---|---|
| `Set gdpr.local.key-encryption-key ...` at startup | No key and no KMS | Set the property or declare a `KeyManagementProvider` |
| `gdpr.local.key-encryption-key is not valid Base64` | Badly encoded value | Generate the key again |
| `The key encryption key must be 256 bits long` | Wrong length | Use 32 bytes |
| `GDPR Shield keeps keys in memory` | No persistent repository | Add JPA, JDBC or MongoDB |
| `No data subject can be determined` | Unknown owner | See [Owner](guide/proprietaire.md); check the identifier is not null |
| `@DataSubjectId` ignored | A `DataSubjectResolver` or `SubjectContext` bean replaces it | Remove the bean or extend it |
| `... is not a String and needs storedIn` | Non-text type | Add a companion field |
| `... has searchable fields: configure a blind indexer` | No index key | Set `gdpr.blind-index.key` |
| `The value of field X belongs to another field` | Renamed field or copied value | Go back to the old name; to rename, decrypt then re-encrypt |
| Length error on insert | Column too narrow | `@Column(length = 512)` or more |
| Clear values in the database | Query bypassing the interception | See [the bypasses](securite.md#possible-bypasses) |
| `Decryption failed: wrong key or altered data` | Wrong owner, modified data | Check the `SubjectId` and tenant |
| `Cannot unwrap the data key` | Master key changed | Add the old one to `previous-key-encryption-keys` |
| `gdpr.vault.mode=delegated needs a persistent SubjectKeyRepository` | No database | Add a persistent repository |
| `gdpr.audit.jdbc needs gdpr.blind-index.key` | JDBC audit without a blind index key | Set `gdpr.blind-index.key` |
| Azure not activated | `azure-identity` missing | Add the dependency |
| Table `gdpr_...` not found | Schema not created | See [the tables](reference/api.md#tables) |
