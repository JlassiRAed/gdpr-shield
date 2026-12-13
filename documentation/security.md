# Sécurité : garanties et limites

## Chiffrement

- AES-256-GCM, un nonce neuf à chaque appel, une clé de données par personne.
- Un échec bloque l'opération : aucune valeur n'est écrite en clair à la place.
- Les messages d'erreur ne contiennent ni valeur personnelle ni clé.
- Avec le provider local, la sécurité repose sur le secret de la clé principale : la fournir par un gestionnaire de secrets, jamais dans le dépôt.

La bibliothèque n'a fait l'objet d'aucun audit de sécurité externe.

## Identifiant de la personne

- `SubjectId` doit être un identifiant technique opaque (UUID, clé primaire), jamais un email ou un nom : la trace d'effacement et la table `gdpr_erasure` le conservent après l'effacement.
- L'audit JDBC n'enregistre qu'une empreinte HMAC de l'identifiant, avec la clé d'index aveugle.
- En mode Vault `delegated`, le nom de chaque clé est aléatoire.

## Recherche sur les données chiffrées (index aveugle)

- Comparaison exacte uniquement : ni tri, ni préfixe, ni intervalle. La valeur doit être écrite exactement comme lors de sa protection.
- Une empreinte révèle quelles lignes portent la même valeur. Éviter les champs à peu de valeurs possibles (booléen, genre, pays).
- La clé d'index est indépendante des clés de chiffrement. Qui la détient peut tester des valeurs candidates.
- **Empreintes et `forget`.** Avec Spring Boot, JPA et MongoDB les suppriment à l'effacement, via `@DataSubjectId` (et `@BelongsToSubject` en JPA). Avec JDBC, jOOQ, MyBatis, R2DBC ou un résolveur de propriétaire personnalisé, l'application doit les effacer avec un `ErasureStep`.
- Après changement de clé, garder l'ancienne dans `gdpr.blind-index.previous-keys` jusqu'à ce que les données soient réenregistrées.

## Contournements possibles

| Voie | Effet |
|---|---|
| SQL natif, mises à jour en masse JPQL | lisent et écrivent sans protection |
| MyBatis avec paramètres séparés, `Map` ou liste | valeurs écrites en clair |
| Champ sans `@PersonalData` | non protégé ; contrôler avec `PersonalDataInventory` |

## Accès

`forget`, `retryErasures` et `export` ne sont contrôlés que si `gdpr.security.erasure-authority` et `gdpr.security.export-authority` sont définis. Le contrôle passe par le port `AccessPolicy` : une application peut déclarer son propre bean `AccessPolicy` pour une autre règle. Un refus lève l'`AccessDeniedException` du cœur (`core.access.domain`), avant toute action et tout audit ; dans une application web, le starter y répond par un 403 (`ProblemDetail`). L'utilisateur connecté n'est jamais supposé propriétaire des données.

Voir aussi [effacement](erasure.md).
