---
title: Export
description: Give a person a copy of their data.
---

# Exporting a person's data

Answers the right of access and portability.

## Step 1: say where the data is

The library does not know your tables. Declare one `PersonalDataSource` per location:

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

**An export only contains what the sources return**: think of related objects.

## Step 2: export

```java
try (Stream<ExportedRecord> records = gdpr.export(SubjectId.of(id))) {
    records.forEach(record -> handle(record));
}
```

Or as JSON with the `JsonExportWriter` bean, which consumes and closes the stream:

```java
exportWriter.write(gdpr.export(SubjectId.of(id)), outputStream);
```

```json
{"records":[{"source":"customers","type":"Customer","data":{"email":"jane@example.com"}}]}
```

## Precautions

- The result contains **clear** values: do not log it, send it safely.
- Objects returned by a source are decrypted: do not return objects used elsewhere.
- The stream is lazy: a decryption error can occur while reading, including after an erasure.
- `encrypted = false` fields are included; nested fields are named `outer.inner`.
- [Restrict](../integrations/keycloak.md#restricting-erasure-and-export) who can export.
