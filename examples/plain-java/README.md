# Exemple : Java sans Spring ni base de données

Montre `protect`, `reveal` et `forget` sur un objet Java simple, avec `@DataSubjectId` et une liste.

## Prérequis

- JDK 23 et Maven

## Lancement

Depuis la racine du projet, installer la bibliothèque puis lancer l'exemple :

```shell
mvn install
mvn -f examples/plain-java/pom.xml compile exec:java
```

Tests de l'exemple : `mvn -f examples/plain-java/pom.xml test`

## Résultat attendu

1. Avant `protect` : le nom, l'email, la date de naissance et les téléphones sont en clair.
2. Après `protect` : le nom et l'email commencent par `gdpr:`, `birthDate` et `phones` valent `null`, et leurs valeurs chiffrées sont dans les champs `encrypted…`.
3. Après `reveal` : les valeurs d'origine reviennent.
4. Après `forget` : les données restent chiffrées et ne peuvent plus être lues.

Les clés et les enregistrements d'effacement sont gardés en mémoire : ils disparaissent à la fin du programme.
