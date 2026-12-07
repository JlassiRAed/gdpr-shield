---
title: Quick start in Java
description: First encryption and first erasure without Spring or a database.
---

# Quick start in Java

Goal: encrypt, read back then erase, without Spring or a database. This is the best way to understand the mechanics. Full code: [`examples/plain-java`](../exemples.md).

## Step 1: annotate the class

```java
import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import java.time.LocalDate;

@DataSubjectId("id")
final class Customer {

    final long id;

    @PersonalData(category = DataCategory.EMAIL)
    String email;

    @PersonalData(storedIn = "encryptedBirthDate")
    LocalDate birthDate;

    String encryptedBirthDate;

    Customer(long id, String email, LocalDate birthDate) {
        this.id = id;
        this.email = email;
        this.birthDate = birthDate;
    }
}
```

| Element | Why |
|---|---|
| `@DataSubjectId("id")` | Says the `id` field identifies the owner: the library knows which key to use |
| `@PersonalData` on `email` | A `String` is encrypted **in place** |
| `storedIn = "encryptedBirthDate"` | A date cannot hold encrypted text: it goes into a neighbouring `String` field |

## Step 2: assemble the library

```java
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import java.util.Base64;

byte[] keyEncryptionKey = Base64.getDecoder().decode(System.getenv("GDPR_KEY_ENCRYPTION_KEY"));

Gdpr gdpr = DefaultGdpr.builder(
                new EnvelopeSubjectCipher(
                        new AesGcmCipherEngine(),
                        new LocalKeyManagementProvider(keyEncryptionKey),
                        new InMemorySubjectKeyRepository()),
                new InMemoryErasureRepository())
        .build();
```

| Piece | Role | In production |
|---|---|---|
| `AesGcmCipherEngine` | Encrypts values | Same |
| `LocalKeyManagementProvider` | Protects people's keys with the master key | Preferably a KMS |
| `InMemorySubjectKeyRepository` | Stores encrypted keys | **A persistent repository**, otherwise everything is lost on restart |
| `InMemoryErasureRepository` | Keeps erasure requests | A persistent repository |

## Step 3: protect

```java
Customer customer = new Customer(1, "jane@example.com", LocalDate.of(1990, 5, 17));

gdpr.protect(customer);
// email              = gdpr:...
// birthDate          = null
// encryptedBirthDate = gdpr:...
```

**Why is `birthDate` `null`?** The value is *moved* into the encrypted field, so it cannot be saved in clear. `protect` modifies the object it receives and returns the same instance. This is the state you save.

## Step 4: read back

```java
gdpr.reveal(customer);
// email = jane@example.com, birthDate = 1990-05-17
```

## Step 5: erase

```java
gdpr.protect(customer);
gdpr.forget(SubjectId.of("1"));
gdpr.reveal(customer);   // throws SubjectErasedException
```

The key of person `1` is destroyed. The encrypted object still exists, but it is unreadable forever, and the library refuses to create a new key for this person.

## Run the example

```bash
mvn install
mvn -f examples/plain-java/pom.xml compile exec:java
```

Next: [with Spring Boot](spring-boot.md).
