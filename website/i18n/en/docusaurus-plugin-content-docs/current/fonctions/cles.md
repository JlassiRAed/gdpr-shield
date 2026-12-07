---
title: Key cache and rotation
description: Reduce KMS calls and change the master key.
---

# Key cache and rotation

## Key cache

Disabled by default. It avoids calling the KMS on every operation.

```yaml
gdpr:
  cache:
    time-to-live: 5m
    maximum-size: 1000
```

**The trade-off:** decrypted keys stay in memory for that duration. An erasure still takes effect immediately, because the record is re-read from the repository on every operation. Irrelevant in delegated mode.

## Master key rotation

Data is not re-encrypted: only people's keys are rewrapped. Envelope mode only.

**Step 1**: configure the new key and keep the old one for reading.

```yaml
gdpr:
  local:
    key-encryption-key: ${NEW_KEY}
    previous-key-encryption-keys:
      - ${OLD_KEY}
```

**Step 2**: rewrap.

```java
long rewrapped = new KeyRotation(keyManagementProvider, rotatableKeyRepository).rewrapAll();
```

The JPA, JDBC, MongoDB and in-memory repositories implement `RotatableKeyRepository`; R2DBC does not allow it.

**Step 3**: verify, then remove the old key. Removing it too early makes data unreadable.

An erasure happening during rotation always wins.

With Azure, AWS, GCP or Vault, the new key version is created in the service; check its documentation before disabling an old version.
