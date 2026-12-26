# Dictionnaire des données

Base PostgreSQL de Rafiq Care : **21 tables**, dont 16 principales et 5 tables d'association. Ce document décrit `database/01_schema.sql`, qui reste la référence. Toutes les données sont fictives.

- **PK** : clé primaire. **FK** : clé étrangère. **NN** : obligatoire. **UQ** : unique.
- Les codes **AT-…** et **Q-…** renvoient au catalogue de données de CHIFAA (v0.5). Seuls ceux cités dans le sujet sont indiqués.
- Les dates et heures sont en UTC.

## Écarts avec le sujet

| Point | Sujet | Notre base | Raison |
|---|---|---|---|
| Langues | Darija, French, MSA, Mixed | Arabic, French, English | L'interface existe en arabe, français et anglais. À faire valider par l'encadrant |
| `diagnosis_year` | Limite « année en cours » dans un CHECK | CHECK de 1950 à 2100, année future refusée par l'API | Un CHECK ne doit pas dépendre de la date du jour |
| `phone_hash` | Empreinte du numéro | HMAC-SHA256 avec un secret du serveur | Un simple SHA-256 de numéro se retrouve en essayant tous les numéros |

## Choix multiples

Les traitements, effets secondaires, besoins, sources de soutien et langues sont dans des **tables d'association**, pas dans des tableaux. La clé primaire composée (parent, valeur) interdit les doublons, un CHECK contrôle chaque valeur, et les statistiques se font avec un simple `GROUP BY`.

## Relations

```mermaid
erDiagram
    chat_sessions ||--o{ messages : session_id
    chat_sessions |o--o{ safety_events : session_id
    consents ||--o{ survey_responses : consent_id
    game_modules ||--o{ game_attempts : module_id
    health_checkins ||--o{ checkin_side_effects : checkin_id
    health_profiles ||--o{ health_profile_treatments : user_pid
    kb_items |o--o{ kb_items : superseded_by
    kb_items |o--o{ messages : content_id
    organisations ||--o{ organisation_languages : org_id
    organisations |o--o{ safety_events : org_id
    staff ||--o{ access_log : staff_id
    staff |o--o{ data_requests : handled_by
    staff |o--o{ kb_items : clinical_reviewer
    staff |o--o{ safety_events : reviewer_id
    survey_responses ||--o{ survey_support_sources : response_id
    survey_responses ||--o{ survey_unmet_needs : response_id
    users ||--o{ chat_sessions : user_pid
    users |o--o{ consents : user_pid
    users |o--o{ data_requests : user_pid
    users ||--o{ game_attempts : user_pid
    users ||--o{ health_checkins : user_pid
    users ||--o| health_profiles : user_pid
    users ||--o| identities : user_pid
    users |o--o{ safety_events : user_pid
    users ||--o{ survey_responses : user_pid
```

## Utilisatrices et consentements

### `users`

Profil pseudonyme. Ni nom, ni téléphone.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `user_pid` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant pseudonyme, seule clé qui relie les tables |
| `age_band` | VARCHAR(10) |  | NN<br>valeurs : 18-29, 30-39, 40-49, 50-59, 60+ | Tranche d'âge |
| `governorate` | tn_governorate (CHAR(5)) |  | NN<br>24 codes ISO 3166-2:TN | Gouvernorat de résidence |
| `preferred_language` | VARCHAR(10) |  | NN<br>valeurs : Arabic, French, English | Langue préférée, aussi celle de l'interface |
| `access_channel` | VARCHAR(10) |  | valeurs : App, Web, WhatsApp, Voice | Canal d'accès |
| `age_confirmed_18plus` | BOOLEAN |  | NN<br>toujours TRUE | Confirmation de majorité, toujours vraie |
| `registration_date` | DATE |  | NN<br>par défaut date du jour | Date d'inscription |
| `last_active_date` | DATE |  |  | Dernière activité |

Règles sur plusieurs champs :

- `last_active_date` ≥ `registration_date`

