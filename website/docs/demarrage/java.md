---
title: Démarrage rapide en Java
description: Premier chiffrement et premier effacement sans Spring ni base de données.
---

# Démarrage rapide en Java

Objectif : chiffrer, relire puis effacer, sans Spring ni base. C'est le meilleur moyen de comprendre la mécanique. Code complet : [`examples/plain-java`](../exemples.md).

## Étape 1 : annoter la classe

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

| Élément | Pourquoi |
|---|---|
| `@DataSubjectId("id")` | Indique que le champ `id` identifie le propriétaire : la bibliothèque saura quelle clé utiliser |
| `@PersonalData` sur `email` | Un `String` est chiffré **sur place** |
| `storedIn = "encryptedBirthDate"` | Une date ne peut pas contenir du texte chiffré : il va dans un champ `String` voisin |

## Étape 2 : assembler la bibliothèque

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

| Pièce | Rôle | En production |
|---|---|---|
| `AesGcmCipherEngine` | Chiffre les valeurs | Identique |
| `LocalKeyManagementProvider` | Protège les clés des personnes avec la clé principale | De préférence un KMS |
| `InMemorySubjectKeyRepository` | Stocke les clés chiffrées | **Un dépôt persistant**, sinon tout est perdu au redémarrage |
| `InMemoryErasureRepository` | Garde les demandes d'effacement | Un dépôt persistant |

## Étape 3 : protéger

```java
Customer customer = new Customer(1, "jane@example.com", LocalDate.of(1990, 5, 17));

gdpr.protect(customer);
// email              = gdpr:...
// birthDate          = null
// encryptedBirthDate = gdpr:...
```

**Pourquoi `birthDate` vaut-il `null` ?** La valeur est *déplacée* dans le champ chiffré, pour qu'elle ne puisse pas être enregistrée en clair. `protect` modifie l'objet reçu et renvoie la même instance. C'est cet état qu'on enregistre.

## Étape 4 : relire

```java
gdpr.reveal(customer);
// email = jane@example.com, birthDate = 1990-05-17
```

## Étape 5 : effacer

```java
gdpr.protect(customer);
gdpr.forget(SubjectId.of("1"));
gdpr.reveal(customer);   // lève SubjectErasedException
```

La clé de la personne `1` est détruite. L'objet chiffré existe toujours, mais il est illisible pour toujours, et la bibliothèque refuse de créer une nouvelle clé pour cette personne.

## Lancer l'exemple

```bash
mvn install
mvn -f examples/plain-java/pom.xml compile exec:java
```

Suite : [avec Spring Boot](spring-boot.md).
