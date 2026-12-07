---
title: Export
description: Fournir à une personne une copie de ses données.
---

# Export des données d'une personne

Répond au droit d'accès et à la portabilité.

## Étape 1 : dire où sont les données

La bibliothèque ne connaît pas vos tables. Déclarez une `PersonalDataSource` par endroit :

```java
@Component
class CustomerDataSource implements PersonalDataSource {

    private final CustomerRepository customers;

    CustomerDataSource(CustomerRepository customers) {
        this.customers = customers;
    }

    @Override
    public String name() {
        return "customers";
    }

    @Override
    public Stream<?> dataOf(SubjectId subjectId) {
        return customers.findById(UUID.fromString(subjectId.value())).stream();
    }
}
```

**Un export ne contient que ce que les sources renvoient** : pensez aux objets liés.

## Étape 2 : exporter

```java
try (Stream<ExportedRecord> records = gdpr.export(SubjectId.of(id))) {
    records.forEach(record -> handle(record));
}
```

Ou en JSON avec le bean `JsonExportWriter`, qui consomme et ferme le flux :

```java
exportWriter.write(gdpr.export(SubjectId.of(id)), outputStream);
```

```json
{"records":[{"source":"customers","type":"Customer","data":{"email":"jane@example.com"}}]}
```

## Précautions

- Le résultat contient les valeurs **en clair** : ne le journalisez pas, transmettez-le de façon sûre.
- Les objets renvoyés par une source sont déchiffrés : ne renvoyez pas des objets utilisés ailleurs.
- Le flux est paresseux : une erreur de déchiffrement peut survenir pendant la lecture, y compris après un effacement.
- Les champs `encrypted = false` sont inclus ; les champs imbriqués sont nommés `outer.inner`.
- [Restreignez](../integrations/keycloak.md#restreindre-leffacement-et-lexport) qui peut exporter.
