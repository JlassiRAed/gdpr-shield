# Site de documentation

Node.js 20 ou plus.

```shell
npm install
npm start        # http://localhost:3000, avec rechargement
npm run build    # site statique dans build/, échoue sur un lien cassé
```

Le français (`docs/`) est la langue par défaut ; l'anglais est dans `i18n/en/` et servi sous `/en/`. Une page modifiée doit l'être dans les deux langues. `npm start` ne sert qu'une langue (ajoutez `-- --locale en` pour l'anglais) : pour tester le menu FR/EN, lancez `npm run build` puis `npm run serve`.

Les pages sont dans `docs/`, le menu dans `sidebars.js`. `llms.txt` et `llms-full.txt` sont générés à partir des pages par `scripts/generate-llms.js`.
