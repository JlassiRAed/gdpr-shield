---
title: API, exceptions et tables
description: Opérations de Gdpr, exceptions et schémas SQL.
---

# API, exceptions et tables

## `Gdpr`

`Gdpr` réunit trois interfaces : `DataProtection`, `SubjectErasure` et `SubjectExport`. Un composant qui n'a besoin que d'une partie peut dépendre de l'interface correspondante.

| Méthode | Rôle |
|---|---|
| `protect(entity, subjectId)` / `protect(entity)` | Chiffre, modifie et renvoie la même instance |
| `reveal(entity, subjectId)` / `reveal(entity)` | Déchiffre |
| `hasPersonalData(type)` | La classe a-t-elle quelque chose à chiffrer ? |
| `isProtected(entity)` | Aucune valeur en clair dans les champs à chiffrer ? |
| `validate(type)` | Vérifie les annotations sans toucher aux données |
| `personalData(entity)` | Valeurs personnelles actuelles de l'objet |
| `searchFingerprints(tenant, type, field, value)` | Empreintes à rechercher |
| `forget(subjectId)` | Efface |
| `retryErasures()` | Relance les effacements inachevés |
| `export(subjectId)` | Flux des données en clair |

`protect` et `reveal` sont **tout ou rien** : en cas d'erreur, l'objet reste inchangé. Chiffrer deux fois n'a pas d'effet.

## Exceptions

Les erreurs fonctionnelles héritent de `GdprException`.

| Exception | Cause |
|---|---|
| `InvalidMappingException` | Annotations incorrectes |
| `SubjectResolutionException` | Propriétaire introuvable ou ambigu |
| `SubjectErasedException` | La personne a été effacée |
| `CryptoException` | Chiffrement ou déchiffrement impossible, donnée altérée |
| `KeyManagementException` | Clé indisponible (KMS, dépôt) |
| `StorageException` | Stockage des effacements ou de l'audit |
| `ErasureIncompleteException` | Effacement non terminé ; `record()` donne le détail |

Les messages ne contiennent ni valeur personnelle ni clé. Le contrôle d'accès lève `AccessDeniedException` (`core.access.domain`), traduite en 403 par le starter dans une application web.

## Tables

Script pour PostgreSQL et H2 (`io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql`). Adaptez le type binaire pour une autre base.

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

Le tenant et l'identifiant d'une personne sont limités à 128 caractères.
