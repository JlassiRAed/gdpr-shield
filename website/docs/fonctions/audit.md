---
title: Audit, métriques et santé
description: Tracer les opérations et surveiller la bibliothèque.
---

# Audit, métriques et santé

## Événements d'audit

Les opérations `PROTECT`, `REVEAL`, `FORGET` et `EXPORT` produisent un `AuditEvent` : date, action, personne, type de l'objet, succès. Aucune valeur personnelle.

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
```

La table `gdpr_audit` doit exister (elle est dans le [script JDBC](../reference/api.md#tables)).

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
