---
title: Migrer des données existantes
description: Chiffrer par lots des données déjà enregistrées en clair.
---

# Migrer des données existantes

Code complet : [`examples/legacy-migration`](../exemples.md).

## Avant de commencer

1. **Sauvegardez** la base.
2. **Élargissez** les colonnes.
3. Arrêtez les écritures, ou déployez d'abord une version qui chiffre les nouvelles données.

## Étape 1 : décrire la source

```java
@Repository
class CustomerMigrationSource implements MigrationSource {

    private final JdbcClient jdbc;

    CustomerMigrationSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String name() {
        return "customers";
    }

    @Override
    public List<MigrationCandidate> nextBatch(Optional<String> after, int size) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id > ? ORDER BY id FETCH FIRST ? ROWS ONLY")
                .params(after.map(Long::parseLong).orElse(0L), size)
                .query((row, number) -> new MigrationCandidate(Long.toString(row.getLong("id")), read(row)))
                .list();
    }

    @Override
    public void save(Object entity) {
        Customer customer = (Customer) entity;
        jdbc.sql("UPDATE customer SET email = ? WHERE id = ?")
                .params(customer.email, customer.id)
                .update();
    }

    @Override
    public Object reload(String cursor) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id = ?")
                .param(Long.parseLong(cursor))
                .query((row, number) -> read(row))
                .single();
    }

    private static Customer read(ResultSet row) throws SQLException {
        return new Customer(row.getLong("id"), row.getString("email"));
    }
}
```

| Méthode | Pourquoi |
|---|---|
| `nextBatch` | Lit par lots dans un ordre **stable**, pour pouvoir reprendre |
| `save` | Écrit l'objet chiffré |
| `reload` | Relit ce qui a été écrit, pour le **vérifier** |

Le curseur apparaît dans les rapports : n'y mettez pas de donnée personnelle.

## Étape 2 : garder la progression

Implémentez `MigrationCheckpoint` (`load`, `save`) et persistez-le : une migration interrompue reprend où elle s'était arrêtée.

## Étape 3 : simuler, migrer, contrôler

```java
Migration migration = new Migration(gdpr, checkpoint, 100);

migration.scan(source);      // pending=2, rien n'est modifié
migration.migrate(source);   // migrated=2, failed=[]
migration.scan(source);      // pending=0
```

Les objets déjà protégés sont ignorés. Un échec de chiffrement ou de vérification n'arrête pas les autres : son curseur est dans `failed`.

:::caution
La progression avance même pour les objets en échec. Corrigez la cause, puis traitez les curseurs listés (ou remettez la progression à zéro : les objets déjà chiffrés seront ignorés).
:::

Les sauvegardes antérieures à la migration contiennent toujours les valeurs **en clair**.
