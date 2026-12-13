---
title: Configuration
description: Toutes les propriétés gdpr.* et les beans remplaçables.
---

# Configuration

## Propriétés

| Propriété | Défaut | Rôle |
|---|---|---|
| `gdpr.local.key-encryption-key` | — | Clé principale de 256 bits en Base64 |
| `gdpr.local.previous-key-encryption-keys` | `[]` | Anciennes clés, pendant une rotation |
| `gdpr.blind-index.key` | — | Clé HMAC (256 bits minimum), active la recherche |
| `gdpr.blind-index.previous-keys` | `[]` | Anciennes clés d'index |
| `gdpr.cache.time-to-live` | — | Durée du cache des clés ; absent = pas de cache |
| `gdpr.cache.maximum-size` | `1000` | Nombre maximal de clés en cache |
| `gdpr.jpa.enabled` | `true` | Chiffrement transparent des entités JPA |
| `gdpr.mongodb.enabled` | `true` | Chiffrement transparent des documents |
| `gdpr.jpa.erase-fingerprints` | `true` | Supprime les empreintes à l'effacement |
| `gdpr.mongodb.erase-fingerprints` | `true` | Supprime les empreintes à l'effacement |
| `gdpr.purge.enabled` | `false` | Active la purge des données effacées |
| `gdpr.purge.delay` | `30d` | Délai après l'effacement |
| `gdpr.purge.cron` | `0 0 3 * * *` | Moment de la purge |
| `gdpr.audit.jdbc` | `false` | Audit dans la table `gdpr_audit` ; exige `gdpr.blind-index.key` |
| `gdpr.metrics.enabled` | `true` | Compteur `gdpr.operations` |
| `management.health.gdpr.enabled` | `true` | Indicateur de santé |
| `gdpr.security.issuers[].uri` | — | Émetteur JWT de confiance |
| `gdpr.security.issuers[].tenant` | — | Tenant de cet émetteur |
| `gdpr.security.erasure-authority` | — | Autorité requise pour effacer (avec la suivante) |
| `gdpr.security.export-authority` | — | Autorité requise pour exporter |
| `gdpr.vault.address` | — | Active Vault |
| `gdpr.vault.token` / `token-file` | — | Jeton ; préférez le fichier |
| `gdpr.vault.mode` | `envelope` | `envelope` ou `delegated` |
| `gdpr.vault.key-name` | `gdpr` | Clé Transit en mode enveloppe |
| `gdpr.vault.timeout` | `5s` | Délai maximal |
| `gdpr.azure.key-id` / `timeout` | — / `5s` | Active Azure Key Vault |
| `gdpr.aws.key-id` / `timeout` | — / `5s` | Active AWS KMS |
| `gdpr.gcp.key-name` | — | Active Google Cloud KMS |

## Beans à déclarer pour étendre ou remplacer

| Type | Effet |
|---|---|
| `Gdpr` | Remplace toute la façade |
| `SubjectCipher` | Remplace tout le chiffrement |
| `CipherEngine` | Autre algorithme local |
| `KeyManagementProvider` | Autre protection des clés |
| `SubjectKeyRepository` | Autre stockage des clés |
| `ErasureRepository` | Autre stockage des effacements |
| `DataSubjectResolver` | Autre règle de propriétaire (un seul) |
| `ValueCodec<T>` | Nouveau type |
| `ErasureStep` | Nettoyage supplémentaire ; pour remplacer la suppression des empreintes du starter, nommez le bean `jpaFingerprintErasure` ou `mongoFingerprintErasure` |
| `ErasedDataPurge` | Purge des données effacées ; pour remplacer celle du starter, nommez le bean `jpaErasedDataPurge` ou `mongoErasedDataPurge` |
| `AuditSink` | Destination d'audit (plusieurs possibles) |
| `PersonalDataSource` | Source d'export (plusieurs possibles) |
| `BlindIndexer` | Autre calcul d'empreinte |
| `AccessPolicy` | Autre contrôle d'accès ; un refus lève `AccessDeniedException` du cœur |

## Choix du stockage des clés

Votre bean `SubjectKeyRepository` est prioritaire ; sinon JPA, puis JDBC, MongoDB, R2DBC selon ce qui est présent ; à défaut, la mémoire (avec avertissement).
