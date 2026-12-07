---
title: Installation
description: Prérequis, construction locale et dépendances Maven.
---

# Installation

## Prérequis

| Outil | Version | Pourquoi |
|---|---|---|
| JDK | 23 ou plus | La bibliothèque est compilée pour Java 23 |
| Maven | 3.9 testé | Construction du projet |
| Docker | facultatif | Seulement pour lancer les exemples avec une base réelle |

## Étape 1 : construire la bibliothèque

Elle n'est pas encore publiée : installez-la dans votre dépôt Maven local.

```bash
mvn install
```

**Pourquoi ?** Sans cela, Maven ne trouve pas les artefacts `io.github.jlassiraed` et la construction de votre application échoue.

## Étape 2 : choisir la dépendance

### Application Spring Boot

```xml
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Le starter contient le cœur, le chiffrement, le fournisseur de clés local, les adaptateurs JPA, JDBC et MongoDB, Spring Security, Actuator et l'export JSON. Chaque partie ne s'active que si la technologie correspondante est présente dans l'application.

### Java sans Spring

```xml
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-core</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-crypto</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-provider-local</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

| Module | Rôle |
|---|---|
| `gdpr-core` | Annotations, règles et API (JDK seulement) |
| `gdpr-crypto` | AES-256-GCM et empreintes de recherche |
| `gdpr-provider-local` | Clé principale détenue par l'application, dépôts en mémoire |

### Modules à ajouter à la demande

`gdpr-adapter-r2dbc`, `gdpr-adapter-mybatis`, `gdpr-adapter-jooq`, `gdpr-provider-vault`, `gdpr-provider-azure`, `gdpr-provider-aws`, `gdpr-provider-gcp`.

## Étape 3 : créer une clé principale

Une clé de **256 bits**, encodée en Base64.

```bash
# Linux, macOS, Git Bash
openssl rand -base64 32
```

```powershell
# Windows PowerShell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

Placez-la dans la variable d'environnement `GDPR_KEY_ENCRYPTION_KEY`.

:::danger
- **Perdre cette clé rend toutes les données illisibles.** Sauvegardez-la séparément de la base.
- Ne la mettez jamais dans le dépôt Git.
- En production, préférez un [KMS](../integrations/kms.md).
:::
