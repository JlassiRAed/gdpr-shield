---
title: Sécurité
description: Garanties, limites et contournements possibles.
---

# Sécurité

## Garanties

- AES-256-GCM, nonce neuf à chaque appel, une clé de données par personne.
- Un échec bloque l'opération : rien n'est écrit en clair à la place.
- Une valeur copiée dans un autre champ, ou altérée, est refusée.
- Les messages d'erreur ne contiennent ni valeur personnelle ni clé.

La bibliothèque n'a fait l'objet **d'aucun audit de sécurité externe**.

## Contournements possibles

| Voie | Effet |
|---|---|
| SQL natif, mises à jour en masse JPQL | Lisent et écrivent sans protection |
| Mises à jour partielles MongoDB | Écrivent en clair |
| MyBatis avec paramètres séparés, `Map` ou liste | Écrivent en clair |
| Champ sans `@PersonalData` | Non protégé ; contrôlez avec l'[inventaire](fonctions/audit.md#inventaire-des-données-personnelles) |
| Logs, caches et exports de l'application | Hors de portée |

## Ce que le chiffrement ne cache pas

- Les identifiants et les champs non chiffrés.
- La longueur approximative d'une valeur, sauf avec `paddedTo`.
- L'égalité entre deux valeurs, si le champ a une empreinte de recherche.

## Accès

`forget`, `retryErasures` et `export` ne sont contrôlés **que si** les deux autorités sont configurées ou si vous déclarez un bean `AccessPolicy`. `protect` et `reveal` ne sont pas contrôlés : c'est à votre application d'autoriser les lectures.

Voir aussi [Effacement](fonctions/effacement.md#limites) et [Recherche](fonctions/recherche.md#à-savoir).
