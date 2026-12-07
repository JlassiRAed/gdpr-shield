---
title: Compatibility
description: Tested versions and level of verification.
---

# Compatibility

Only the listed versions have been tested. Others are neither guaranteed nor excluded.

| Base | Version |
|---|---|
| Java | 23 (minimum) |
| Spring Boot | 4.2.0 |
| Spring Framework | 7.1.0 |

| Integration | Tested version | Tested with |
|---|---|---|
| JPA / Hibernate | 7.4.15 | H2; PostgreSQL 17 for the 0.2 version of the example only |
| JDBC | JDK | H2 |
| jOOQ | 3.21.9 | H2 |
| MyBatis | 3.5.19 | H2 |
| R2DBC | SPI 1.0.0 | r2dbc-h2 |
| Spring Data MongoDB | 5.2.0 | simulated server (mongo-java-server) |
| Redis (manual API) | — | simulated server (jedis-mock) |
| Spring Security | 7.2.0 | without a Keycloak server |
| HashiCorp Vault | Transit API | fake HTTP server |
| Azure Key Vault | SDK 4.13.0 | mocked client |
| AWS KMS | SDK 2.59.16 | mocked client |
| Google Cloud KMS | SDK 2.106.0 | mocked client |

**None of these services has been verified in real conditions**, except PostgreSQL as stated. Not all of the examples' `docker-compose.yml` files have been run.
