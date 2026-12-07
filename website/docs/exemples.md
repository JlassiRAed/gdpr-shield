---
title: Exemples
description: Les projets exécutables du dossier examples.
---

# Exemples

Chaque dossier de `examples/` est un projet autonome avec son `README.md`. Les données y sont fictives et les secrets sont des valeurs de démonstration, à ne jamais réutiliser.

Commencez toujours par installer la bibliothèque :

```bash
mvn install
```

| Exemple | Ce qu'il montre | Pourquoi le lire | Docker |
|---|---|---|---|
| `plain-java` | Assemblage manuel | Comprendre la mécanique | Non |
| `spring-boot-basic` | Starter seul | Premier pas Spring | Non |
| `postgres-jpa` | Chiffrement transparent, recherche, export | Le cas le plus courant | Oui |
| `postgres-jdbc` | `protect` / `reveal` manuels | SQL écrit à la main | Oui |
| `mongodb` | Documents | Base documentaire | Oui |
| `redis` | Stockage sans adaptateur | N'importe quel stockage | Oui |
| `mybatis`, `jooq`, `r2dbc` | Autres accès aux données | Selon votre pile | Oui |
| `keycloak-postgres-jpa` | Utilisateurs Keycloak | API sécurisée, multi-tenant | Oui |
| `vault-postgres-jpa` | Vault en mode délégué | Clés externes | Oui |
| `keycloak-vault-postgres-jpa` | Les deux | Cas complet | Oui |
| `legacy-migration` | Données existantes | Adopter la bibliothèque | Oui |

## Lancer un exemple

Sans Docker :

```bash
mvn -f examples/spring-boot-basic/pom.xml spring-boot:run
```

Avec Docker (remplacez le nom) :

```bash
docker compose -f examples/postgres-jpa/docker-compose.yml up -d
mvn -f examples/postgres-jpa/pom.xml spring-boot:run
```

`plain-java` se lance avec `mvn -f examples/plain-java/pom.xml compile exec:java`.

## Tester

Les tests des exemples n'ont pas besoin de Docker :

```bash
mvn -f examples/postgres-jpa/pom.xml test
```

Un parcours conseillé : `plain-java`, puis `spring-boot-basic`, puis l'exemple de votre base, puis Keycloak ou Vault.
