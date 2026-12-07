---
slug: /
title: Introduction
description: What GDPR Shield does, why to use it and when not to.
---

# GDPR Shield

GDPR Shield is a Java library, with or without Spring Boot, that protects personal data: it **encrypts sensitive fields**, with **one key per person**, and can make a person's data **unreadable** by destroying their key.

:::warning Project status
Version `0.1.0-SNAPSHOT`: not published on Maven Central, no license chosen yet and no external security audit. Most integrations are tested only against test doubles. Read [compatibility](reference/compatibilite.md) before any real use.
:::

## The problem

An application stores e-mails, names, addresses. Three difficulties keep coming back:

| Difficulty | Without the library | With GDPR Shield |
|---|---|---|
| A database or a backup leaks | Values are readable | Annotated fields are encrypted |
| A person asks for erasure (GDPR article 17) | Every copy must be found, backups included | Destroying their key makes their encrypted values unreadable |
| A person asks for a copy of their data (articles 15 and 20) | Hand-written export code | `export` collects and decrypts their data |

## In three lines

You annotate the fields:

```java
@DataSubjectId("id")                              // who the data belongs to
public class Customer {

    private Long id;

    @PersonalData(category = DataCategory.EMAIL)  // what to protect
    private String email;
}
```

Then you call the library (with JPA or MongoDB, the first two calls are automatic):

```java
gdpr.protect(customer);           // before saving: email becomes "gdpr:..."
gdpr.reveal(customer);            // after reading: email is readable again
gdpr.forget(SubjectId.of("42"));  // erasure: never readable again
```

## What the library provides

- Field-by-field AES-256-GCM encryption.
- One data key per person, itself encrypted by a master key (local, Vault, Azure, AWS or GCP).
- Transparent encryption with JPA / Hibernate, MongoDB and MyBatis.
- Cryptographic erasure with a record and retries.
- Exact search on encrypted data, export, retention, audit, migration of existing data.
- Multi-tenancy: two customers can each have a person `42` without mixing them up.

## What it does not do

- **It does not make an application GDPR compliant on its own.** Compliance is also legal and organisational (legal basis, records of processing, contracts, informing people).
- It only protects annotated fields.
- It does not delete database rows: it makes values unreadable.
- It allows neither sorting nor partial search on encrypted values.
- It does not protect values the application has already decrypted (logs, caches, exports).

## Where to start

1. [Concepts](concepts.md): five notions to know.
2. [Installation](demarrage/installation.md).
3. The quick start [in plain Java](demarrage/java.md) or [with Spring Boot](demarrage/spring-boot.md).

Using a coding assistant? See [With an AI](ia.md).
