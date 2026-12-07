---
title: Annotations
description: PersonalData, DataSubjectId, BelongsToSubject, ProtectNested et RetentionPeriod.
---

# Annotations

## `@PersonalData`

Marque un champ qui contient une donnée personnelle.

| Attribut | Défaut | Rôle |
|---|---|---|
| `category` | `CUSTOM` | `EMAIL`, `PHONE`, `NAME`, `ADDRESS`, `CUSTOM` ; sert à l'inventaire |
| `purpose` | `""` | Raison du traitement ; documentation, reprise par l'inventaire |
| `encrypted` | `true` | `false` : exportée, soumise à la rétention et inventoriée, mais gardée en clair |
| `storedIn` | `""` | Champ `String` recevant la valeur chiffrée ; obligatoire si le champ n'est pas un `String` |
| `indexedIn` | `""` | Champ `String` recevant une empreinte pour la [recherche exacte](../fonctions/recherche.md) |
| `paddedTo` | `0` | Complète la valeur à un multiple de N octets pour masquer sa longueur |

```java
@PersonalData(category = DataCategory.NAME, purpose = "facturation", paddedTo = 32)
private String fullName;

@PersonalData(encrypted = false, purpose = "statistiques")
private String city;
```

### Chiffrer sur place ou avec `storedIn`

| | Sur place | Avec `storedIn` |
|---|---|---|
| Type du champ | `String` | Tout type pris en charge |
| Après `protect` | Le champ contient `gdpr:...` | Le champ vaut `null`, le compagnon contient `gdpr:...` |
| Après `reveal` | La valeur revient | La valeur revient, le compagnon est vidé |

:::caution
Avec `storedIn`, rappelez toujours `protect` avant d'enregistrer un objet que vous venez de relire.
:::

## `@DataSubjectId`

Sur la classe : nomme le champ qui identifie le propriétaire.

```java
@DataSubjectId("id")                              // tenant "default"
@DataSubjectId(value = "id", tenant = "tenant")   // multi-tenant
```

Les champs nommés doivent être des `String`, des nombres ou des `UUID`. Un tenant déclaré mais vide ne retombe jamais sur `default` : le propriétaire est considéré inconnu.

## `@BelongsToSubject`

Pour un objet qui n'a pas lui-même l'identifiant, mais qui référence son propriétaire.

```java
class Invoice {

    @BelongsToSubject
    private Customer customer;     // Customer porte @DataSubjectId

    @PersonalData(category = DataCategory.ADDRESS)
    private String billingAddress;
}
```

Un seul champ `@BelongsToSubject` par classe.

## `@ProtectNested`

Demande de protéger aussi les objets contenus dans un champ (objet, collection, tableau ou `Map`), **avec la clé de la même personne**.

```java
@ProtectNested
private List<Address> addresses;
```

**Pourquoi explicite ?** Pour éviter de parcourir par surprise tout un graphe d'objets. Les objets imbriqués doivent être modifiables : les `record` sont refusés.

## `@RetentionPeriod`

Durée de conservation au format ISO-8601 (`P3Y`, `P6M`). Voir [Rétention](../fonctions/retention.md).

```java
@PersonalData
@RetentionPeriod("P3Y")
private String phone;
```

## Règles vérifiées

Un champ chiffré ne peut être ni `static`, ni `final`, ni d'un type primitif. Le champ nommé par `storedIn` ou `indexedIn` doit exister, être un `String` sans `@PersonalData`, et ne servir qu'une fois. Une violation lève `InvalidMappingException`. Sans Spring, vérifiez au démarrage avec `gdpr.validate(Customer.class)`.