### `identities`

Identifiants directs, chiffrés. Seule table qui contient le téléphone et le nom.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `identity_record_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant de l'enregistrement |
| `user_pid` | UUID | FK → `users.user_pid` | NN<br>UQ<br>ON DELETE CASCADE | Profil associé (1-1) |
| `phone_number_enc` | BYTEA |  | NN | Téléphone chiffré (AES-256-GCM) |
| `phone_hash` | CHAR(64) |  | NN<br>UQ | Empreinte HMAC-SHA256 du téléphone, pour retrouver le compte sans déchiffrer |
| `display_name_enc` | BYTEA |  |  | Prénom ou pseudo chiffré, facultatif |
| `created_at` | TIMESTAMPTZ |  | NN<br>par défaut maintenant | Date de création |

### `consents`

Registre des consentements, un enregistrement par accord et par finalité. Conservé comme preuve.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `consent_id` | VARCHAR(8) | PK | NN<br>format `^CS-[0-9]{5}$`<br>par défaut numéro automatique | Identifiant du consentement |
| `user_pid` | UUID | FK → `users.user_pid` | ON DELETE SET NULL | Personne concernée, vidé à la suppression du compte |
| `consent_purpose` | VARCHAR(25) |  | NN<br>valeurs : Service use, Health data, AI training reuse, Research interview, Survey, Usability test, Recording | Finalité. L'application utilise Service use, Health data et Survey |
| `consent_version` | VARCHAR(10) |  | NN<br>format `^v[0-9]+\.[0-9]+$` | Version du texte accepté |
| `consent_status` | VARCHAR(10) |  | NN<br>valeurs : Given, Withdrawn, Expired | Statut |
| `given_at` | TIMESTAMPTZ |  | NN | Date de l'accord |
| `withdrawn_at` | TIMESTAMPTZ |  |  | Date du retrait |
| `capture_method` | VARCHAR(20) |  | NN<br>valeurs : In-app, Written form, Recorded verbal | Mode de recueil |

Règles sur plusieurs champs :

- `withdrawn_at` ≥ `given_at`
- `withdrawn_at` obligatoire si le statut est `Withdrawn`

## Santé

### `health_profiles`

Parcours de soins déclaré. Lecture interdite sans consentement santé actif.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `user_pid` | UUID | PK<br>FK → `users.user_pid` | NN<br>ON DELETE CASCADE | Utilisatrice (une seule fiche) |
| `cancer_type` | VARCHAR(25) |  | valeurs : Breast, Cervical, Other, Prefer not to say | Type de cancer |
| `care_phase` | VARCHAR(30) |  | valeurs : Suspicion, Diagnosis, Treatment, Surgery, Post-treatment, Remission, Prefer not to say | Étape du parcours (AT-007) |
| `diagnosis_period_band` | VARCHAR(10) |  | valeurs : <1 yr, 1-2 yrs, 3-5 yrs, >5 yrs | Ancienneté du diagnostic, calculée si l'année est donnée |
| `diagnosis_year` | SMALLINT |  | de 1950 à 2100 | Année du diagnostic. L'API refuse une année future |
| `facility_type` | VARCHAR(20) |  | valeurs : Public hospital, Private clinic, Abroad, Prefer not to say | Lieu de prise en charge |
| `fertility_info_interest` | BOOLEAN |  |  | Souhaite des informations sur la fertilité |
| `health_consent_version` | VARCHAR(10) |  | NN<br>format `^v[0-9]+\.[0-9]+$` | Version du consentement santé accepté |
| `updated_at` | TIMESTAMPTZ |  | NN<br>par défaut maintenant | Dernière mise à jour |

### `health_profile_treatments`

Traitements d'un parcours (association).

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `user_pid` | UUID | PK (composée)<br>FK → `health_profiles.user_pid` | NN<br>ON DELETE CASCADE | Parcours concerné |
| `treatment_type` | VARCHAR(20) | PK (composée) | NN<br>valeurs : Surgery, Reconstruction, Chemotherapy, Radiotherapy, Hormone therapy, Targeted therapy, Immunotherapy, Prefer not to say | Un traitement par ligne |

### `health_checkins`

Bilans datés.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `checkin_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant du bilan |
| `user_pid` | UUID | FK → `users.user_pid` | NN<br>ON DELETE CASCADE | Utilisatrice |
| `checkin_date` | DATE |  | NN | Date du bilan |

