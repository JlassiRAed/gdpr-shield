---
title: Compatibilité
description: Versions testées et niveau de vérification.
---

# Compatibilité

Seules les versions listées ont été testées. Les autres ne sont ni garanties ni exclues.

| Base | Version |
|---|---|
| Java | 23 (minimum) |
| Spring Boot | 4.2.0 |
| Spring Framework | 7.1.0 |

| Intégration | Version testée | Testée avec |
|---|---|---|
| JPA / Hibernate | 7.4.15 | H2 ; PostgreSQL 17 pour la version 0.2 de l'exemple seulement |
| JDBC | JDK | H2 |
| jOOQ | 3.21.9 | H2 |
| MyBatis | 3.5.19 | H2 |
| R2DBC | SPI 1.0.0 | r2dbc-h2 |
| Spring Data MongoDB | 5.2.0 | serveur simulé (mongo-java-server) |
| Redis (API manuelle) | — | serveur simulé (jedis-mock) |
| Spring Security | 7.2.0 | sans serveur Keycloak |
| HashiCorp Vault | API Transit | faux serveur HTTP |
| Azure Key Vault | SDK 4.13.0 | client simulé |
| AWS KMS | SDK 2.59.16 | client simulé |
| Google Cloud KMS | SDK 2.106.0 | client simulé |

**Aucun de ces services n'a été vérifié en conditions réelles**, hormis PostgreSQL comme indiqué. Les fichiers `docker-compose.yml` des exemples n'ont pas tous été exécutés.
