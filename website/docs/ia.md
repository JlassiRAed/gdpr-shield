---
title: Avec une IA
description: llms.txt et instructions à copier pour les assistants de code.
---

# Utiliser GDPR Shield avec une IA

Un assistant de code ne connaît pas cette bibliothèque. Donnez-lui sa documentation.

## Fichiers pour les modèles

| Fichier | Contenu | Quand |
|---|---|---|
| [llms.txt](pathname:///gdpr-shield/llms.txt) | Index court des pages | L'outil peut ouvrir des liens |
| [llms-full.txt](pathname:///gdpr-shield/llms-full.txt) | Toute la documentation en un fichier | À joindre à la conversation |

Ils sont générés à partir de ces pages à chaque construction du site.

## Instructions pour votre projet

Copiez ce bloc dans `CLAUDE.md`, `AGENTS.md` ou le fichier d'instructions de votre outil.

````markdown
## Données personnelles : GDPR Shield

- Dépendance : io.github.jlassiraed:gdpr-spring-boot-starter:0.1.0-SNAPSHOT (non publiée : `mvn install` d'abord). Java 23.
- Tout champ personnel porte @PersonalData ; la classe porte @DataSubjectId("champ") ou un champ @BelongsToSubject.
- Un champ non String exige storedIn = "champString". Pas de type primitif, ni final, ni record imbriqué.
- Colonnes chiffrées larges (@Column(length = 512) ou plus). Ne jamais renommer un champ protégé.
- Identifiant du propriétaire attribué par l'application avant l'écriture (pas de colonne d'identité).
- JPA, MongoDB, MyBatis : chiffrement automatique. JDBC, Redis, jOOQ, R2DBC : protection explicite.
- Ne jamais écrire un champ protégé par SQL natif, mise à jour JPQL en masse ou mise à jour partielle MongoDB.
- Recherche : égalité exacte seulement, avec indexedIn et gdpr.searchFingerprints.
- Effacement : gdpr.forget(subjectId) ; gérer SubjectErasedException ; ajouter un ErasureStep pour les systèmes tiers (et pour les empreintes hors JPA et MongoDB).
- L'utilisateur connecté n'est pas forcément le propriétaire des données.
- Aucune clé dans le code ; aucune donnée personnelle dans les logs.
- N'invente aucune annotation, méthode ou propriété : vérifie dans la documentation.
````

## Requêtes à copier

Joignez `llms-full.txt`, puis utilisez l'une de ces demandes.

**Intégrer la bibliothèque**

```text
À partir de la documentation GDPR Shield jointe, ajoute la bibliothèque à mon application Spring Boot.
Indique les dépendances, la configuration et les tables à créer, et explique pourquoi chaque étape.
N'utilise que ce qui figure dans la documentation. Ne mets aucun secret dans les fichiers.
```

**Annoter les entités**

```text
Analyse mes entités et propose les annotations GDPR Shield. Présente un tableau : champ, donnée
personnelle ou non, annotation, taille de colonne, raison. Signale les requêtes qui contourneraient
le chiffrement. N'applique rien avant ma validation.
```

**Préparer une migration**

```text
Avec la documentation GDPR Shield jointe, prépare la migration de mes données en clair :
MigrationSource, MigrationCheckpoint, ordre des opérations, simulation avec scan et plan de retour arrière.
```

**Relire avant production**

```text
Compare mon projet à la liste de contrôle avant production de GDPR Shield. Pour chaque point,
réponds respecté, non respecté ou impossible à vérifier, avec le fichier et la ligne.
```

:::caution
N'envoyez jamais à une IA de vraies données personnelles ni de vraies clés. Relisez le code produit.
:::
