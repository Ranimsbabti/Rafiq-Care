# rafiq-care-api

API Spring Boot de Rafiq Care. L'installation, les secrets et les comptes de démonstration sont expliqués dans le [README principal](../README.md).

- **Routes** : [docs/openapi.yaml](../docs/openapi.yaml). Pour les lire dans une page web, ouvre ce fichier dans https://editor.swagger.io.
- **Tests** : `mvn test`

## Organisation du code

Un dossier par module dans `tn.rafiqcare.api`. Chacun suit le même découpage : `Controller` (routes), `Service` (règles), `Repository` (SQL), `Dtos` (formats JSON).

| Dossier | Module |
|---|---|
| `auth`, `user`, `consent` | M1 inscription, M2 profil |
| `health` | M3 espace santé |
| `kb`, `chat`, `organisation` | M4 bibliothèque, M5 chat, M6 annuaire |
| `mydata`, `game`, `survey` | M7 mes données, M8 jeu, M9 enquête |
| `staff` | B1 à B7, back-office |
| `security`, `crypto`, `config`, `error`, `common` | Jetons, chiffrement, réglages, erreurs, listes fermées |

## Choix de conception

- **Empreinte du téléphone** : HMAC-SHA256 avec un secret du serveur. On retrouve un compte sans déchiffrer, et l'empreinte ne sert à rien sans le secret.
- **Pas d'énumération** : `request-code` répond pareil, que le numéro existe ou non.
- **Consentement côté serveur** : `ConsentService.requireActive(...)` appelle la fonction SQL `has_active_consent` avant toute lecture de santé.
- **Requêtes paramétrées** (`?`) : protection contre l'injection SQL.
- **Transactions** : l'inscription et l'effacement d'un compte se font en entier ou pas du tout.
- **Double contrôle des listes** : `Patterns.java` donne une erreur claire, et les CHECK de la base restent la dernière barrière.
