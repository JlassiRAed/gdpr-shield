---
title: Rétention
description: Supprimer les valeurs dont la durée de conservation est dépassée.
---

# Rétention

La bibliothèque ne purge rien toute seule : vous déclarez les durées, fournissez les objets et lancez la purge.

## Étape 1 : déclarer les durées

```java
@PersonalData
@RetentionPeriod("P3Y")
String phone;
```

## Étape 2 : fournir les objets

```java
class CustomerRetentionSource implements RetentionSource {

    private final CustomerRepository customers;

    CustomerRetentionSource(CustomerRepository customers) {
        this.customers = customers;
    }

    @Override
    public Stream<RetainedObject> candidates() {
        return customers.findAll().stream()
                .map(customer -> new RetainedObject(
                        customer, SubjectId.of(customer.id.toString()), customer.createdAt));
    }

    @Override
    public void save(Object entity) {
        customers.save((Customer) entity);
    }
}
```

La date `retainedSince` (ici un champ `Instant createdAt` de votre entité) est le point de départ du délai : c'est une décision métier. `findAll` convient à une démonstration ; paginez sur un volume réel.

## Étape 3 : simuler, puis purger

```java
RetentionService retention = new RetentionService(List.of(), Clock.systemUTC());

RetentionReport preview = retention.dryRun(source);   // rien n'est modifié
RetentionReport result = retention.purge(source);     // supprime et enregistre
```

**Toujours commencer par `dryRun`** : une purge est irréversible. Elle vide le champ, sa version chiffrée (`storedIn`) et son empreinte (`indexedIn`). Un champ primitif ne peut pas être vidé.

## Suspendre une purge

Par exemple pour un litige :

```java
RetentionHold legalHold = (subjectId, type, field) -> disputes.isOpenFor(subjectId.value());

new RetentionService(List.of(legalHold), Clock.systemUTC());
```

Ici `disputes` est un service de votre application. Les champs retenus apparaissent dans le rapport avec `held = true`.
