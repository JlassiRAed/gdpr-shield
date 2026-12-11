# Matrice de compatibilité

Seules les versions listées ont été testées. Les autres ne sont ni garanties ni exclues.

| Base | Version |
|---|---|
| Java | 23 (minimum) |
| Spring Boot | 4.2.0 |
| Spring Framework | 7.1.0 |

| Intégration | Version testée | Testée avec |
|---|---|---|
| JPA / Hibernate | 7.4.15 | H2 ; PostgreSQL 17 réel (exemples `postgres-jpa`, `legacy-migration`) |
| JDBC | JDK | H2 ; PostgreSQL 17 réel (exemple `postgres-jdbc`) |
| jOOQ | 3.21.9 | H2 ; PostgreSQL 17 réel (exemple `jooq`) |
| MyBatis | 3.5.19 | H2 ; PostgreSQL 17 réel (exemple `mybatis`) |
| R2DBC | SPI 1.0.0 | r2dbc-h2 ; PostgreSQL 17 réel (exemple `r2dbc`) |
| Spring Data MongoDB | 5.2.0 | mongo-java-server (serveur simulé) ; MongoDB réel (exemple `mongodb`) |
| Redis (exemple, API manuelle) | — | jedis-mock (serveur simulé) ; Redis réel (exemple `redis`) |
| Spring Security | 7.2.0 | tests sans serveur Keycloak ; Keycloak 26.4 réel (exemple `keycloak-postgres-jpa`) |
| HashiCorp Vault | API Transit | faux serveur HTTP ; Vault 1.21 en mode dev réel (exemples `vault-postgres-jpa`, `keycloak-vault-postgres-jpa`) |
| Azure Key Vault | SDK 4.13.0 | client simulé |
| AWS KMS | SDK 2.59.16 | client simulé |
| Google Cloud KMS | SDK 2.106.0 | client simulé |

**Vérifié en conditions réelles** (Docker, 2026-12-11) : PostgreSQL 17, MongoDB 8, Redis 8, Keycloak 26.4 et Vault 1.21 (mode dev), via les 11 exemples qui ont des services. Les tests des adaptateurs JPA et MongoDB, dont la suppression des empreintes et le renouvellement d'une DEK (JPA), ont aussi été rejoués à la main sur PostgreSQL 17 et MongoDB 8. La CI, elle, utilise H2 et des serveurs simulés.

**Jamais vérifiés avec le vrai service** : Azure Key Vault, AWS KMS et Google Cloud KMS (clients simulés seulement), ainsi que Vault hors mode dev (authentification, TLS, politiques).

Le port PostgreSQL des exemples est 5433, pour ne pas entrer en conflit avec un PostgreSQL installé localement sur 5432.