### `checkin_side_effects`

Effets secondaires d'un bilan (association).

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `checkin_id` | UUID | PK (composée)<br>FK → `health_checkins.checkin_id` | NN<br>ON DELETE CASCADE | Bilan concerné |
| `side_effect` | VARCHAR(25) | PK (composée) | NN<br>valeurs : Fatigue, Nausea, Pain, Hair loss, Sleep problems, Anxiety, Low mood, Appetite change, Skin reaction, Lymphedema, Hot flashes | Un effet par ligne (AT-073) |

## Contenus et annuaire

### `kb_items`

Fiches médicales. Visibles seulement si approuvées et non expirées.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `content_id` | VARCHAR(7) | PK | NN<br>format `^KB-[0-9]{4}$`<br>par défaut numéro automatique | Identifiant de la fiche |
| `clinical_reviewer` | VARCHAR(10) | FK → `staff.staff_id` | ON DELETE RESTRICT | Relecteur qui a approuvé |
| `superseded_by` | VARCHAR(7) | FK → `kb_items.content_id` | ON DELETE SET NULL | Fiche qui remplace celle-ci |
| `title` | VARCHAR(200) |  | NN | Titre |
| `topic` | VARCHAR(50) |  | NN | Sujet (taxonomie provisoire, question Q-08) |
| `content_text` | TEXT |  | NN | Texte |
| `language` | VARCHAR(10) |  | NN<br>valeurs : Arabic, French, English | Langue de la fiche |
| `source_type` | VARCHAR(25) |  | NN<br>valeurs : Guideline, Peer-reviewed article, Institutional site, Clinical expert, Patient association | Type de source (AT-044) |
| `source_reference` | TEXT |  | NN | Citation ou adresse |
| `evidence_level` | VARCHAR(20) |  | valeurs : High, Moderate, Low, Expert opinion | Niveau de preuve |
| `local_applicability` | VARCHAR(20) |  | valeurs : Applies, Needs adaptation, Not applicable | Adaptation au contexte tunisien |
| `content_version` | VARCHAR(10) |  | NN<br>format `^v[0-9]+\.[0-9]+$` | Version |
| `approval_status` | VARCHAR(20) |  | NN<br>valeurs : Draft, Clinically approved, Retired<br>par défaut `Draft` | Statut de validation |
| `review_date` | DATE |  |  | Date de revue |
| `expiry_date` | DATE |  |  | Date d'expiration |
| `is_fictional` | BOOLEAN |  | NN<br>par défaut TRUE | Contenu fictif, non validé |

Règles sur plusieurs champs :

- `expiry_date` > `review_date`
- Une fiche approuvée a une date de revue, une date d'expiration et un relecteur

### `organisations`

Annuaire de services.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `org_id` | VARCHAR(7) | PK | NN<br>format `^ORG-[0-9]{3}$`<br>par défaut numéro automatique | Identifiant du service |
| `org_name` | VARCHAR(200) |  | NN | Nom |
| `service_type` | VARCHAR(30) |  | NN<br>valeurs : Oncology, Psychological, Legal, Fertility, Financial, Peers, Prosthetics and wigs, Transport, CNAM aid | Type de service (AT-032) |
| `governorate` | tn_governorate (CHAR(5)) |  | NN<br>24 codes ISO 3166-2:TN | Gouvernorat |
| `contact_phone` | VARCHAR(20) |  |  | Téléphone du service |
| `address` | TEXT |  |  | Adresse |
| `cost` | VARCHAR(20) |  | valeurs : Free, Covered by CNAM, Paid, Unknown | Coût |
| `verified_date` | DATE |  | NN | Dernière vérification. Alerte après 12 mois |
| `verification_method` | VARCHAR(25) |  | valeurs : Phone call, Site visit, Partner confirmation | Mode de vérification |

