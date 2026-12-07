# Exemple : Spring Boot avec le starter seul

Une seule dépendance, `gdpr-spring-boot-starter`, et une propriété. Le bean `Gdpr` est prêt à l'emploi.

## Prérequis

- JDK 23 et Maven

## Lancement

Depuis la racine du projet :

```shell
mvn install
mvn -f examples/spring-boot-basic/pom.xml spring-boot:run
```

Tests de l'exemple : `mvn -f examples/spring-boot-basic/pom.xml test`

## Résultat attendu

```text
After protect: gdpr:...
After reveal:  jane@example.com
After forget:  The data subject has been erased
```

Deux avertissements signalent que les clés et les enregistrements d'effacement sont gardés en mémoire : c'est normal pour cet exemple.

## Clé de chiffrement

`application.yml` contient une valeur publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
