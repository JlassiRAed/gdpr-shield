---
title: Effacement
description: forget, ErasureStep, relance, limites et restauration de sauvegarde.
---

# Effacement

```java
ErasureRecord record = gdpr.forget(SubjectId.of("42"));
```

## Ce qui se passe

```mermaid
flowchart TD
  A[REQUESTED] --> B[PROCESSING]
  B -->|clé non détruite| F[FAILED]
  B -->|clé détruite| S{Étapes ErasureStep}
  S -->|toutes réussies| C[COMPLETED]
  S -->|une a échoué| P[PARTIALLY_COMPLETED]
```

1. La demande est enregistrée.
2. La clé est détruite et la trace définitive posée.
3. Les `ErasureStep` s'exécutent ; l'échec de l'une n'empêche pas les autres.
4. Tout résultat autre que `COMPLETED` lève `ErasureIncompleteException`.

L'opération est **idempotente** : la répéter ne pose pas de problème.

## Nettoyer le reste : `ErasureStep`

La destruction de la clé ne touche ni les champs en clair, ni les systèmes tiers. Déclarez une étape pour chacun.

Pour les **empreintes de recherche**, le starter ajoute une étape avec JPA et MongoDB. Elle retrouve les lignes par `@DataSubjectId` (et `@BelongsToSubject` en JPA) et échoue si elle n'y parvient pas : l'effacement n'est alors pas déclaré complet. Elle se désactive avec `gdpr.jpa.erase-fingerprints: false` ou `gdpr.mongodb.erase-fingerprints: false`. En MongoDB, seules les classes annotées `@Document` sont nettoyées.

Avec les autres intégrations, écrivez l'étape vous-même :

```java
@Component
class FingerprintErasure implements ErasureStep {

    private final JdbcClient jdbc;

    FingerprintErasure(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String name() {
        return "customer-fingerprints";   // sans donnée personnelle
    }

    @Override
    public void erase(SubjectId subjectId) {
        jdbc.sql("UPDATE customer SET email_fingerprint = NULL WHERE id = ?")
                .param(UUID.fromString(subjectId.value()))
                .update();
    }
}
```

Une étape doit être idempotente, car elle est rejouée à la relance.

## Relancer les effacements inachevés

```java
@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
void retryUnfinishedErasures() {
    gdpr.retryErasures();
}
```

Pensez à `@EnableScheduling`. Si le [contrôle d'accès](../integrations/keycloak.md#restreindre-leffacement-et-lexport) est activé, ce traitement a besoin d'une authentification. Les demandes ne survivent à un redémarrage qu'avec un `ErasureRepository` persistant (JPA, JDBC, MongoDB).

## L'enregistrement comme preuve

`ErasureRecord` contient l'identifiant de la demande, la personne, les dates, le statut, le nombre de tentatives et les noms des étapes en échec. Aucune autre donnée personnelle.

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

## Limites

| Situation | Conséquence |
|---|---|
| Sauvegarde ou réplique de la table des clés | La clé enveloppée existe tant que la copie existe |
| Mode délégué | La clé est supprimée dans Vault ; ses sauvegardes restent à gérer |
| Clé en cache dans une instance | Inaccessible dès l'effacement, retirée de la mémoire à l'expiration |
| Valeurs déjà déchiffrées par l'application | Hors de portée |
| Champs non annotés ou `encrypted = false` | Restent lisibles |

**Supprimer des données et détruire une clé sont deux actions différentes.**

## Plusieurs instances

Aucune synchronisation n'est nécessaire : chaque opération relit la trace dans le dépôt partagé.

## Après la restauration d'une sauvegarde

Une restauration ramène les clés effacées depuis la sauvegarde **et** fait disparaître leurs traces.

1. Conservez la liste des effacements **hors** de la base sauvegardée.
2. Après restauration, avant de rouvrir le service, rappelez `forget` pour chaque personne de la liste.
