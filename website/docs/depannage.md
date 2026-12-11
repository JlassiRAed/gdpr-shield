---
title: Dépannage
description: Erreurs fréquentes, causes et solutions.
---

# Dépannage

| Symptôme | Cause | Solution |
|---|---|---|
| `Set gdpr.local.key-encryption-key ...` au démarrage | Aucune clé ni KMS | Définir la propriété ou déclarer un `KeyManagementProvider` |
| `gdpr.local.key-encryption-key is not valid Base64` | Valeur mal encodée | Regénérer la clé |
| `The key encryption key must be 256 bits long` | Longueur incorrecte | Utiliser 32 octets |
| `GDPR Shield keeps keys in memory` | Pas de dépôt persistant | Ajouter JPA, JDBC ou MongoDB |
| `No data subject can be determined` | Propriétaire inconnu | Voir [Propriétaire](guide/proprietaire.md) ; vérifier que l'identifiant n'est pas nul |
| `@DataSubjectId` ignoré | Un bean `DataSubjectResolver` ou `SubjectContext` le remplace | Retirer le bean ou l'étendre |
| `... is not a String and needs storedIn` | Type non texte | Ajouter un champ compagnon |
| `... has searchable fields: configure a blind indexer` | Pas de clé d'index | Définir `gdpr.blind-index.key` |
| `The value of field X belongs to another field` | Champ renommé ou valeur recopiée | Revenir à l'ancien nom ; pour renommer, déchiffrer puis rechiffrer |
| Erreur de longueur à l'insertion | Colonne trop étroite | `@Column(length = 512)` ou plus |
| Valeurs en clair dans la base | Requête qui contourne l'interception | Voir [les contournements](securite.md#contournements-possibles) |
| `Decryption failed: wrong key or altered data` | Mauvais propriétaire, donnée modifiée | Vérifier le `SubjectId` et le tenant |
| `Cannot unwrap the data key` | Clé principale changée | Ajouter l'ancienne dans `previous-key-encryption-keys` |
| `gdpr.vault.mode=delegated needs a persistent SubjectKeyRepository` | Pas de base | Ajouter un dépôt persistant |
| `gdpr.audit.jdbc needs gdpr.blind-index.key` | Audit JDBC sans clé d'index aveugle | Définir `gdpr.blind-index.key` |
| Azure non activé | `azure-identity` absent | Ajouter la dépendance |
| Table `gdpr_...` introuvable | Schéma non créé | Voir [les tables](reference/api.md#tables) |
