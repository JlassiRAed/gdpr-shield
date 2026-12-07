---
title: Démarrage rapide avec Spring Boot
description: Une dépendance, une propriété et le bean Gdpr.
---

# Démarrage rapide avec Spring Boot

Code complet : [`examples/spring-boot-basic`](../exemples.md).

## Étape 1 : ajouter le starter

```xml
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

**Pourquoi ?** Le starter crée tous les composants et le bean `Gdpr` : aucun assemblage à écrire.

## Étape 2 : configurer la clé principale

`application.yml` :

```yaml
gdpr:
  local:
    key-encryption-key: ${GDPR_KEY_ENCRYPTION_KEY}   # 256 bits en Base64
```

**Pourquoi est-ce obligatoire ?** Une clé générée au hasard rendrait les données illisibles au redémarrage sans que personne ne s'en aperçoive : sans clé ni KMS, l'application refuse de démarrer.

## Étape 3 : annoter une classe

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

Au démarrage, les classes annotées des packages de l'application sont **vérifiées** : une déclaration invalide empêche le démarrage au lieu d'échouer en production.

## Étape 4 : utiliser le bean `Gdpr`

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

## Résultat attendu

```text
After protect: gdpr:...
After reveal:  jane@example.com
After forget:  The data subject has been erased
```

## Les avertissements au démarrage

Sans base de données, deux avertissements signalent que les clés et les demandes d'effacement sont gardées **en mémoire**. C'est normal pour essayer, jamais acceptable en production.

## Étape suivante : brancher une base

Ajoutez [JPA](../integrations/jpa.md), [JDBC](../integrations/jdbc.md) ou [MongoDB](../integrations/mongodb.md) : les clés sont alors stockées dans la base.

Chaque composant se remplace en déclarant votre propre bean du même type.
