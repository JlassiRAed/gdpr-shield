---
title: Clés externes (Vault, Azure, AWS, GCP)
description: Confier la clé principale ou le chiffrement à un système externe.
---

# Clés externes

**Pourquoi un KMS ?** Avec le fournisseur local, la clé principale est dans la configuration et la mémoire de l'application. Un KMS la garde : elle n'en sort jamais.

:::warning
Aucun de ces services n'a été vérifié en conditions réelles : les tests utilisent des doublures.
:::

## Choisir un mode

| Mode | Le KMS | L'application | Disponible avec |
|---|---|---|---|
| Enveloppe | Chiffre les clés des personnes | Chiffre les données | Vault, Azure, AWS, GCP, local |
| Délégué | Détient une clé par personne et chiffre les données | Envoie les valeurs | Vault Transit |

Le mode enveloppe permet le cache et la rotation par `KeyRotation`. Le mode délégué ne laisse jamais une clé de données sortir de Vault.

## HashiCorp Vault

Ajoutez `gdpr-provider-vault`.

```yaml
gdpr:
  vault:
    address: https://vault.example.com:8200
    token-file: /var/run/secrets/vault-token   # préféré à "token"
    mode: envelope        # ou delegated
    key-name: gdpr        # clé Transit, en mode envelope
    timeout: 5s
```

- Le moteur `transit` doit être activé ; en mode `envelope`, la clé nommée doit **déjà exister**.
- `token-file` est relu avant chaque requête, ce qui convient à Vault Agent.
- Le mode `delegated` exige un dépôt de clés persistant (JPA, JDBC ou MongoDB). **Pourquoi ?** Sans trace d'effacement persistante, une personne effacée retrouverait une clé après un redémarrage.
- En mode `delegated`, chaque clé Transit reçoit un nom aléatoire (`gdpr-subject-<uuid>`), conservé dans le dépôt : il ne révèle rien de la personne. Les clés créées par une version précédente gardent leur nom.

En mode délégué, le jeton ne doit pas pouvoir créer une clé en chiffrant, sinon un chiffrement concurrent d'un effacement pourrait la recréer :

```hcl
path "transit/encrypt/gdpr-subject-*" { capabilities = ["update"] }
path "transit/decrypt/gdpr-subject-*" { capabilities = ["update"] }
path "transit/keys/gdpr-subject-*"    { capabilities = ["create", "read", "update", "delete"] }
path "transit/keys/gdpr-subject-*/config" { capabilities = ["update"] }
```

Exemples : `examples/vault-postgres-jpa` et `examples/keycloak-vault-postgres-jpa` (mode délégué).

## Azure Key Vault

Ajoutez `gdpr-provider-azure` **et** `com.azure:azure-identity`.

```yaml
gdpr:
  azure:
    key-id: https://my-vault.vault.azure.net/keys/gdpr   # clé RSA, sans version
    timeout: 5s
```

Authentification : votre bean `TokenCredential`, sinon les identifiants Azure par défaut (identité managée comprise).

## AWS KMS

Ajoutez `gdpr-provider-aws`.

```yaml
gdpr:
  aws:
    key-id: alias/gdpr   # identifiant, ARN ou alias d'une clé symétrique
    timeout: 5s
```

Authentification : identifiants par défaut du SDK (rôle IAM).

## Google Cloud KMS

Ajoutez `gdpr-provider-gcp`.

```yaml
gdpr:
  gcp:
    key-name: projects/mon-projet/locations/europe-west1/keyRings/gdpr/cryptoKeys/gdpr
```

Authentification : *application default credentials*.

## Un seul fournisseur

Configurez **une seule** de ces solutions. Pour un autre système, implémentez `KeyManagementProvider` (mode enveloppe) ou `SubjectCipher` (mode délégué) et déclarez-le comme bean.

:::caution Changer de fournisseur
Les clés déjà enveloppées ne sont lisibles que par le fournisseur qui les a créées. La bibliothèque n'offre pas d'outil de migration d'un fournisseur à un autre.
:::