### `organisation_languages`

Langues parlées dans un service (association).

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `org_id` | VARCHAR(7) | PK (composée)<br>FK → `organisations.org_id` | NN<br>ON DELETE CASCADE | Service |
| `language` | VARCHAR(10) | PK (composée) | NN<br>valeurs : Arabic, French, English | Une langue par ligne |

## Conversations et sécurité

### `chat_sessions`

Conversations.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `session_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant de la conversation |
| `user_pid` | UUID | FK → `users.user_pid` | NN<br>ON DELETE CASCADE | Utilisatrice |
| `channel` | VARCHAR(10) |  | NN<br>valeurs : App, Web, WhatsApp, Voice | Canal |
| `started_at` | TIMESTAMPTZ |  | NN<br>par défaut maintenant | Début |
| `ended_at` | TIMESTAMPTZ |  |  | Fin |

Règles sur plusieurs champs :

- `ended_at` ≥ `started_at`

### `messages`

Messages et réponses.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `message_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant du message |
| `session_id` | UUID | FK → `chat_sessions.session_id` | NN<br>ON DELETE CASCADE | Conversation |
| `content_id` | VARCHAR(7) | FK → `kb_items.content_id` | ON DELETE SET NULL | Fiche utilisée pour répondre |
| `sender_role` | VARCHAR(15) |  | NN<br>valeurs : User, AI, Human reviewer | Auteur |
| `message_timestamp` | TIMESTAMPTZ |  | NN<br>par défaut maintenant | Date et heure |
| `message_text` | TEXT |  | NN | Texte |
| `detected_language` | VARCHAR(10) |  | valeurs : Arabic, French, English | Langue détectée |
| `topic_tag` | VARCHAR(50) |  |  | Sujet |
| `distress_flag` | BOOLEAN |  | NN<br>par défaut FALSE | Détresse détectée |
| `rephrase_flag` | BOOLEAN |  | NN<br>par défaut FALSE | Question reformulée |
| `error_flag` | BOOLEAN |  | NN<br>par défaut FALSE | Échec ou délai dépassé |
| `response_latency_ms` | INTEGER |  | ≥ 0 | Temps de réponse en millisecondes |
| `kb_version` | VARCHAR(12) |  | format `^KB-[0-9]{8}$` | Version de la base de contenus |
| `user_feedback` | SMALLINT |  | de 1 à 5 | Note de l'utilisatrice, de 1 à 5 |

### `safety_events`

