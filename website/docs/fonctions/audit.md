---
title: Audit, métriques et santé
description: Tracer les opérations et surveiller la bibliothèque.
---

# Audit, métriques et santé

## Événements d'audit

Les opérations `PROTECT`, `REVEAL`, `FORGET` et `EXPORT` produisent un `AuditEvent` : date, action, personne, type de l'objet, succès. Aucune valeur personnelle. Un export produit un `EXPORT`, puis un `REVEAL` par objet exporté.

### Votre propre destination

```java
@Bean
AuditSink auditLog() {
    return event -> log.info("{} {} {} success={}",
            event.at(), event.action(), event.dataType(), event.successful());
}
```

`SubjectId.toString()` masque l'identifiant. Pour l'enregistrer, utilisez `event.subjectId().value()` volontairement, dans un stockage protégé.

### En base avec JDBC

```yaml
gdpr:
  audit:
    jdbc: true
  blind-index:
    key: ${GDPR_BLIND_INDEX_KEY}   # obligatoire avec l'audit JDBC
```

La table `gdpr_audit` doit exister (elle est dans le [script JDBC](../reference/api.md#tables)).

La colonne `subject_id` contient une empreinte HMAC de l'identifiant, calculée avec la clé d'index aveugle, et jamais l'identifiant lui-même : la table survit aux effacements. Pour retrouver les événements d'une personne, cherchez toutes ses empreintes : `subject_id IN (jdbcAuditSink.subjectFingerprints(subjectId))`, ce qui couvre aussi les anciennes clés.

**Mise à jour depuis une version précédente :** les lignes déjà écrites contiennent l'identifiant en clair. Supprimez-les ou purgez-les selon votre politique de conservation.

:::caution
Une exception dans un `AuditSink` remonte à l'appelant : une opération qui ne peut pas être tracée n'est pas présentée comme réussie. Avec JPA, `REVEAL` est tracé à chaque chargement d'entité : prévoyez le volume.
:::

## Métriques

Avec Micrometer (`spring-boot-starter-actuator`), le compteur `gdpr.operations` est alimenté, avec les tags `action` et `outcome` (`success`, `failure`). Désactiver : `gdpr.metrics.enabled: false`.

## Santé

L'indicateur `gdpr` chiffre puis déchiffre une clé jetable pour vérifier que le fournisseur de clés répond, et affiche ses capacités. Il s'applique quand un `KeyManagementProvider` existe (mode enveloppe). Désactiver : `management.health.gdpr.enabled: false`.

## Inventaire des données personnelles

```java
CoverageReport report = PersonalDataInventory.of(Customer.class, Order.class);

report.declared();   // champs annotés : type, catégorie, finalité, rétention, chiffré, cherchable
report.suspected();  // champs au nom suspect et non annotés
```

`suspected` repose sur les noms de champs en anglais (`email`, `phone`, `address`...) : il peut rater des données et signaler à tort. C'est une aide, pas une garantie.
