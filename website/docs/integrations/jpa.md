---
title: JPA / Hibernate
description: Chiffrement transparent des entités et stockage des clés en base.
---

# JPA / Hibernate

Avec le starter et Hibernate (Spring Data JPA par exemple), les entités annotées sont **chiffrées à l'écriture et déchiffrées à la lecture**, sans appeler `protect` ni `reveal`. Code complet : [`examples/postgres-jpa`](../exemples.md).

## Étape 1 : annoter l'entité

```java
@Entity
@DataSubjectId("id")
class Customer {

    @Id
    UUID id;

    @PersonalData(category = DataCategory.EMAIL, indexedIn = "emailFingerprint")
    @Column(length = 512)
    String email;

    String emailFingerprint;

    String country;

    protected Customer() {
    }

    Customer(UUID id, String email, String country) {
        this.id = id;
        this.email = email;
        this.country = country;
    }
}
```

| Choix | Pourquoi |
|---|---|
| `UUID id` attribué par l'application | Le propriétaire doit être connu **avant** l'insertion |
| `@Column(length = 512)` | La valeur chiffrée est plus longue que la valeur en clair |
| `emailFingerprint` | Permet de [rechercher par e-mail](../fonctions/recherche.md) sans déchiffrer |
| `country` sans annotation | Reste en clair, donc triable et filtrable |

## Étape 2 : configurer

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/gdpr
    username: gdpr
    password: gdpr          # démonstration locale seulement
  jpa:
    hibernate:
      ddl-auto: update      # démonstration : utilisez des migrations en production
gdpr:
  local:
    key-encryption-key: ${GDPR_KEY_ENCRYPTION_KEY}
  blind-index:
    key: ${GDPR_BLIND_INDEX_KEY}   # requis par indexedIn
```

Deux tables sont utilisées : `gdpr_subject_key` (clés chiffrées et traces d'effacement) et `gdpr_erasure` (demandes d'effacement). En production, créez-les avec vos migrations : voir [les tables](../reference/api.md#tables).

## Étape 3 : utiliser le repository normalement

```java
customers.save(new Customer(id, "jane@example.com", "FR"));  // la base contient "gdpr:..."
customers.findById(id).orElseThrow();                        // email = "jane@example.com"

gdpr.forget(SubjectId.of(id.toString()));
customers.findById(id);                                      // lève SubjectErasedException
```

**Pourquoi la lecture échoue-t-elle après l'effacement ?** L'entité est déchiffrée au chargement et sa clé n'existe plus. Prévoyez ce cas (réponse `410 Gone`, anonymisation ou suppression de la ligne).

## Limites

| Situation | Effet |
|---|---|
| SQL natif, projections JPQL, mises à jour en masse | Contournent la protection : lisent du chiffré, **écrivent en clair** |
| `where email = ?` | Ne trouve rien : utilisez l'empreinte |
| Tri sur une colonne chiffrée | Sans signification |
| `@ElementCollection` de données personnelles | Refusée au démarrage |
| Objet `@Embedded` contenant des données personnelles | Exige `@ProtectNested` |
| Mapping par accesseurs | Non pris en charge : annotez les champs |
| Transactions JTA | L'unité de persistance doit être locale aux ressources |
| `@EntityScan` personnalisé | Doit couvrir `io.github.jlassiraed.gdpr.adapter.jpa.key.domain` et `io.github.jlassiraed.gdpr.adapter.jpa.erasure.domain` |

Désactiver la protection transparente : `gdpr.jpa.enabled: false`.

## Lancer l'exemple

```bash
mvn install
docker compose -f examples/postgres-jpa/docker-compose.yml up -d
mvn -f examples/postgres-jpa/pom.xml spring-boot:run
```
