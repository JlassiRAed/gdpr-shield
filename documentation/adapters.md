# Créer un adaptateur de persistance

Il n'existe pas d'interface unique `PersistenceAdapter` : un adaptateur remplit un ou deux rôles distincts, chacun avec un port précis du cœur.

## Rôle 1 : protéger les objets de l'application

L'adaptateur appelle le port d'entrée `Gdpr` au moment où la technologie lit ou écrit un objet.

1. Ignorer les classes pour lesquelles `gdpr.hasPersonalData(type)` est faux.
2. Avant l'écriture : `gdpr.protect(entity)`, écrire, puis `gdpr.reveal(entity)` dans un `finally`, pour que l'application garde des valeurs en clair.
3. Après la lecture : `gdpr.reveal(entity)`.
4. Ne jamais écrire si `protect` a échoué.
5. Documenter les opérations qui contournent l'interception (mises à jour en masse, requêtes natives).

Exemples : `GdprIntegrator` (Hibernate), `GdprMongoCallbacks` (Spring Data MongoDB).

## Rôle 2 : stocker les clés

Implémenter `SubjectKeyRepository`, dont la Javadoc fixe le contrat : une seule clé par personne même en cas d'appels concurrents, isolation des tenants, trace définitive des effacements, aucune donnée personnelle dans les erreurs.

Vérifier l'implémentation avec le test de contrat commun, publié dans le `test-jar` de `gdpr-core` :

```java
class MySubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    @Override
    protected SubjectKeyRepository newRepository() {
        return new MySubjectKeyRepository(emptyStore());
    }
}
```

Déclarer ensuite l'implémentation comme bean Spring : elle remplace les autres.

## Vérification au démarrage

Avec Spring Boot, toutes les classes annotées des packages de l'application sont validées au démarrage. Un adaptateur sans Spring peut appeler `gdpr.validate(type)`.
