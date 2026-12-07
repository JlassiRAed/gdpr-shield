---
title: Liste de contrôle avant production
description: Points à vérifier avant d'utiliser la bibliothèque avec de vraies données.
---

# Liste de contrôle avant production

:::warning
La version actuelle est un `SNAPSHOT` sans audit externe : évaluez ce risque avant tout.
:::

**Clés**

- [ ] La clé principale vient d'un KMS ou d'un gestionnaire de secrets, jamais du dépôt.
- [ ] Elle est sauvegardée à part ; sa perte rend tout illisible.
- [ ] La clé d'index de recherche est différente.
- [ ] Un dépôt de clés **persistant** est utilisé (aucun avertissement « in memory » au démarrage).

**Base de données**

- [ ] Les tables `gdpr_*` sont créées par vos migrations, sans `ddl-auto`.
- [ ] Les colonnes chiffrées sont assez larges.
- [ ] La durée de rétention des sauvegardes de la table des clés est connue.

**Code**

- [ ] Aucune requête native, mise à jour en masse ou partielle n'écrit un champ protégé.
- [ ] `SubjectErasedException` est gérée.
- [ ] L'[inventaire](fonctions/audit.md#inventaire-des-données-personnelles) ne signale rien d'oublié.
- [ ] Aucune donnée personnelle dans les logs.

**Effacement et accès**

- [ ] Des `ErasureStep` couvrent empreintes, champs en clair et systèmes tiers.
- [ ] `retryErasures()` est planifié.
- [ ] La liste des effacements est conservée hors de la base, avec une procédure de restauration testée.
- [ ] `forget` et `export` sont protégés.

**Vérification**

- [ ] Testé avec votre base et votre KMS réels : les doublures ne suffisent pas.
