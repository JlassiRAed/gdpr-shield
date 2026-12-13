---
title: Cache et rotation des clés
description: Réduire les appels au KMS et changer la clé principale.
---

# Cache et rotation des clés

## Cache des clés

Désactivé par défaut. Il évite d'appeler le KMS à chaque opération.

```yaml
gdpr:
  cache:
    time-to-live: 5m
    maximum-size: 1000
```

Sans Spring, `CachingKeyManagementProvider` enveloppe le provider ; passez-le aussi, comme `KeyCache`, à `EnvelopeSubjectCipher` et `DataKeyRotation` pour qu'ils retirent du cache les clés détruites.

**Le compromis :** les clés déchiffrées restent en mémoire pendant cette durée. Un effacement reste effectif immédiatement, car la trace est relue dans le dépôt à chaque opération. Sans objet en mode délégué.

## Rotation de la clé principale

Les données ne sont pas rechiffrées : seules les clés des personnes sont réenveloppées. Mode enveloppe uniquement.

**Étape 1** : configurer la nouvelle clé et garder l'ancienne en lecture.

```yaml
gdpr:
  local:
    key-encryption-key: ${NEW_KEY}
    previous-key-encryption-keys:
      - ${OLD_KEY}
```

**Étape 2** : réenvelopper.

```java
long rewrapped = new KeyRotation(keyManagementProvider, rotatableKeyRepository).rewrapAll();
```

Les dépôts JPA, JDBC, MongoDB et mémoire implémentent `RotatableKeyRepository` ; R2DBC ne le permet pas.

**Étape 3** : vérifier, puis retirer l'ancienne clé. La retirer trop tôt rend des données illisibles.

Un effacement qui survient pendant la rotation l'emporte toujours.

Avec Azure, AWS, GCP ou Vault, la nouvelle version de clé se crée dans le service ; consultez sa documentation avant de désactiver une ancienne version.

## Rotation de la clé d'une personne

`DataKeyRotation` renouvelle la clé de données d'une seule personne, en trois temps :

```java
DataKeyRotation rotation = new DataKeyRotation(cipherEngine, keyManagementProvider, rotatableKeyRepository);
rotation.renew(subjectId);          // nouvelle clé ; l'ancienne reste lisible
// rechiffrez tout : reveal, protect, puis enregistrement de chaque objet
rotation.retirePrevious(subjectId); // détruit l'ancienne clé
```

Toute valeur non rechiffrée avant `retirePrevious` est perdue. Avec JPA, réécrivez les entités dans une session sans état : `session.get`, `gdpr.reveal`, `session.update`.
