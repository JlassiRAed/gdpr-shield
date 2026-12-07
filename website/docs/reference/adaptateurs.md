---
title: Architecture et adaptateurs
description: Architecture hexagonale et écriture d'un adaptateur.
---

# Architecture et adaptateurs

La bibliothèque suit une architecture hexagonale : le cœur ne dépend que du JDK, et chaque technologie est un adaptateur.

| Modules | Rôle |
|---|---|
| `gdpr-core` | Domaine, interfaces et cas d'usage |
| `gdpr-crypto` | AES-256-GCM et HMAC |
| `gdpr-provider-{local,vault,azure,aws,gcp}` | Protection des clés |
| `gdpr-adapter-{jpa,jdbc,mongodb,r2dbc,mybatis,jooq}` | Persistance |
| `gdpr-security-spring` | Utilisateur connecté et contrôle d'accès |
| `gdpr-export-json`, `gdpr-actuator` | Export JSON, métriques et santé |
| `gdpr-spring-boot-autoconfigure`, `gdpr-spring-boot-starter` | Assemblage Spring Boot |

## Écrire un adaptateur

Un adaptateur remplit un ou deux rôles distincts.

### Rôle 1 : protéger les objets de l'application

1. Ignorer les classes pour lesquelles `gdpr.hasPersonalData(type)` est faux.
2. Avant l'écriture : `gdpr.protect(entity)`, écrire, puis `gdpr.reveal(entity)` dans un `finally`.
3. Après la lecture : `gdpr.reveal(entity)`.
4. Ne jamais écrire si `protect` a échoué.
5. Documenter les opérations qui contournent l'interception.

### Rôle 2 : stocker les clés

Implémentez `SubjectKeyRepository` : une seule clé par personne même en concurrence, isolation des tenants, trace définitive des effacements, aucune donnée personnelle dans les erreurs.

Vérifiez-le avec le test de contrat commun, publié dans le `test-jar` de `gdpr-core` :

```java
class MySubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    @Override
    protected SubjectKeyRepository newRepository() {
        return new MySubjectKeyRepository(emptyStore());
    }
}
```

Déclarez ensuite l'implémentation comme bean Spring.
