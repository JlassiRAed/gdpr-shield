---
title: Identifier le propriétaire
description: Comment la bibliothèque choisit la clé à utiliser.
---

# Identifier le propriétaire des données

Pour chiffrer, la bibliothèque doit savoir **quelle clé** utiliser. Sans propriétaire, rien n'est chiffré et `SubjectResolutionException` est levée.

| Besoin | Moyen |
|---|---|
| Le donner explicitement | `gdpr.protect(entity, subjectId)` |
| Le lire dans l'objet | `@DataSubjectId("id")` |
| Le lire dans un objet référencé | `@BelongsToSubject` |
| Utiliser un contexte courant | `SubjectContext` |
| Autre règle | Implémenter `DataSubjectResolver` |

## Explicitement

```java
SubjectId owner = SubjectId.of(order.getCustomerId());
gdpr.protect(order, owner);
gdpr.reveal(order, owner);
```

C'est le plus clair quand l'objet ne porte pas l'identifiant.

## Avec un contexte

Utile quand tout un traitement concerne la même personne.

```java
@Configuration
class SubjectConfiguration {

    @Bean
    SubjectContext subjectContext() {
        return new SubjectContext();
    }
}
```

```java
context.callAs(SubjectId.of("42"), () -> gdpr.protect(document));
```

Le contexte est lié au thread courant : il ne suit pas un changement de thread (`@Async`, code réactif).

## Résolveur personnalisé

```java
@Bean
DataSubjectResolver subjectResolver() {
    return entity -> entity instanceof Order order
            ? Optional.of(SubjectId.of(order.getCustomerId()))
            : Optional.empty();
}
```

:::caution Un seul résolveur actif
Déclarer ce bean (ou un `SubjectContext`) **remplace** la lecture de `@DataSubjectId` et `@BelongsToSubject`. Sans Spring : `builder.subjectResolver(...)`.
:::

## L'identifiant doit exister avant l'écriture

Avec JPA ou MongoDB, le chiffrement a lieu juste avant l'insertion. Un identifiant généré par la base (colonne d'identité) n'existe pas encore : attribuez-le dans l'application, par exemple avec un `UUID`.
