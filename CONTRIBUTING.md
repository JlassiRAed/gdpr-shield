# Contribuer

## Construire

JDK 23 et Maven.

```shell
mvn install
for pom in examples/*/pom.xml; do mvn -f "$pom" test; done
```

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
