---
title: External keys (Vault, Azure, AWS, GCP)
description: Hand the master key or the encryption to an external system.
---

# External keys

**Why a KMS?** With the local provider, the master key sits in the application's configuration and memory. A KMS keeps it: it never leaves.

:::warning
None of these services has been verified in real conditions: the tests use test doubles.
:::

## Choosing a mode

| Mode | The KMS | The application | Available with |
|---|---|---|---|
| Envelope | Encrypts people's keys | Encrypts the data | Vault, Azure, AWS, GCP, local |
| Delegated | Holds one key per person and encrypts the data | Sends the values | Vault Transit |

Envelope mode allows caching and rotation with `KeyRotation`. Delegated mode never lets a data key leave Vault.

## HashiCorp Vault

Add `gdpr-provider-vault`.

```yaml
gdpr:
  vault:
    address: https://vault.example.com:8200
    token-file: /var/run/secrets/vault-token   # preferred over "token"
    mode: envelope        # or delegated
    key-name: gdpr        # Transit key, in envelope mode
    timeout: 5s
```

- The `transit` engine must be enabled; in `envelope` mode, the named key must **already exist**.
- `token-file` is re-read before every request, which suits Vault Agent.
- `delegated` mode requires a persistent key repository (JPA, JDBC or MongoDB). **Why?** Without a persistent erasure record, an erased person would get a key again after a restart.
- In `delegated` mode, each Transit key gets a random name (`gdpr-subject-<uuid>`), kept in the repository: it reveals nothing about the person. Keys created by an earlier version keep their name.

In delegated mode, the token must not be able to create a key by encrypting, otherwise an encryption running concurrently with an erasure could recreate it:

```hcl
path "transit/encrypt/gdpr-subject-*" { capabilities = ["update"] }
path "transit/decrypt/gdpr-subject-*" { capabilities = ["update"] }
path "transit/keys/gdpr-subject-*"    { capabilities = ["create", "read", "update", "delete"] }
path "transit/keys/gdpr-subject-*/config" { capabilities = ["update"] }
```

Examples: `examples/vault-postgres-jpa` and `examples/keycloak-vault-postgres-jpa` (delegated mode).

## Azure Key Vault

Add `gdpr-provider-azure` **and** `com.azure:azure-identity`.

```yaml
gdpr:
  azure:
    key-id: https://my-vault.vault.azure.net/keys/gdpr   # RSA key, without version
    timeout: 5s
```

Authentication: your `TokenCredential` bean, otherwise the default Azure credentials (managed identity included).

## AWS KMS

Add `gdpr-provider-aws`.

```yaml
gdpr:
  aws:
    key-id: alias/gdpr   # id, ARN or alias of a symmetric key
    timeout: 5s
```

Authentication: the SDK default credentials (IAM role).

## Google Cloud KMS

Add `gdpr-provider-gcp`.

```yaml
gdpr:
  gcp:
    key-name: projects/my-project/locations/europe-west1/keyRings/gdpr/cryptoKeys/gdpr
```

Authentication: *application default credentials*.

## One provider only

Configure **only one** of these solutions. For another system, implement `KeyManagementProvider` (envelope mode) or `SubjectCipher` (delegated mode) and declare it as a bean.

:::caution Changing provider
Keys already wrapped can only be read by the provider that created them. The library offers no tool to migrate from one provider to another.
:::
