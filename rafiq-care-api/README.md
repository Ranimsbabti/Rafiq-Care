# rafiq-care-api

API Spring Boot de **Rafiq Care** (projet GLSI3). Module M1 : inscription, consentements, connexion par code SMS simulé, JWT.
Toutes les données sont **fictives**.

## Prérequis
- JDK 21 ou plus (ton JDK 25 convient), Maven (ou IntelliJ/Eclipse qui l'intègre)
- PostgreSQL avec la base `chifaa` chargée (`01_schema.sql` puis `02_seed.sql`)

## Secrets (jamais dans Git)
Quatre variables d'environnement. Dans PowerShell, dans le terminal où tu lances l'API :

```powershell
$env:DB_PASSWORD  = "ton_mot_de_passe_postgres"
$env:JWT_SECRET   = "une-longue-phrase-aleatoire-de-32-caracteres-minimum"
$env:PHONE_PEPPER = "un-autre-secret-aleatoire-16-car-min"
# clé AES-256 : 32 octets aléatoires en Base64
$env:ENC_KEY = [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
$env:SMS_EXPOSE_CODE = "true"    # DEV seulement : renvoie le code SMS dans la réponse
```

Garde la même `ENC_KEY` et le même `PHONE_PEPPER` entre deux lancements : sinon les comptes déjà créés
ne peuvent plus se connecter (le hash du téléphone change) ni être déchiffrés.

## Lancer
```
mvn spring-boot:run
mvn test
```

## Endpoints M1
| Méthode | Route | Rôle |
|---|---|---|
| POST | /api/auth/register | Crée le compte (âge 18+, consentements, téléphone chiffré) |
| POST | /api/auth/request-code | Demande un code SMS (simulé) |
| POST | /api/auth/verify-code | Échange le code contre un jeton JWT |
| GET | /api/me | Mon profil (jeton requis) |
| GET | /api/me/consents | Mes consentements (jeton requis) |

Exemple d'inscription :
```json
{ "phone": "22123456", "ageConfirmed18Plus": true, "ageBand": "40-49",
  "governorate": "TN-11", "preferredLanguage": "French", "displayName": null,
  "consents": { "serviceUse": true, "healthData": false, "survey": false } }
```

## Comptes du seed
Les téléphones du seed sont hachés avec un SHA-256 simple, pas avec le HMAC de l'API : ces comptes ne peuvent
pas se connecter. Pour la démo, crée un compte via `/api/auth/register`.

## Choix de conception (à savoir expliquer)
- **Pseudonymisation** : le jeton ne contient que `user_pid`. Téléphone et nom restent chiffrés (AES-256-GCM) dans `identities`.
- **phone_hash = HMAC-SHA256 + poivre serveur** : retrouver un compte sans déchiffrer, et un hash non « rejouable » sans le secret.
- **Anti-énumération** : `request-code` répond pareil que le numéro existe ou non.
- **Consentement côté serveur** : `ConsentService.requireActive(...)` appelle la fonction SQL `has_active_consent`. À utiliser avant toute lecture santé (M3).
- **Requêtes paramétrées** (`?`) : protection contre l'injection SQL.
- **Transaction** à l'inscription : aucun compte à moitié créé.