Événements de sécurité. Conservés après la suppression du compte, sans lien avec la personne.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `event_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant de l'événement |
| `user_pid` | UUID | FK → `users.user_pid` | ON DELETE SET NULL | Utilisatrice |
| `session_id` | UUID | FK → `chat_sessions.session_id` | ON DELETE SET NULL | Conversation qui a déclenché l'alerte |
| `reviewer_id` | VARCHAR(10) | FK → `staff.staff_id` | ON DELETE RESTRICT | Référent qui traite |
| `org_id` | VARCHAR(7) | FK → `organisations.org_id` | ON DELETE SET NULL | Service vers lequel elle a été orientée |
| `trigger_type` | VARCHAR(30) |  | NN<br>valeurs : Distress keyword, Self-harm mention, Medical emergency, Diagnosis request, Dosage request, User request, Other | Origine de l'alerte (AT-022) |
| `severity` | VARCHAR(10) |  | NN<br>valeurs : Low, Medium, High, Critical | Gravité |
| `action_taken` | VARCHAR(20) |  | valeurs : Resource shared, Human contacted, Referral, None needed | Action menée |
| `event_status` | VARCHAR(12) |  | NN<br>valeurs : Open, In progress, Resolved, Closed<br>par défaut `Open` | Statut |
| `flagged_at` | TIMESTAMPTZ |  | NN<br>par défaut maintenant | Date de l'alerte |
| `resolved_at` | TIMESTAMPTZ |  |  | Date de résolution. Le délai est calculé, pas stocké |
| `referral_outcome` | VARCHAR(10) |  | valeurs : Contacted, Attended, Declined, Unknown, N/A | Suite de l'orientation |

Règles sur plusieurs champs :

- `resolved_at` ≥ `flagged_at`

## Jeu et enquête

### `game_modules`

Modules du jeu.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `module_id` | VARCHAR(5) | PK | NN<br>format `^GM-[0-9]{2}$`<br>par défaut numéro automatique | Identifiant du module |
| `title` | VARCHAR(200) |  | NN | Titre |
| `topic` | VARCHAR(50) |  | NN | Sujet |
| `active` | BOOLEAN |  | NN<br>par défaut TRUE | Module proposé |

### `game_attempts`

Tentatives et scores.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `attempt_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant de la tentative |
| `user_pid` | UUID | FK → `users.user_pid` | NN<br>ON DELETE CASCADE | Utilisatrice |
| `module_id` | VARCHAR(5) | FK → `game_modules.module_id` | NN<br>ON DELETE RESTRICT | Module |
| `attempt_number` | SMALLINT |  | NN<br>≥ 1 | Numéro de la tentative |
| `pre_score` | SMALLINT |  | de 0 à 100 | Score avant |
| `quiz_score` | SMALLINT |  | de 0 à 100 | Score après |
| `completion_status` | VARCHAR(10) |  | NN<br>valeurs : Started, Completed | Statut |
| `completed_at` | TIMESTAMPTZ |  |  | Date de fin |

Règles sur plusieurs champs :

- (`user_pid`, `module_id`, `attempt_number`) est unique
- `completed_at` obligatoire si le statut est `Completed`

### `survey_responses`

Réponses à l'enquête, liées au consentement qui les autorise.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `response_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant de la réponse |
| `user_pid` | UUID | FK → `users.user_pid` | NN<br>ON DELETE CASCADE | Répondante |
| `consent_id` | VARCHAR(8) | FK → `consents.consent_id` | NN<br>ON DELETE RESTRICT | Consentement enquête |
| `survey_wave` | VARCHAR(5) |  | NN<br>format `^W[0-9]+$` | Vague d'enquête |
| `survey_date` | DATE |  | NN | Date de réponse |
| `time_since_diagnosis_band` | VARCHAR(10) |  | valeurs : <1 yr, 1-2 yrs, 3-5 yrs, >5 yrs | Ancienneté du diagnostic |
| `quality_of_life_score` | NUMERIC(5,2) |  |  | Score calculé par un outil validé (question Q-09) |
| `chifaa_satisfaction` | SMALLINT |  | de 1 à 5 | Satisfaction, de 1 à 5 |
| `open_comments` | TEXT |  |  | Commentaire libre |

### `survey_unmet_needs`

Besoins non couverts (association).

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `response_id` | UUID | PK (composée)<br>FK → `survey_responses.response_id` | NN<br>ON DELETE CASCADE | Réponse |
| `need` | VARCHAR(15) | PK (composée) | NN<br>valeurs : Information, Emotional, Financial, Legal, Fertility, Practical, Other | Un besoin par ligne |

### `survey_support_sources`

Sources de soutien (association).

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `response_id` | UUID | PK (composée)<br>FK → `survey_responses.response_id` | NN<br>ON DELETE CASCADE | Réponse |
| `source` | VARCHAR(15) | PK (composée) | NN<br>valeurs : Family, Peers, Association, Clinician, Online, CHIFAA | Une source par ligne |

## Équipe et traçabilité

### `staff`

