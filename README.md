# GDPR Shield

Bibliothèque Java, avec ou sans Spring Boot, qui protège les données personnelles : chiffrement des champs, une clé par personne et effacement cryptographique.

> **En développement (0.1.0-SNAPSHOT), non publiée sur Maven Central, sous licence [Apache-2.0](LICENSE).** La plupart des intégrations ne sont testées qu'avec des doublures : lire la [matrice de compatibilité](documentation/compatibility.md) avant tout usage réel.

## Documentation

La documentation détaillée est un site Docusaurus dans [website/](website/README.md) (`npm install` puis `npm start`). Ses pages sont dans [website/docs/](website/docs/introduction.md).

## Démarrage rapide avec Spring Boot

La bibliothèque n'est pas encore publiée : l'installer d'abord avec `mvn install` (JDK 23).

```xml
<dependency>
    <groupId>io.github.jlassiraed</groupId>
    <artifactId>gdpr-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

```yaml
gdpr:
  local:
    key-encryption-key: ${GDPR_KEY_ENCRYPTION_KEY}   # 256 bits en Base64
```

```java
@DataSubjectId("id")
public class Customer {

    private Long id;

    @PersonalData(category = DataCategory.EMAIL)
    private String email;

    @PersonalData(storedIn = "encryptedBirthDate")
    private LocalDate birthDate;

