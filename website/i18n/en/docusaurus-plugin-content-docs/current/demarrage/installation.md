---
title: Installation
description: Prerequisites, local build and Maven dependencies.
---

# Installation

## Prerequisites

| Tool | Version | Why |
|---|---|---|
| JDK | 23 or later | The library is compiled for Java 23 |
| Maven | 3.9 tested | Building the project |
| Docker | optional | Only to run the examples against a real database |

## Step 1: build the library

It is not published yet: install it into your local Maven repository.

```bash
mvn install
```

**Why?** Without this, Maven cannot find the `io.github.jlassiraed` artifacts and your application build fails.

## Step 2: choose the dependency

### Spring Boot application

```xml
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

The starter contains the core, encryption, the local key provider, the JPA, JDBC and MongoDB adapters, Spring Security, Actuator and JSON export. Each part is activated only if the matching technology is present in the application.

### Java without Spring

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

| Module | Role |
|---|---|
| `gdpr-core` | Annotations, rules and API (JDK only) |
| `gdpr-crypto` | AES-256-GCM and search fingerprints |
| `gdpr-provider-local` | Master key held by the application, in-memory repositories |

### Modules to add on demand

`gdpr-adapter-r2dbc`, `gdpr-adapter-mybatis`, `gdpr-adapter-jooq`, `gdpr-provider-vault`, `gdpr-provider-azure`, `gdpr-provider-aws`, `gdpr-provider-gcp`.

## Step 3: create a master key

A **256-bit** key, Base64 encoded.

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

Put it in the `GDPR_KEY_ENCRYPTION_KEY` environment variable.

:::danger
- **Losing this key makes all data unreadable.** Back it up separately from the database.
- Never commit it to Git.
- In production, prefer a [KMS](../integrations/kms.md).
:::
