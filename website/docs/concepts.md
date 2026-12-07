---
title: Concepts
description: Personne concernée, clé par personne, enveloppe, effacement cryptographique, tenant.
---

# Concepts

## Personne concernée (*data subject*)

La personne à qui appartiennent des données. Elle est identifiée par un `SubjectId` :

```java
SubjectId.of("42");                      // tenant "default"
SubjectId.of("42").inTenant("acme");     // personne 42 du client "acme"
```

L'identifiant doit être stable : c'est lui qui désigne la clé. Préférez un identifiant technique (nombre, UUID) à un e-mail.

:::note
Le propriétaire des données n'est pas forcément l'utilisateur connecté : un administrateur qui modifie la fiche d'un client n'en est pas le propriétaire. La bibliothèque ne le suppose jamais.
:::

## Une clé par personne

Chaque personne reçoit sa propre **clé de données** (DEK) à son premier chiffrement. **Pourquoi ?** Pour pouvoir détruire la clé d'une seule personne sans toucher aux autres.

## Chiffrement par enveloppe

La clé de données n'est jamais stockée en clair : elle est chiffrée par une **clé principale** (KEK).

```mermaid
flowchart LR
  KEK["Clé principale (KEK)<br/>secret ou KMS"] -->|chiffre| DEK["Clé de la personne (DEK)<br/>table gdpr_subject_key"]
  DEK -->|chiffre| DATA["Valeurs personnelles<br/>vos tables"]
```

**Pourquoi deux niveaux ?** La base ne contient que des clés chiffrées : la voler ne suffit pas. Et changer la clé principale ne demande de rechiffrer que les clés, pas les données.

Un second mode, **délégué**, confie aussi le chiffrement des données à un système externe (Vault Transit) : voir [Clés externes](integrations/kms.md).

## Effacement cryptographique

`forget` détruit la clé de la personne et garde une **trace définitive** (*tombstone*) qui interdit d'en créer une nouvelle. Les valeurs restent dans la base, mais plus personne ne peut les lire.

**Pourquoi pas un simple `DELETE` ?** Les données sont souvent dispersées : plusieurs tables, répliques, sauvegardes. Détruire une clé agit sur toutes les copies chiffrées à la fois, à condition qu'aucune copie de la clé n'existe ailleurs. Voir [les limites](fonctions/effacement.md#limites).

## À quoi ressemble une valeur chiffrée

Un texte commençant par `gdpr:` suivi de Base64 (`gdpr:p:` si la valeur est complétée pour masquer sa longueur).

- Elle est **plus longue** que la valeur d'origine : élargissez vos colonnes.
- Deux chiffrements de la même valeur donnent deux résultats différents.
- Elle est **liée au nom du champ** : la copier dans un autre champ est refusé, et renommer le champ rend les données illisibles.