Comptes de l'équipe. Jamais supprimés, seulement désactivés.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `staff_id` | VARCHAR(10) | PK | NN<br>format `^[A-Z]{2}-[0-9]{2,3}$` | Code du membre |
| `login` | VARCHAR(100) |  | NN<br>UQ | Identifiant de connexion |
| `password_hash` | VARCHAR(255) |  | NN | Mot de passe haché (bcrypt) |
| `role` | VARCHAR(20) |  | NN<br>valeurs : Data steward, Clinical reviewer, Safety reviewer, Content team, Admin | Rôle |
| `mfa_enabled` | BOOLEAN |  | NN<br>par défaut TRUE | Double authentification prévue. Pas encore programmée |
| `active` | BOOLEAN |  | NN<br>par défaut TRUE | Compte actif |
| `created_at` | TIMESTAMPTZ |  | NN<br>par défaut maintenant | Date de création |

### `data_requests`

Demandes des utilisatrices et incidents. Conservés comme preuve.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `request_id` | VARCHAR(7) | PK | NN<br>format `^REQ-[0-9]{3}$`<br>par défaut numéro automatique | Identifiant de la demande |
| `user_pid` | UUID | FK → `users.user_pid` | ON DELETE SET NULL | Demandeuse, vidé à la suppression du compte |
| `handled_by` | VARCHAR(10) | FK → `staff.staff_id` | ON DELETE RESTRICT | Membre qui traite |
| `record_type` | VARCHAR(25) |  | NN<br>valeurs : Access request, Rectification, Deletion request, Consent withdrawal, Incident / breach | Type |
| `received_at` | DATE |  | NN<br>par défaut date du jour | Date de réception |
| `closed_at` | DATE |  |  | Date de clôture |
| `outcome` | TEXT |  |  | Suite donnée |
| `inpdp_notified` | BOOLEAN |  | NN<br>par défaut FALSE | INPDP notifiée (incidents) |

Règles sur plusieurs champs :

- `closed_at` ≥ `received_at`

### `access_log`

Journal d'accès, en ajout seul : un déclencheur interdit UPDATE et DELETE.

| Champ | Type | Clé | Contraintes | Description |
|---|---|---|---|---|
| `log_id` | UUID | PK | NN<br>par défaut UUID aléatoire | Identifiant de l'entrée |
| `staff_id` | VARCHAR(10) | FK → `staff.staff_id` | NN<br>ON DELETE RESTRICT | Membre qui a accédé |
| `table_name` | VARCHAR(50) |  | NN | Table consultée |
| `record_ref` | VARCHAR(50) |  | NN | Référence pseudonyme de l'enregistrement |
| `action` | VARCHAR(10) |  | NN<br>valeurs : Read, Export, Edit, Delete | Action |
| `purpose` | VARCHAR(20) |  | NN<br>valeurs : Safety follow-up, Support, Analysis, Maintenance, Audit, Other | Motif |
| `accessed_at` | TIMESTAMPTZ |  | NN<br>par défaut maintenant | Date et heure |

## Suppression d'un compte

L'équipe efface le compte depuis une demande de suppression (B5). Une seule commande, `DELETE FROM users`, suffit : les clés étrangères appliquent la règle.

| À la suppression | Tables liées directement à `users` |
|---|---|
| Effacées (CASCADE) | `chat_sessions`, `game_attempts`, `health_checkins`, `health_profiles`, `identities`, `survey_responses` |
| Conservées comme preuve, `user_pid` vidé (SET NULL) | `consents`, `data_requests`, `safety_events` |

Les tables qui dépendent de celles-ci (traitements, effets, messages, réponses détaillées) sont effacées en cascade à leur tour.

## Fonction et vues

| Nom | Rôle |
|---|---|
| `has_active_consent(user_pid, finalité)` | Vrai si le dernier enregistrement pour cette finalité est `Given`. Appelée par l'API avant toute lecture de santé |
| `v_kb_public` | Fiches approuvées et non expirées (M4) |
| `v_orgs_to_reverify` | Services non vérifiés depuis plus de 12 mois (B4) |
| `v_safety_queue` | Événements triés par gravité, avec le délai de résolution calculé (B3) |
