# Rafiq Care

Application Android qui accompagne les femmes touchées par le cancer : information, orientation et soutien, en arabe, français et anglais. Projet étudiant GLSI3.

**Toutes les données sont fictives.** L'application ne pose aucun diagnostic et ne donne aucune posologie.

## Contenu du dépôt

| Dossier | Rôle | Technologies |
|---|---|---|
| `rafiq-care-app` | Application Android : utilisatrices (M1 à M9) et espace équipe (B1 à B7) | Java, Retrofit |
| `rafiq-care-api` | API, et version web du back-office | Java 21, Spring Boot 3.5 |
| `database` | Schéma, données fictives et script qui les génère | PostgreSQL |
| `docs` | [Documentation de l'API](docs/openapi.yaml), [dictionnaire des données](docs/dictionnaire-donnees.md) | OpenAPI 3 |

```mermaid
flowchart LR
    A["Application Android"] -->|"JSON + jeton"| B["API Spring Boot"]
    W["Back-office web"] -->|"JSON + jeton"| B
    B -->|SQL| D[("PostgreSQL")]
```

## Installation

Il faut un JDK 21 ou plus, PostgreSQL, IntelliJ IDEA, Android Studio et un téléphone Android 8 ou plus.

### 1. La base

Dans pgAdmin, crée une base nommée `Rafiq care`, puis exécute dans cet ordre :

1. `database/01_schema.sql`
2. `database/seed/02_seed.sql`

**Attention : `01_schema.sql` efface tout ce que contient la base** avant de la recréer.

Le seed crée 200 utilisatrices, 50 fiches, 30 services et 500 messages. Pour le régénérer à l'identique :

```
python database/seed/generate_seed.py --out database/seed/02_seed.sql
```

### 2. Les secrets de l'API

Crée `rafiq-care-api/src/main/resources/application-local.yml`. Ce fichier est ignoré par Git et ne doit **jamais** être publié.

```yaml
spring:
  datasource:
    password: "mot de passe PostgreSQL"

app:
  security:
    jwt-secret: "phrase aléatoire de 32 caractères minimum"
    phone-pepper: "autre phrase aléatoire de 16 caractères minimum"
    enc-key: "clé de 32 octets en Base64"
  sms:
    expose-code: true       # développement seulement : affiche le code SMS simulé
  staff:
    demo-password: "10 caractères minimum"
```

Pour créer `enc-key`, dans PowerShell :

```powershell
$b = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
[Convert]::ToBase64String($b)
```

Ne change plus `enc-key` ni `phone-pepper` ensuite : les comptes déjà créés ne pourraient plus se connecter.

### 3. L'API

Dans IntelliJ, lance `RafiqCareApplication` avec l'argument `--spring.profiles.active=local`. L'API écoute sur le port 8081.

### 4. L'application

1. Ouvre `rafiq-care-app` dans Android Studio et branche le téléphone, débogage USB activé.
2. Relie le téléphone à l'API. À refaire à chaque branchement :

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8081 tcp:8081
```

3. Lance l'application. Pour une connexion Wi-Fi ou un émulateur, change l'adresse dans `ApiConfig.java`.

## Comptes de démonstration

**Utilisatrice** : crée un compte dans l'application avec un numéro fictif. Les comptes du seed ne peuvent pas se connecter, car leurs numéros sont volontairement invalides.

**Équipe** : bouton « Espace équipe » de l'écran de bienvenue, ou http://localhost:8081/admin. Le mot de passe est celui de `demo-password`.

| Identifiant | Rôle | Accès |
|---|---|---|
| `ds-01@chifaa.test` | Responsable des données | Demandes, annuaire, journal d'accès |
| `cr-01@chifaa.test` | Relecteur clinique | Approbation et retrait des fiches |
| `sr-01@chifaa.test` | Référent sécurité | File de sécurité |
| `ct-01@chifaa.test` | Équipe contenu | Fiches, annuaire |
| `ad-01@chifaa.test` | Administrateur | Tout |

`demo-password` ne s'applique qu'aux comptes qui ont encore le faux mot de passe du seed.

## Tests

| Tests | Commande | Besoin |
|---|---|---|
| API : consentements, droits, détection de détresse | `mvn test` dans `rafiq-care-api` | Rien d'autre |
| Interface : inscription, bilan, conversation avec détresse | Android Studio, dossier `androidTest`, « Run Tests » | Un téléphone branché et déverrouillé, animations désactivées |

Les tests d'interface utilisent une fausse API : ni serveur, ni base.

## Protection des données

- **Pseudonymisation** : `user_pid` relie les tables. Le téléphone et le nom sont seulement dans `identities`, chiffrés en AES-256-GCM.
- **Consentement** : un accord par finalité, avec sa version et sa date. L'API le vérifie avant toute lecture de santé.
- **Droits** : l'identité vient du jeton, valable 60 minutes. Les rôles de l'équipe sont vérifiés par l'API à chaque appel.
- **Traçabilité** : la consultation des alertes et des demandes par l'équipe est inscrite dans `access_log`, que même la base interdit de modifier.
- **Effacement** : supprimer un compte efface ses données. Les consentements, les demandes et les alertes restent comme preuve, sans lien avec la personne.
- **Sur le téléphone** : le jeton est chiffré. La copie hors ligne contient seulement l'annuaire et les fiches lues, et elle est effacée à la déconnexion.

## Limites connues

- L'API est en **HTTP** en développement. Une mise en service exige HTTPS.
- Les SMS sont **simulés**.
- Les mots-clés de détresse et les textes de consentement sont **provisoires** : ils doivent être fournis ou validés par CHIFAA et l'encadrant. Aucun numéro d'urgence n'est inventé.
- La **double authentification** de l'équipe est prévue dans la base, mais pas programmée.
- Les questions du jeu sont en français seulement.
