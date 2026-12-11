---
title: Recherche exacte
description: Rechercher une valeur chiffrée avec un index aveugle.
---

# Recherche exacte (index aveugle)

Une valeur chiffrée change à chaque chiffrement : `where email = ?` ne trouve rien. La solution est de stocker à côté une **empreinte** HMAC-SHA-256, identique pour une même valeur d'un même tenant.

## Étape 1 : une clé d'index

```yaml
gdpr:
  blind-index:
    key: ${GDPR_BLIND_INDEX_KEY}   # au moins 256 bits en Base64
```

**Elle doit être différente de la clé de chiffrement.** Sans elle, une classe utilisant `indexedIn` est refusée.

## Étape 2 : déclarer le champ d'empreinte

```java
@PersonalData(category = DataCategory.EMAIL, indexedIn = "emailFingerprint")
@Column(length = 512)
String email;

String emailFingerprint;
```

## Étape 3 : rechercher

```java
interface CustomerRepository extends JpaRepository<Customer, UUID> {
    List<Customer> findByEmailFingerprintIn(List<String> fingerprints);
}
```

```java
List<String> fingerprints = gdpr.searchFingerprints(
        SubjectId.DEFAULT_TENANT, Customer.class, "email", "jane@example.com");
customers.findByEmailFingerprintIn(fingerprints);
```

**Pourquoi une liste ?** Il y a une empreinte par clé d'index : les données indexées avant un changement de clé restent trouvables.

## À savoir

- Égalité **exacte** seulement : ni préfixe, ni tri, ni intervalle. La casse et les espaces comptent ; normalisez la valeur avant `protect` et avant la recherche.
- Une empreinte révèle quelles lignes partagent la même valeur. Évitez les champs à peu de valeurs possibles (booléen, pays).
- Qui détient la clé d'index peut tester des valeurs candidates.
- **Effacement** : le starter supprime les empreintes avec JPA et MongoDB ; ailleurs, ajoutez un [`ErasureStep`](effacement.md#nettoyer-le-reste--erasurestep).

## Changer la clé d'index

```yaml
gdpr:
  blind-index:
    key: ${NEW_INDEX_KEY}
    previous-keys:
      - ${OLD_INDEX_KEY}
```

Gardez l'ancienne tant que toutes les données n'ont pas été réenregistrées.
