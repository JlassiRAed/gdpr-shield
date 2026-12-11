---
title: With an AI
description: llms.txt and instructions to copy for coding assistants.
---

# Using GDPR Shield with an AI

A coding assistant does not know this library. Give it the documentation.

## Files for models

| File | Content | When |
|---|---|---|
| [llms.txt](pathname:///gdpr-shield/llms.txt) | Short index of the pages | The tool can open links |
| [llms-full.txt](pathname:///gdpr-shield/llms-full.txt) | The whole documentation in one file | To attach to the conversation |

They are generated from the **French** pages every time the site is built.

## Instructions for your project

Copy this block into `CLAUDE.md`, `AGENTS.md` or your tool's instruction file.

````markdown
## Personal data: GDPR Shield

- Dependency: io.github.jlassiraed:gdpr-spring-boot-starter:0.1.0-SNAPSHOT (not published: `mvn install` first). Java 23.
- Every personal field carries @PersonalData; the class carries @DataSubjectId("field") or a @BelongsToSubject field.
- A non-String field requires storedIn = "stringField". No primitive type, no final, no nested record.
- Wide encrypted columns (@Column(length = 512) or more). Never rename a protected field.
- Owner identifier assigned by the application before the write (no identity column).
- JPA, MongoDB, MyBatis: automatic encryption. JDBC, Redis, jOOQ, R2DBC: explicit protection.
- Never write a protected field with native SQL, a JPQL bulk update or a MongoDB partial update.
- Search: exact equality only, with indexedIn and gdpr.searchFingerprints.
- Erasure: gdpr.forget(subjectId); handle SubjectErasedException; add an ErasureStep for third-party systems (and for fingerprints outside JPA and MongoDB).
- The logged-in user is not necessarily the owner of the data.
- No key in the code; no personal data in logs.
- Do not invent any annotation, method or property: check the documentation.
````

## Prompts to copy

Attach `llms-full.txt`, then use one of these requests.

**Integrate the library**

```text
Based on the attached GDPR Shield documentation, add the library to my Spring Boot application.
List the dependencies, configuration and tables to create, and explain why for each step.
Use only what is in the documentation. Put no secret in the files.
```

**Annotate the entities**

```text
Analyse my entities and propose GDPR Shield annotations. Present a table: field, personal data
or not, annotation, column size, reason. Flag the queries that would bypass encryption.
Apply nothing before I approve.
```

**Prepare a migration**

```text
With the attached GDPR Shield documentation, prepare the migration of my clear data:
MigrationSource, MigrationCheckpoint, order of operations, simulation with scan and rollback plan.
```

**Review before production**

```text
Compare my project to the GDPR Shield pre-production checklist. For each point, answer met,
not met or impossible to verify, with the file and line.
```

:::caution
Never send an AI real personal data or real keys. Review the code it produces.
:::