    private String encryptedBirthDate;
}
```

```java
gdpr.protect(customer);              // avant de sauvegarder
gdpr.reveal(customer);               // après avoir lu
gdpr.forget(SubjectId.of("42"));     // les données deviennent illisibles
```

Exemples exécutables : voir [Exemples](#exemples).

## Avec JPA / Hibernate

Si l'application utilise Hibernate (Spring Data JPA par exemple), rien d'autre à faire : les entités qui déclarent `@PersonalData` sont chiffrées à l'écriture et déchiffrées à la lecture, sans appeler `protect` ni `reveal`. Les clés sont stockées dans la table `gdpr_subject_key`, qu'il faut créer (`ddl-auto` ou migration).

- L'identifiant du propriétaire doit être connu avant l'insertion : pas de colonne d'identité.
- La colonne doit être assez large, car une valeur chiffrée est plus longue (`@Column(length = 512)` pour un e-mail).
- Chiffrer sur place : `@PersonalData` sur un champ `String` de la colonne. Avec `storedIn`, les deux champs doivent être des colonnes.
- SQL natif, projections JPQL et mises à jour en masse voient les valeurs chiffrées.
- L'unité de persistance doit être locale aux ressources (pas de JTA), et un `@EntityScan` personnalisé doit couvrir `io.github.jlassiraed.gdpr.adapter.jpa.key.domain`.

## Propriétaire des données

| Besoin | Moyen |
|---|---|
| Le donner explicitement | `gdpr.protect(entity, subjectId)` |
| Le lire dans l'objet | `@DataSubjectId("id")` sur la classe |
| Le lire dans un objet référencé | `@BelongsToSubject` sur la référence |
| Utiliser un contexte courant | déclarer un bean `SubjectContext`, puis `context.callAs(subjectId, ...)` |
| Autre règle | implémenter `DataSubjectResolver` |

Un seul résolveur est actif : en déclarer un remplace la lecture des annotations. Sans propriétaire, rien n'est chiffré et une erreur est levée. L'utilisateur connecté n'est jamais supposé propriétaire.

## Types pris en charge

- `String`, `char[]`, `Character`, `Boolean`, `UUID`, enums.
- Tous les wrappers numériques, `BigInteger`, `BigDecimal`.
- `java.time` et `java.util.Date`.
- Tableaux d'objets, `List`, `Set`, `Map` de ces types.
- Tout autre type avec un `ValueCodec<T>`.

Les types primitifs sont refusés. Un champ non `String` demande `storedIn`.

## Règles à connaître

- `protect` et `reveal` modifient l'objet. En cas d'erreur, il reste inchangé.
- Avec `storedIn`, `protect` déplace la valeur et `reveal` la ramène : rappeler `protect` avant de sauvegarder.
- Une valeur chiffrée est liée au nom de son champ. **Renommer un champ rend ses données illisibles.**
- Dans une application Spring Boot, les déclarations invalides font échouer le démarrage.

## Garanties et limites

- AES-256-GCM, nonce unique, une clé par personne, elle-même chiffrée par la clé principale.
- `forget` détruit la clé de la personne, pas les données ; il interdit d'en recréer une.
- **L'effacement n'est irréversible que si aucune copie de la clé n'existe ailleurs** (sauvegarde, réplique). Supprimer des données et détruire leur clé sont deux actions différentes.
- Les clés et la trace des effacements sont perdues au redémarrage sans `SubjectKeyRepository` persistant : JPA, JDBC, MongoDB et R2DBC en fournissent un.
- Les données chiffrées ne se trient pas. Seule la recherche exacte est possible, avec un index aveugle.
- Les objets imbriqués ne sont chiffrés que si le champ porte `@ProtectNested`. Un `record` peut être la valeur d'un champ `@PersonalData` (avec `storedIn`), mais ses composants ne peuvent pas porter `@PersonalData` : un `record` n'est pas modifiable.

Détails : [effacement](documentation/erasure.md) et [sécurité](documentation/security.md).

## Autres fonctions

| Besoin | Moyen |
|---|---|
| Recherche exacte | `@PersonalData(indexedIn = "...")`, `gdpr.blind-index.key`, `gdpr.searchFingerprints(...)` |
| Masquer la longueur | `@PersonalData(paddedTo = 32)` |
| Export d'une personne | un bean `PersonalDataSource`, puis `gdpr.export(subjectId)` (`JsonExportWriter` pour le JSON) |
| Rétention | `@RetentionPeriod("P1Y")` et `RetentionService` (`dryRun`, `purge`) |
| Audit | un bean `AuditSink`, ou `gdpr.audit.jdbc: true` (avec `gdpr.blind-index.key`) |
| Inventaire | `PersonalDataInventory.of(...)` |
| Données existantes | `Migration` (`scan`, `migrate`) |
| Cache des clés | `gdpr.cache.time-to-live` |
| Rotation de la clé principale | `KeyRotation`, voir [effacement](documentation/erasure.md) |
| Droits sur `forget` et `export` | `gdpr.security.erasure-authority` **et** `gdpr.security.export-authority` |

## Intégrations

Le starter contient JPA, JDBC, MongoDB, Spring Security, Actuator et l'export JSON. Les autres modules s'ajoutent à la demande.

| Module à ajouter | Activation |
|---|---|
| `gdpr-adapter-r2dbc`, `gdpr-adapter-mybatis`, `gdpr-adapter-jooq` | présence de la dépendance |
| `gdpr-provider-vault` | `gdpr.vault.address` |
| `gdpr-provider-azure` | `gdpr.azure.key-id` |
| `gdpr-provider-aws` | `gdpr.aws.key-id` |
| `gdpr-provider-gcp` | `gdpr.gcp.key-name` |

Écrire son propre adaptateur : [documentation/adapters.md](documentation/adapters.md).

## Exemples

Chaque dossier de `examples/` a son README. Les tests se lancent sans Docker.

[plain-java](examples/plain-java/README.md), [spring-boot-basic](examples/spring-boot-basic/README.md), [postgres-jpa](examples/postgres-jpa/README.md), [postgres-jdbc](examples/postgres-jdbc/README.md), [mongodb](examples/mongodb/README.md), [redis](examples/redis/README.md), [keycloak-postgres-jpa](examples/keycloak-postgres-jpa/README.md), [vault-postgres-jpa](examples/vault-postgres-jpa/README.md), [keycloak-vault-postgres-jpa](examples/keycloak-vault-postgres-jpa/README.md), [legacy-migration](examples/legacy-migration/README.md), [mybatis](examples/mybatis/README.md), [jooq](examples/jooq/README.md), [r2dbc](examples/r2dbc/README.md).

## Architecture

Architecture hexagonale, décrite dans [archi.md](.claude/archi.md).

| Modules | Rôle |
|---|---|
| `gdpr-core` | Domaine, ports et cas d'usage (JDK uniquement) |
| `gdpr-crypto` | AES-256-GCM et index aveugle HMAC |
| `gdpr-provider-{local,vault,azure,aws,gcp}` | Protection des clés |
| `gdpr-adapter-{jpa,jdbc,mongodb,r2dbc,mybatis,jooq}` | Persistance |
| `gdpr-security-spring` | Utilisateur connecté et contrôle d'accès |
| `gdpr-export-json`, `gdpr-actuator` | Export JSON, métriques et santé |
| `gdpr-spring-boot-autoconfigure`, `gdpr-spring-boot-starter` | Assemblage Spring Boot |
