# Effacement : fonctionnement et garanties

## Ce que fait `gdpr.forget(subjectId)`

1. Enregistre la demande (`REQUESTED`, puis `PROCESSING`).
2. Détruit la clé de la personne et pose une trace définitive : aucune nouvelle clé ne sera créée.
3. Exécute les `ErasureStep` déclarés (index, fichiers, systèmes tiers).
4. Enregistre le résultat : `COMPLETED`, `PARTIALLY_COMPLETED` (une étape a échoué) ou `FAILED` (la clé n'a pas été détruite).

Tout résultat autre que `COMPLETED` lève `ErasureIncompleteException`. `gdpr.retryErasures()` relance les demandes inachevées ; l'appeler périodiquement.

Les enregistrements sont conservés par un `ErasureRepository`, obligatoire dans `DefaultGdpr.builder(cipher, erasureRepository)`. Avec Spring Boot, les adaptateurs JPA, JDBC ou MongoDB en fournissent un ; à défaut, ils restent en mémoire (avertissement au démarrage) et une demande inachevée n'est plus relancée après un redémarrage.

L'enregistrement (`ErasureRecord`) est la preuve technique : identifiant, dates, nombre de tentatives, noms des étapes en échec. Il ne contient aucune donnée personnelle autre que l'identifiant déjà présent dans la trace.

## Purger les données effacées

Après un effacement, les valeurs chiffrées sont illisibles mais restent en base. La purge, **désactivée par défaut**, les met à `null` après un délai :

```yaml
gdpr:
  purge:
    enabled: true
    delay: 30d            # défaut
    cron: "0 0 3 * * *"   # défaut
```

Le délai ne permet pas d'annuler l'effacement : la clé est détruite immédiatement.

- Seules les valeurs chiffrées des champs `@PersonalData` sont supprimées. Aucune ligne n'est supprimée.
- Un `RetentionHold` est respecté (`field` est le chemin du champ, par exemple `contact.phone`). La personne est reprise à chaque passage tant qu'une valeur est retenue.
- En cas d'échec (colonne `NOT NULL`, propriétaire introuvable, valeurs inaccessibles par une requête), rien n'est marqué purgé et le passage suivant réessaie. En JPA, aucune valeur n'est modifiée ; en MongoDB, qui n'a pas ici de transaction, certaines peuvent déjà l'être.
- Les lignes sont retrouvées par `@DataSubjectId` et `@BelongsToSubject`, même si un `DataSubjectResolver` personnalisé est déclaré. En MongoDB, seules les classes `@Document` sont traitées, et les listes d'objets imbriqués ou les `@DBRef` font échouer la purge.
- Le starter fournit la purge pour JPA et MongoDB : l'algorithme (`ErasedValuesPurge`) est dans le cœur, chaque adaptateur n'implémente que le port `SubjectRecordStore`. Sinon (JDBC, Redis, suppression de lignes), déclarez un bean `ErasedDataPurge`. Pour remplacer celle du starter, déclarez un bean nommé `jpaErasedDataPurge` ou `mongoErasedDataPurge`.
- Après la purge, lire un objet ne lève plus `SubjectErasedException` : il n'y a plus rien à déchiffrer, les champs valent `null`.
- Les sauvegardes ne sont pas nettoyées.

Sans Spring, appelez le service depuis votre planificateur :

```java
var purge = new ErasedValuesPurge(new JpaSubjectRecordStore(entityManagerFactory), List.of());
new ErasedDataPurgeService(erasureRepository, List.of(purge), event -> {}, Duration.ofDays(30), Clock.systemUTC())
        .purge();
```

**Mise à jour depuis une version précédente :** la table `gdpr_erasure` reçoit la colonne `purged_at` (`TIMESTAMP WITH TIME ZONE`, nullable). Le script `schema.sql` de l'adaptateur JDBC l'ajoute ; avec JPA, ajoutez-la par migration. Un `ErasureRepository` personnalisé doit implémenter `findPurgeable`. À la première activation, les anciens effacements qui ont dépassé le délai sont aussi purgés.

## Ce que l'effacement ne garantit pas

| Situation | Conséquence |
|---|---|
| Sauvegarde ou réplique de la table des clés | La clé enveloppée y existe encore tant que la copie existe |
| Mode `delegated` (Vault Transit) | La clé est supprimée dans Vault ; ses sauvegardes à lui restent à gérer |
| Trace d'effacement (tombstone) et table `gdpr_erasure` | Gardent l'identifiant de la personne, nécessaire pour refuser une nouvelle clé et relancer l'effacement. Utilisez un identifiant technique opaque, jamais un email |
| Provider avec récupération (`ProviderCapability.RECOVERY`) | Concerne la KEK, pas les clés par personne. Capacité seulement signalée (indicateur de santé) : la bibliothèque n'en tient pas compte |
| Clé en cache dans une instance | Inaccessible dès l'effacement, retirée de la mémoire à l'expiration |
| Valeurs déjà déchiffrées par l'application | Hors de portée de la bibliothèque |

Supprimer des données et détruire une clé sont deux actions distinctes.

## Plusieurs instances

Aucune synchronisation n'est nécessaire : chaque opération relit la trace d'effacement dans le stockage partagé des clés. Le cache ne conserve que le résultat du déballage d'une clé.

## Restauration d'une sauvegarde

Restaurer la base ramène les clés effacées après la sauvegarde **et** fait disparaître leurs traces. Procédure :

1. Conserver la liste des effacements **hors** de la base sauvegardée (par exemple depuis les événements d'audit).
2. Après une restauration, et avant de rouvrir le service, rappeler `forget` pour chaque personne de cette liste. L'opération est idempotente.

## Rotation de la clé principale (KEK)

Ajouter la nouvelle clé, garder l'ancienne dans `gdpr.local.previous-key-encryption-keys`, exécuter `new KeyRotation(provider, repository).rewrapAll()`, puis retirer l'ancienne. Les données ne sont pas rechiffrées. Mode enveloppe uniquement : en mode `delegated`, Vault fait tourner ses propres clés.

## Renouveler la clé d'une personne (DEK)

Mode enveloppe uniquement, avec un dépôt `RotatableKeyRepository` (R2DBC ne le permet pas).

```java
DataKeyRotation rotation = new DataKeyRotation(cipherEngine, keyManagementProvider, repository);
rotation.renew(subjectId);          // nouvelle clé ; l'ancienne reste lisible
// l'application rechiffre tout : reveal, protect, puis enregistrement de chaque objet
rotation.retirePrevious(subjectId); // détruit l'ancienne clé
```

**Attention :** toute valeur non rechiffrée avant `retirePrevious` est perdue, y compris celle qu'un traitement encore en cours aurait écrite avec l'ancienne clé.

Avec la protection transparente de JPA, une entité inchangée n'est pas réécrite. Utilisez une session sans état, qui ne déchiffre pas à la lecture mais chiffre à l'écriture :

```java
sessionFactory.inStatelessTransaction(session -> {
    Customer customer = session.get(Customer.class, id);
    gdpr.reveal(customer);
    session.update(customer);
});
```

La colonne `gdpr_subject_key.wrapped_key` contient deux clés pendant le renouvellement. Une table créée par une version précédente en `VARBINARY(1024)` suffit, sauf avec une clé RSA de 4096 bits : passez alors à 2048.
