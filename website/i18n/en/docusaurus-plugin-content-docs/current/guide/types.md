---
title: Supported types
description: Encryptable types and custom codecs.
---

# Supported types

| Family | Types |
|---|---|
| Text | `String`, `char[]`, `Character` |
| Binary | `byte[]` |
| Miscellaneous | `Boolean`, `UUID`, enums |
| Numbers | `Byte`, `Short`, `Integer`, `Long`, `Float`, `Double`, `BigInteger`, `BigDecimal` |
| Dates | `LocalDate`, `LocalTime`, `LocalDateTime`, `Instant`, `OffsetDateTime`, `ZonedDateTime`, `Year`, `YearMonth`, `MonthDay`, `Duration`, `Period`, `java.util.Date` |
| Containers | object arrays, `List`, `Set`, `Map` of the types above |

- **Primitive** types (`int`, `boolean`) are rejected: use `Integer`, `Boolean`.
- Any field that is not a `String` requires `storedIn`.
- A container is encrypted **as a single value**: its size and content are hidden.

```java
@PersonalData(category = DataCategory.PHONE, storedIn = "encryptedPhones")
private List<String> phones;

private String encryptedPhones;
```

## Adding a type: `ValueCodec`

A codec turns your type into bytes before encryption, and back.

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

Registration with Spring Boot:

```java
@Bean
ValueCodec<Iban> ibanCodec() {
    return new IbanCodec();
}
```

Without Spring: `builder.codec(new IbanCodec())`.

Decoding must give back an equal value. `null` is never passed to the codec. Codec errors are not chained, because their messages often quote the clear value.
