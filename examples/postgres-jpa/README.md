# Exemple : Spring Boot, JPA et PostgreSQL

Les entités JPA sont chiffrées de façon transparente : le code de l'application lit et écrit des valeurs en clair, la base ne contient que des valeurs chiffrées. Les clés de chiffrement des personnes sont stockées, elles aussi chiffrées, dans la table `gdpr_subject_key`.

## Prérequis

- JDK 23 et Maven
- Docker (pour PostgreSQL)

## Lancement

Depuis la racine du projet :

```shell
mvn install
docker compose -f examples/postgres-jpa/docker-compose.yml up -d
mvn -f examples/postgres-jpa/pom.xml spring-boot:run
```

Tests de l'exemple, sans Docker (ils utilisent H2) : `mvn -f examples/postgres-jpa/pom.xml test`

## Résultat attendu

```text
In the database: gdpr:...
Read back:       jane@example.com
Found by e-mail: true
Export:          {"records":[{"source":"customers","type":"Customer","data":{"email":"jane@example.com"}}]}
After forget:    The data subject has been erased
```

## Ce qu'il faut retenir

- Il suffit d'annoter le champ : `@PersonalData` sur `email`, `@DataSubjectId("id")` sur la classe. L'identifiant doit être connu avant l'insertion : il est attribué par l'application (ici un `UUID`), pas par une colonne d'identité.
- La recherche par e-mail compare des empreintes HMAC (`indexedIn`) : égalité exacte seulement, et l'empreinte révèle quels enregistrements ont la même valeur. Elle n'est pas supprimée par `forget`.
- `export` ne contient que ce que renvoient les `PersonalDataSource` déclarées.
- La colonne doit être assez large : une valeur chiffrée est plus longue que la valeur en clair (`@Column(length = 512)`).
- `ddl-auto: update` crée les tables, dont `gdpr_subject_key`, pour cette démonstration. En production, créer la table avec vos migrations.
- Les requêtes qui lisent directement la colonne chiffrée (SQL natif, projections JPQL, mises à jour en masse) voient la valeur chiffrée, et on ne peut pas filtrer sur sa valeur en clair.
- Si l'application déclare son propre `@EntityScan`, il doit aussi couvrir le package `io.github.jlassiraed.gdpr.adapter.jpa.key.domain`.

## Clé de chiffrement

`application.yml` contient une valeur publique de démonstration. Pour toute autre utilisation, fournir une clé de 256 bits en Base64 dans la variable `GDPR_KEY_ENCRYPTION_KEY`.
