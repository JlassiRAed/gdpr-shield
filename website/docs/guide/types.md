---
title: Types pris en charge
description: Types chiffrables et codecs personnalisés.
---

# Types pris en charge

| Famille | Types |
|---|---|
| Texte | `String`, `char[]`, `Character` |
| Binaire | `byte[]` |
| Divers | `Boolean`, `UUID`, enums |
| Nombres | `Byte`, `Short`, `Integer`, `Long`, `Float`, `Double`, `BigInteger`, `BigDecimal` |
| Dates | `LocalDate`, `LocalTime`, `LocalDateTime`, `Instant`, `OffsetDateTime`, `ZonedDateTime`, `Year`, `YearMonth`, `MonthDay`, `Duration`, `Period`, `java.util.Date` |
| Conteneurs | tableaux d'objets, `List`, `Set`, `Map` des types ci-dessus |

- Les types **primitifs** (`int`, `boolean`) sont refusés : utilisez `Integer`, `Boolean`.
- Tout champ qui n'est pas un `String` demande `storedIn`.
- Un conteneur est chiffré **en une seule valeur** : sa taille et son contenu sont masqués.

```java
@PersonalData(category = DataCategory.PHONE, storedIn = "encryptedPhones")
private List<String> phones;

private String encryptedPhones;
```

## Ajouter un type : `ValueCodec`

Un codec convertit votre type en octets avant le chiffrement, et inversement.

```java
record Iban(String value) {}

final class IbanCodec implements ValueCodec<Iban> {

    @Override
    public Class<Iban> type() {
        return Iban.class;
    }

    @Override
    public byte[] encode(Iban iban) {
        return iban.value().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public Iban decode(byte[] bytes) {
        return new Iban(new String(bytes, StandardCharsets.UTF_8));
    }
}
```

Enregistrement avec Spring Boot :

```java
@Bean
ValueCodec<Iban> ibanCodec() {
    return new IbanCodec();
}
```

Sans Spring : `builder.codec(new IbanCodec())`.

Le décodage doit redonner une valeur égale. `null` n'est jamais transmis au codec. Les erreurs d'un codec ne sont pas chaînées, car leurs messages citent souvent la valeur en clair.
