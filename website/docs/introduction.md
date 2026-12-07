---
slug: /
title: Introduction
description: Ce que fait GDPR Shield, pourquoi l'utiliser et quand ne pas l'utiliser.
---

# GDPR Shield

GDPR Shield est une bibliothèque Java, avec ou sans Spring Boot, qui protège les données personnelles : elle **chiffre les champs sensibles**, avec **une clé par personne**, et permet de rendre les données d'une personne **illisibles** en détruisant sa clé.

:::warning État du projet
Version `0.1.0-SNAPSHOT` : non publiée sur Maven Central, sans licence choisie et sans audit de sécurité externe. La plupart des intégrations ne sont testées qu'avec des doublures. Lisez la [compatibilité](reference/compatibilite.md) avant tout usage réel.
:::

## Le problème

Une application stocke des e-mails, des noms, des adresses. Trois difficultés reviennent :

| Difficulté | Sans la bibliothèque | Avec GDPR Shield |
|---|---|---|
| Une base ou une sauvegarde fuit | Les valeurs sont lisibles | Les champs annotés sont chiffrés |
| Une personne demande l'effacement (article 17 du RGPD) | Il faut retrouver chaque copie, sauvegardes comprises | La destruction de sa clé rend ses valeurs chiffrées illisibles |
| Une personne demande une copie de ses données (articles 15 et 20) | Code d'export écrit à la main | `export` rassemble et déchiffre ses données |

## En trois lignes

Vous annotez les champs :

```java
@DataSubjectId("id")                              // à qui appartiennent les données
public class Customer {

    private Long id;

    @PersonalData(category = DataCategory.EMAIL)  // quoi protéger
    private String email;
}
```

Puis vous appelez la bibliothèque (avec JPA ou MongoDB, les deux premiers appels sont automatiques) :

```java
gdpr.protect(customer);           // avant d'enregistrer : email devient "gdpr:..."
gdpr.reveal(customer);            // après lecture : email redevient lisible
gdpr.forget(SubjectId.of("42"));  // effacement : plus jamais lisible
```

## Ce que la bibliothèque apporte

- Chiffrement AES-256-GCM champ par champ.
- Une clé de données par personne, elle-même chiffrée par une clé principale (locale, Vault, Azure, AWS ou GCP).
- Chiffrement transparent avec JPA / Hibernate, MongoDB et MyBatis.
- Effacement cryptographique avec trace et relance.
- Recherche exacte sur les données chiffrées, export, rétention, audit, migration des données existantes.
- Multi-tenant : deux clients peuvent avoir une personne `42` sans se mélanger.

## Ce qu'elle ne fait pas

- **Elle ne rend pas une application conforme au RGPD à elle seule.** La conformité est aussi juridique et organisationnelle (base légale, registre, contrats, information des personnes).
- Elle ne protège que les champs annotés.
- Elle ne supprime pas les lignes de la base : elle rend les valeurs illisibles.
- Elle ne permet ni tri ni recherche partielle sur les valeurs chiffrées.
- Elle ne protège pas les valeurs que l'application a déjà déchiffrées (logs, caches, exports).

## Par où commencer

1. [Les concepts](concepts.md) : cinq notions à connaître.
2. [L'installation](demarrage/installation.md).
3. Le démarrage rapide [en Java simple](demarrage/java.md) ou [avec Spring Boot](demarrage/spring-boot.md).

Vous utilisez un assistant de code ? Voir [Avec une IA](ia.md).
