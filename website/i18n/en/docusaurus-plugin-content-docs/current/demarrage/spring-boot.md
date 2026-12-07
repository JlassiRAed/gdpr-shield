---
title: Quick start with Spring Boot
description: One dependency, one property and the Gdpr bean.
---

# Quick start with Spring Boot

Full code: [`examples/spring-boot-basic`](../exemples.md).

## Step 1: add the starter

```xml
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

**Why?** The starter creates every component and the `Gdpr` bean: no wiring to write.

## Step 2: configure the master key

`application.yml`:

```yaml
gdpr:
  local:
    key-encryption-key: ${GDPR_KEY_ENCRYPTION_KEY}   # 256 bits in Base64
```

**Why is it mandatory?** A randomly generated key would make data unreadable after a restart without anyone noticing: with neither a key nor a KMS, the application refuses to start.

## Step 3: annotate a class

```java
@DataSubjectId("id")
class Customer {

    final long id;

    @PersonalData(category = DataCategory.EMAIL)
    String email;

    Customer(long id, String email) {
        this.id = id;
        this.email = email;
    }
}
```

At startup, annotated classes in the application packages are **checked**: an invalid declaration prevents startup instead of failing in production.

## Step 4: use the `Gdpr` bean

```java
@SpringBootApplication
public class SpringBootBasicExample {

    public static void main(String[] args) {
        SpringApplication.run(SpringBootBasicExample.class, args);
    }

    @Bean
    CommandLineRunner demonstration(Gdpr gdpr) {
        return args -> {
            Customer customer = new Customer(1, "jane@example.com");

            gdpr.protect(customer);
            System.out.println("After protect: " + customer.email);

            gdpr.reveal(customer);
            System.out.println("After reveal:  " + customer.email);

            gdpr.protect(customer);
            gdpr.forget(SubjectId.of("1"));
            try {
                gdpr.reveal(customer);
            } catch (SubjectErasedException e) {
                System.out.println("After forget:  " + e.getMessage());
            }
        };
    }
}
```

## Expected result

```text
After protect: gdpr:...
After reveal:  jane@example.com
After forget:  The data subject has been erased
```

## Startup warnings

Without a database, two warnings say that keys and erasure requests are kept **in memory**. That is normal for a trial, never acceptable in production.

## Next step: plug in a database

Add [JPA](../integrations/jpa.md), [JDBC](../integrations/jdbc.md) or [MongoDB](../integrations/mongodb.md): keys are then stored in the database.

Every component can be replaced by declaring your own bean of the same type.
