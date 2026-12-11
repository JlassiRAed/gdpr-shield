# Contribuer

## Construire

JDK 23 et Maven.

```shell
mvn install
for pom in examples/*/pom.xml; do mvn -f "$pom" test; done
```

## Publier sur Maven Central

À faire une fois : un compte [Central Portal](https://central.sonatype.com), le namespace `io.github.jlassiraed` vérifié, une clé GPG publiée sur un serveur de clés, et dans `~/.m2/settings.xml` un serveur `central` contenant le jeton du portail.

Pour chaque version : retirer `-SNAPSHOT` (`mvn versions:set -DnewVersion=1.0.0`), puis :

```shell
mvn -Prelease clean deploy
```

L'envoi est vérifié par le portail ; la publication, irréversible, se confirme à la main sur le portail. Maven 4 n'est pas pris en charge par le plugin.

## Règles

- Code simple et lisible ; les règles complètes sont dans [CLAUDE.md](.claude/CLAUDE.md).
- Architecture hexagonale ([archi.md](.claude/archi.md)), vérifiée par `ArchitectureTest` et Maven Enforcer.
- Ordre de réalisation : [roadmap.md](.claude/roadmap.md). Besoins : [productbacklog.md](.claude/productbacklog.md).
- Chaque changement vient avec ses tests.
- Aucune donnée personnelle réelle ni secret réel, y compris dans les tests.
- Aucune valeur personnelle ni clé dans les logs et les messages d'exception.

Nouvel adaptateur : [documentation/adapters.md](documentation/adapters.md).

## Licence et sécurité

Toute contribution est publiée sous licence [Apache-2.0](LICENSE). Pour une faille de sécurité, suivre [SECURITY.md](SECURITY.md) : pas d'issue publique.
