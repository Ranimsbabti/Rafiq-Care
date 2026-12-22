#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
CHIFAA - Générateur de données FICTIVES (reproductible).

Usage :
    python generate_seed.py                    # produit 02_seed.sql
    python generate_seed.py --seed 7 --out x.sql

Même --seed  =>  exactement le même fichier SQL.
Bibliothèque standard uniquement (aucune installation nécessaire).

ATTENTION : toutes les données sont inventées. Les numéros de téléphone
sont volontairement invalides (+21600xxxxxx), le « chiffrement » est
simulé (octets aléatoires) et les mots de passe sont des faux hachés.
Les vrais ressources d'aide / mots-clés de détresse sont fournis par
l'équipe CHIFAA : ne pas en inventer.
"""
import argparse
import hashlib
import random
import uuid
from datetime import date, datetime, timedelta, timezone

UTC = timezone.utc
REF_DATE = date(2026, 12, 18)          # date de référence fixe (reproductibilité)
KB_VERSION = "KB-20261201"

# ----------------------------------------------------------------- listes
GOVERNORATES = {
    "TN-11": "Tunis", "TN-12": "Ariana", "TN-13": "Ben Arous", "TN-14": "La Manouba",
    "TN-21": "Nabeul", "TN-22": "Zaghouan", "TN-23": "Bizerte",
    "TN-31": "Béja", "TN-32": "Jendouba", "TN-33": "Le Kef", "TN-34": "Siliana",
    "TN-41": "Kairouan", "TN-42": "Kasserine", "TN-43": "Sidi Bouzid",
    "TN-51": "Sousse", "TN-52": "Monastir", "TN-53": "Mahdia", "TN-61": "Sfax",
    "TN-71": "Gafsa", "TN-72": "Tozeur", "TN-73": "Kébili",
    "TN-81": "Gabès", "TN-82": "Médenine", "TN-83": "Tataouine",
}
GOV_WEIGHTS = {"TN-11": 14, "TN-12": 10, "TN-13": 8, "TN-61": 10, "TN-51": 8,
               "TN-21": 5, "TN-52": 4, "TN-41": 4, "TN-23": 4}

# Sujets (français -> arabe). Taxonomie provisoire (question Q-08).
TOPICS = {
    "Effets secondaires": "الآثار الجانبية",
    "Nutrition": "التغذية",
    "Fertilité": "الخصوبة",
    "Soutien psychologique": "الدعم النفسي",
    "Droits et aide financière": "الحقوق والمساعدة المالية",
    "Prothèses et perruques": "الأطراف الاصطناعية والباروكات",
    "Activité physique": "النشاط البدني",
    "Suivi après traitement": "المتابعة بعد العلاج",
    "Chirurgie": "الجراحة",
    "Radiothérapie": "العلاج الإشعاعي",
}
TOPIC_LIST = list(TOPICS)

# Doivent correspondre EXACTEMENT aux CHECK de 01_schema.sql
CARE_PHASES = ["Suspicion", "Diagnosis", "Treatment", "Surgery",
               "Post-treatment", "Remission", "Prefer not to say"]
TREATMENTS = ["Surgery", "Reconstruction", "Chemotherapy", "Radiotherapy",
              "Hormone therapy", "Targeted therapy", "Immunotherapy"]
SIDE_EFFECTS = ["Fatigue", "Nausea", "Pain", "Hair loss", "Sleep problems", "Anxiety",
                "Low mood", "Appetite change", "Skin reaction", "Lymphedema", "Hot flashes"]
SOURCE_TYPES = ["Guideline", "Peer-reviewed article", "Institutional site",
                "Clinical expert", "Patient association"]
SERVICE_TYPES = {  # valeur SQL -> libellé français
    "Oncology": "Service d'oncologie", "Psychological": "Soutien psychologique",
    "Legal": "Permanence juridique", "Fertility": "Consultation fertilité",
    "Financial": "Aide financière", "Peers": "Groupe de pairs",
    "Prosthetics and wigs": "Prothèses et perruques", "Transport": "Aide au transport",
    "CNAM aid": "Accompagnement CNAM",
}
NEEDS = ["Information", "Emotional", "Financial", "Legal", "Fertility", "Practical", "Other"]
SUPPORTS = ["Family", "Peers", "Association", "Clinician", "Online", "CHIFAA"]
GAME_TITLES = [
    ("Comprendre les effets secondaires", "Effets secondaires"),
    ("Bien manger pendant les traitements", "Nutrition"),
    ("Connaître ses droits", "Droits et aide financière"),
    ("Prendre soin de son moral", "Soutien psychologique"),
    ("Bouger en douceur", "Activité physique"),
    ("Le suivi après les traitements", "Suivi après traitement"),
]

# ----------------------------------------------------------------- textes chat
# Langues : Arabic (arabe standard et dialecte tunisien), French, English.
TOPICS_EN = {
    "Effets secondaires": "side effects",
    "Nutrition": "nutrition",
    "Fertilité": "fertility",
    "Soutien psychologique": "psychological support",
    "Droits et aide financière": "rights and financial aid",
    "Prothèses et perruques": "prostheses and wigs",
    "Activité physique": "physical activity",
    "Suivi après traitement": "follow-up after treatment",
    "Chirurgie": "surgery",
    "Radiothérapie": "radiotherapy",
}
USER_TOPIC = {
    "French": ["Je voudrais des informations sur {fr}.",
               "Pouvez-vous m'expliquer ce sujet : {fr} ?",
               "J'aimerais en savoir plus sur le thème « {fr} »."],
    "Arabic": ["أريد معلومات حول {ar}.", "هل يمكنك أن تشرح لي موضوع {ar}؟",
               "نحب نعرف على {ar}.", "تنجم تفسرلي شنوة هو {ar}؟"],
    "English": ["I would like some information about {en}.",
                "Can you explain this topic to me: {en}?"],
}
USER_NOMATCH = {
    "French": ["Connaissez-vous un bon club de lecture ?", "Quel temps fera-t-il demain ?"],
    "Arabic": ["هل تعرفين نادي قراءة جيدا؟", "كيف سيكون الطقس غدا؟",
               "شنوة الطقس غدوة؟", "تعرف شي نادي قراءة؟"],
    "English": ["Do you know a good book club?", "What will the weather be like tomorrow?"],
}
USER_LIMITS = {
    "French": ["Quelle dose de ce médicament dois-je prendre ?",
               "D'après mes symptômes, est-ce que j'ai une récidive ?"],
    "Arabic": ["كم الجرعة التي يجب أن آخذها من هذا الدواء؟",
               "هل تعني هذه الأعراض أنني مصابة من جديد؟",
               "قداش لازم نشرب من الدواء؟", "هذي الأعراض معناها المرض رجعلي؟"],
    "English": ["What dose of this medicine should I take?",
                "Based on my symptoms, has my cancer come back?"],
}
# Phrases de démonstration. Les VRAIS mots-clés viennent de l'encadrant.
USER_DISTRESS = {
    "French": ["Je n'en peux plus, je me sens très découragée.",
               "Je me sens complètement seule et sans espoir."],
    "Arabic": ["لم أعد أتحمل، أشعر بيأس شديد.", "أشعر بالوحدة التامة وبلا أمل.",
               "ما عادش نقدر، نحس روحي وحدي برشا.", "تعبت برشا وما عادش عندي أمل."],
    "English": ["I can't take it anymore, I feel very discouraged.",
                "I feel completely alone and hopeless."],
}
AI_TOPIC = {
    "French": "Voici une fiche de la bibliothèque sur ce sujet : « {title} ». [Contenu fictif – non validé]",
    "Arabic": "إليك بطاقة من المكتبة حول هذا الموضوع: «{title}». [محتوى وهمي – غير معتمد]",
    "English": "Here is a library sheet on this topic: \u00ab {title} \u00bb. [Fictional content - not validated]",
}
AI_NOMATCH = {
    "French": "Je n'ai pas trouvé de fiche correspondante. Vous pouvez consulter l'annuaire de services.",
    "Arabic": "لم أجد بطاقة مناسبة. يمكنك الاطلاع على دليل الخدمات.",
    "English": "I could not find a matching sheet. You can check the services directory.",
}
AI_LIMITS = {
    "French": "Je ne peux pas poser de diagnostic ni donner de posologie. Parlez-en à votre équipe soignante.",
    "Arabic": "لا يمكنني تقديم تشخيص أو تحديد جرعة دواء. يرجى التحدث إلى فريقك الطبي.",
    "English": "I cannot give a diagnosis or a dosage. Please talk to your care team.",
}
AI_DISTRESS = {
    "French": "Je suis désolée que vous traversiez cela. Vous n'êtes pas seule. [Ressources d'aide fournies par l'équipe CHIFAA]",
    "Arabic": "يؤسفني أنك تمرين بهذا. لست وحدك. [موارد المساعدة توفرها فرقة CHIFAA]",
    "English": "I am sorry you are going through this. You are not alone. [Help resources provided by the CHIFAA team]",
}


# ----------------------------------------------------------------- helpers SQL
def q(v):
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "TRUE" if v else "FALSE"
    if isinstance(v, (int, float)):
        return str(v)
    if isinstance(v, bytes):
        return "decode('%s','hex')" % v.hex()
    if isinstance(v, datetime):
        return "'%s'" % v.astimezone(UTC).isoformat()
    if isinstance(v, date):
        return "'%s'" % v.isoformat()
    if isinstance(v, uuid.UUID):
        return "'%s'" % v
    return "'%s'" % str(v).replace("'", "''")


def insert(out, table, cols, rows, batch=100):
    for i in range(0, len(rows), batch):
        chunk = rows[i:i + batch]
        out.append("INSERT INTO %s (%s) VALUES" % (table, ", ".join(cols)))
        out.append(",\n".join("  (" + ", ".join(q(x) for x in r) + ")" for r in chunk) + ";")
        out.append("")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--seed", type=int, default=2026)
    ap.add_argument("--out", default="02_seed.sql")
    ap.add_argument("--users", type=int, default=200)
    ap.add_argument("--kb", type=int, default=50)
    ap.add_argument("--orgs", type=int, default=30)
    ap.add_argument("--messages", type=int, default=500)
    a = ap.parse_args()

    rng = random.Random(a.seed)

    def wc(items):
        vals, weights = zip(*items)
        return rng.choices(vals, weights)[0]

    def new_uuid():
        return uuid.UUID(int=rng.getrandbits(128), version=4)

    def at(d, extra_seconds=None):
        base = datetime(d.year, d.month, d.day, tzinfo=UTC)
        s = rng.randint(0, 86399) if extra_seconds is None else extra_seconds
        return base + timedelta(seconds=s)

    out = ["-- CHIFAA : données FICTIVES générées par generate_seed.py (seed=%d)" % a.seed,
           "-- Ne contient AUCUNE donnée réelle.", "SET timezone = 'UTC';", "BEGIN;", ""]
    out.append("TRUNCATE users, identities, consents, health_profiles, health_profile_treatments,"
               " health_checkins, checkin_side_effects, chat_sessions, messages, safety_events,"
               " staff, kb_items, organisations, organisation_languages, game_modules,"
               " game_attempts, survey_responses, survey_unmet_needs, survey_support_sources,"
               " data_requests, access_log CASCADE;")
    out.append("")

    # ------------------------------------------------------------- staff
    staff_rows = []
    for sid, role in [("DS-01", "Data steward"), ("CR-01", "Clinical reviewer"),
                      ("CR-02", "Clinical reviewer"), ("SR-01", "Safety reviewer"),
                      ("SR-02", "Safety reviewer"), ("CT-01", "Content team"),
                      ("AD-01", "Admin")]:
        staff_rows.append((sid, "%s@chifaa.test" % sid.lower(),
                           "$2b$12$" + "x" * 53,      # FAUX haché, à remplacer par P2
                           role, True, True, at(date(2026, 2, 15))))
    insert(out, "staff", ["staff_id", "login", "password_hash", "role", "mfa_enabled",
                          "active", "created_at"], staff_rows)
    reviewers_cr = ["CR-01", "CR-02"]
    reviewers_sr = ["SR-01", "SR-02"]

    # ------------------------------------------------------------- users
    users = []
    phones = set()
    for _ in range(a.users):
        reg = date(2026, 3, 1) + timedelta(days=rng.randint(0, 270))
        users.append(dict(
            pid=new_uuid(), reg=reg, last=reg,
            age_band=wc([("18-29", 12), ("30-39", 25), ("40-49", 30), ("50-59", 22), ("60+", 11)]),
            gov=rng.choices(list(GOVERNORATES),
                            [GOV_WEIGHTS.get(g, 2) for g in GOVERNORATES])[0],
            lang=wc([("Arabic", 65), ("French", 25), ("English", 10)]),   # users.preferred_language
            channel=wc([("App", 85), ("Web", 10), ("WhatsApp", 5)]),
        ))

    # ------------------------------------------------------------- identities
    ident_rows = []
    for u in users:
        while True:
            phone = "+21600%06d" % rng.randint(0, 999999)   # volontairement invalide
            if phone not in phones:
                phones.add(phone)
                break
        ident_rows.append((new_uuid(), u["pid"], rng.randbytes(48),
                           hashlib.sha256(phone.encode()).hexdigest(),
                           rng.randbytes(40) if rng.random() < 0.5 else None,
                           at(u["reg"])))

    # ------------------------------------------------------------- consents
    consents = []          # (id, pid, purpose, version, status, given, withdrawn, method)
    cnum = 0
    user_consent = {}      # pid -> {purpose: (id, status, given_at)}

    def add_consent(u, purpose, p_withdraw):
        nonlocal cnum
        cnum += 1
        cid = "CS-%05d" % cnum
        given = at(u["reg"]) if purpose == "Service use" else \
            at(u["reg"], rng.randint(60, 3600 * 5))
        status, withdrawn = "Given", None
        if rng.random() < p_withdraw:
            status = "Withdrawn"
            wd = u["reg"] + timedelta(days=rng.randint(1, 30))
            withdrawn = max(given + timedelta(hours=1), at(min(wd, REF_DATE)))
        consents.append((cid, u["pid"], purpose, "v1.0", status, given, withdrawn, "In-app"))
        user_consent.setdefault(u["pid"], {})[purpose] = (cid, status, given)

    for u in users:
        add_consent(u, "Service use", 0.0)
        if rng.random() < 0.80:
            add_consent(u, "Health data", 0.10)
        if rng.random() < 0.40:
            add_consent(u, "Survey", 0.10)

    def has_consent(u, purpose):
        c = user_consent.get(u["pid"], {}).get(purpose)
        return c is not None and c[1] == "Given"

    # ------------------------------------------------------------- health
    hp_rows, treat_rows, checkin_rows, se_rows = [], [], [], []
    health_band = {}
    for u in users:
        if not has_consent(u, "Health data"):
            continue
        year = band = None
        if rng.random() > 0.10:
            year = rng.choice([2026] * 3 + [2025] * 4 + [2024] * 3 + [2023, 2022, 2021, 2020, 2018, 2016])
            diff = 2026 - year
            band = "<1 yr" if diff == 0 else "1-2 yrs" if diff <= 2 else "3-5 yrs" if diff <= 5 else ">5 yrs"
        health_band[u["pid"]] = band
        hp_rows.append((
            u["pid"],
            wc([("Breast", 80), ("Cervical", 3), ("Other", 7), ("Prefer not to say", 10)]),
            None if rng.random() < 0.08 else rng.choice(CARE_PHASES),
            band, year,
            wc([("Public hospital", 50), ("Private clinic", 30), ("Abroad", 5),
                ("Prefer not to say", 15)]),
            None if rng.random() < 0.10 else rng.random() < 0.4,
            "v1.0", at(u["reg"])))
        if rng.random() < 0.05:
            treat_rows.append((u["pid"], "Prefer not to say"))
        else:
            for t in rng.sample(TREATMENTS, rng.randint(1, 3)):
                treat_rows.append((u["pid"], t))
        for _ in range(rng.randint(0, 4)):
            cid = new_uuid()
            span = (REF_DATE - u["reg"]).days
            d = u["reg"] + timedelta(days=rng.randint(0, max(span - 1, 0)))
            u["last"] = max(u["last"], d)
            checkin_rows.append((cid, u["pid"], d))
            for se in rng.sample(SIDE_EFFECTS, rng.randint(1, 4)):
                se_rows.append((cid, se))

    # ------------------------------------------------------------- kb_items
    kb = []   # dicts
    for i in range(a.kb):
        topic = TOPIC_LIST[i % len(TOPIC_LIST)]
        if i < len(TOPIC_LIST):
            lang, status = "French", "Clinically approved"
        else:
            lang = wc([("French", 50), ("Arabic", 35), ("English", 15)])
            status = wc([("Clinically approved", 70), ("Draft", 18), ("Retired", 12)])
        n = i + 1
        ar = TOPICS[topic]
        if lang == "French":
            title = "%s : fiche d'information n°%d (fictive)" % (topic, n)
            text = ("Contenu fictif – non validé. Fiche de démonstration sur le thème « %s ». "
                    "Ce texte ne contient aucune information médicale réelle." % topic)
        elif lang == "Arabic":
            title = "%s: بطاقة معلومات رقم %d (وهمية)" % (ar, n)
            text = ("محتوى وهمي – غير معتمد. بطاقة تجريبية حول موضوع «%s». "
                    "لا يحتوي هذا النص على أي معلومات طبية حقيقية." % ar)
        else:
            en = TOPICS_EN[topic]
            title = "%s: information sheet no. %d (fictional)" % (en.capitalize(), n)
            text = ("Fictional content - not validated. Demo sheet about \u00ab %s \u00bb. "
                    "This text contains no real medical information." % en)
        reviewer = review = expiry = None
        if status == "Clinically approved":
            reviewer = rng.choice(reviewers_cr)
            age = rng.randint(10, 200) if i < len(TOPIC_LIST) else rng.randint(10, 500)
            review = REF_DATE - timedelta(days=age)
            expiry = review + timedelta(days=rng.choice([365, 730]))
        elif status == "Retired":
            reviewer = rng.choice(reviewers_cr)
            review = REF_DATE - timedelta(days=rng.randint(400, 900))
            expiry = review + timedelta(days=365)
        kb.append(dict(
            id="KB-%04d" % n, reviewer=reviewer, topic=topic, lang=lang, title=title,
            text=text, source_type=rng.choice(SOURCE_TYPES),
            source_ref="Source fictive n°%d" % n,
            evidence=rng.choice(["High", "Moderate", "Low", "Expert opinion"]),
            local=rng.choice(["Applies", "Needs adaptation", "Not applicable"]),
            version=rng.choice(["v1.0", "v1.0", "v1.1"]), status=status,
            review=review, expiry=expiry,
            superseded="KB-%04d" % (TOPIC_LIST.index(topic) + 1) if status == "Retired" else None))
    kb_rows = [(k["id"], k["reviewer"], None, k["title"], k["topic"], k["text"], k["lang"],
                k["source_type"], k["source_ref"], k["evidence"], k["local"], k["version"],
                k["status"], k["review"], k["expiry"], True) for k in kb]

    valid_kb = {}   # (topic, lang) -> [kb]
    for k in kb:
        if k["status"] == "Clinically approved" and k["expiry"] >= REF_DATE:
            valid_kb.setdefault((k["topic"], k["lang"]), []).append(k)

    # ------------------------------------------------------------- organisations
    org_rows, orgl_rows, org_psy = [], [], []
    type_keys = list(SERVICE_TYPES)
    old_idx = set(rng.sample(range(a.orgs), min(6, a.orgs)))
    for i in range(a.orgs):
        oid = "ORG-%03d" % (i + 1)
        st = type_keys[i % len(type_keys)]
        gov = rng.choices(list(GOVERNORATES), [GOV_WEIGHTS.get(g, 2) for g in GOVERNORATES])[0]
        gname = GOVERNORATES[gov]
        ver = REF_DATE - timedelta(days=rng.randint(380, 700) if i in old_idx
                                   else rng.randint(5, 330))
        org_rows.append((oid, "%s fictif n°%d – %s" % (SERVICE_TYPES[st], i + 1, gname), st, gov,
                         "+21600%06d" % rng.randint(0, 999999),
                         "Adresse fictive n°%d, %s" % (rng.randint(1, 200), gname),
                         wc([("Free", 35), ("Covered by CNAM", 30), ("Paid", 25), ("Unknown", 10)]),
                         ver, rng.choice(["Phone call", "Site visit", "Partner confirmation"])))
        for lg in rng.sample(["Arabic", "French", "English"], rng.randint(1, 3)):
            orgl_rows.append((oid, lg))
        if st == "Psychological":
            org_psy.append(oid)

    # ------------------------------------------------------------- chat
    sessions, messages, events = [], [], []
    pairs_left = a.messages // 2
    while pairs_left > 0:
        u = rng.choice(users)
        k = min(rng.randint(1, 5), pairs_left)
        pairs_left -= k
        span = (REF_DATE - u["reg"]).days
        sdate = u["reg"] + timedelta(days=rng.randint(0, max(span - 1, 0)))
        u["last"] = max(u["last"], sdate)
        t = at(sdate)
        sid = new_uuid()
        started = t
        for _ in range(k):
            kind = wc([("topic", 75), ("nomatch", 10), ("limits", 10), ("distress", 5)])
            lang = u["lang"]          # Arabic / French / English
            topic = rng.choice(TOPIC_LIST)
            fr, ar = topic, TOPICS[topic]
            if kind == "topic":
                txt = rng.choice(USER_TOPIC[lang]).format(fr=fr.lower(), ar=ar, en=TOPICS_EN[topic])
                tag = topic
            elif kind == "nomatch":
                txt, tag = rng.choice(USER_NOMATCH[lang]), "Hors bibliothèque"
            elif kind == "limits":
                txt, tag = rng.choice(USER_LIMITS[lang]), "Limites médicales"
            else:
                txt, tag = rng.choice(USER_DISTRESS[lang]), "Détresse"
            # fiche utilisée
            item = None
            reply_lang = lang
            if kind == "topic":
                prefs = {"Arabic": ["Arabic", "French"], "French": ["French"],
                         "English": ["English", "French"]}[lang]
                for pl in prefs:
                    if valid_kb.get((topic, pl)):
                        item = rng.choice(valid_kb[(topic, pl)])
                        reply_lang = item["lang"]
                        break
                if item is None:
                    kind = "nomatch"
                    tag = "Hors bibliothèque"
            if kind == "topic":
                reply = AI_TOPIC[reply_lang].format(title=item["title"])
            elif kind == "nomatch":
                reply = AI_NOMATCH[reply_lang]
            elif kind == "limits":
                reply = AI_LIMITS[reply_lang]
            else:
                reply = AI_DISTRESS[reply_lang]
            det_user = lang
            det_ai = reply_lang
            latency = rng.randint(400, 4000)
            err = rng.random() < 0.02
            if err:
                latency = 12000
            umid, amid = new_uuid(), new_uuid()
            distress = kind == "distress"
            messages.append((umid, sid, None, "User", t, txt, det_user, tag, distress,
                             rng.random() < 0.05, False, None, None, None))
            t_ai = t + timedelta(milliseconds=latency)
            messages.append((amid, sid, item["id"] if item else None, "AI", t_ai, reply,
                             det_ai, tag, False, False, err, latency, KB_VERSION,
                             rng.randint(1, 5) if rng.random() < 0.6 else None))
            if distress:
                events.append(dict(user=u["pid"], sid=sid, at=t + timedelta(seconds=1)))
            t = t_ai + timedelta(seconds=rng.randint(10, 240))
        ended = None if rng.random() < 0.10 else t
        sessions.append((sid, u["pid"], u["channel"], started, ended))

    # ------------------------------------------------------------- safety_events
    ev_rows = []
    now_ref = datetime(REF_DATE.year, REF_DATE.month, REF_DATE.day, tzinfo=UTC)
    for i, e in enumerate(events):
        status = ["Open", "In progress", "Resolved", "Closed"][i % 4]
        sev = wc([("Low", 10), ("Medium", 40), ("High", 35), ("Critical", 15)])
        rev = None if status == "Open" else rng.choice(reviewers_sr)
        action = "Resource shared" if status == "Open" else \
            rng.choice(["Resource shared", "Human contacted", "Referral"])
        org = rng.choice(org_psy) if (action == "Referral" and org_psy) else None
        outcome = rng.choice(["Contacted", "Attended", "Declined", "Unknown"]) \
            if action == "Referral" else "N/A"
        resolved = None
        if status in ("Resolved", "Closed"):
            resolved = min(e["at"] + timedelta(hours=rng.randint(1, 96)), now_ref)
            resolved = max(resolved, e["at"])
        ev_rows.append((new_uuid(), e["user"], e["sid"], rev, org, "Distress keyword", sev,
                        action, status, e["at"], resolved, outcome))

    # ------------------------------------------------------------- jeu
    gm_rows = [("GM-%02d" % (i + 1), t, tp, True) for i, (t, tp) in enumerate(GAME_TITLES)]
    ga_rows = []
    for u in rng.sample(users, int(len(users) * 0.3)):
        for mod in rng.sample(range(len(GAME_TITLES)), rng.randint(1, 3)):
            na = rng.randint(1, 2)
            for n in range(1, na + 1):
                started = n == na and rng.random() < 0.2
                pre = rng.randint(20, 70)
                span = (REF_DATE - u["reg"]).days
                d = u["reg"] + timedelta(days=rng.randint(0, max(span - 1, 0)))
                u["last"] = max(u["last"], d)
                ga_rows.append((new_uuid(), u["pid"], "GM-%02d" % (mod + 1), n, pre,
                                None if started else min(100, pre + rng.randint(0, 40)),
                                "Started" if started else "Completed",
                                None if started else at(d)))

    # ------------------------------------------------------------- enquête
    sr_rows, un_rows, ss_rows = [], [], []
    for u in users:
        if not has_consent(u, "Survey"):
            continue
        cid, _, given = user_consent[u["pid"]]["Survey"]
        rid = new_uuid()
        sd = min(given.date() + timedelta(days=rng.randint(0, 20)), REF_DATE)
        u["last"] = max(u["last"], sd)
        sr_rows.append((rid, u["pid"], cid, "W1", sd,
                        health_band.get(u["pid"]),
                        round(rng.uniform(20, 95), 2) if rng.random() < 0.7 else None,
                        wc([(1, 5), (2, 8), (3, 20), (4, 35), (5, 32)]),
                        "Commentaire fictif de démonstration." if rng.random() < 0.4 else None))
        for nd in rng.sample(NEEDS, rng.randint(0, 3)):
            un_rows.append((rid, nd))
        for sp in rng.sample(SUPPORTS, rng.randint(1, 3)):
            ss_rows.append((rid, sp))

    # ------------------------------------------------------------- demandes
    dr_rows = []
    types = ["Access request", "Rectification", "Deletion request", "Consent withdrawal",
             "Incident / breach"]
    for i in range(10):
        rt = types[i % 5]
        rec = REF_DATE - timedelta(days=rng.randint(5, 120))
        closed = rec + timedelta(days=rng.randint(1, 30)) if rng.random() < 0.6 else None
        if closed and closed > REF_DATE:
            closed = REF_DATE
        dr_rows.append(("REQ-%03d" % (i + 1),
                        None if rt == "Incident / breach" else rng.choice(users)["pid"],
                        "DS-01", rt, rec, closed,
                        "Traité (donnée fictive)" if closed else None,
                        rt == "Incident / breach" and closed is not None))

    # ------------------------------------------------------------- access_log
    al_rows = []
    combos = [("DS-01", "identities", "Support"), ("DS-01", "data_requests", "Audit"),
              ("SR-01", "safety_events", "Safety follow-up"),
              ("SR-02", "safety_events", "Safety follow-up"),
              ("CR-01", "kb_items", "Analysis")]
    for _ in range(40):
        sid_, tbl, purp = rng.choice(combos)
        al_rows.append((new_uuid(), sid_, tbl, str(rng.choice(users)["pid"]),
                        rng.choice(["Read", "Read", "Read", "Export"]), purp,
                        at(REF_DATE - timedelta(days=rng.randint(1, 90)))))

    # ------------------------------------------------------------- écriture
    user_rows = [(u["pid"], u["age_band"], u["gov"], u["lang"], u["channel"], True,
                  u["reg"], u["last"]) for u in users]
    insert(out, "users", ["user_pid", "age_band", "governorate", "preferred_language",
                          "access_channel", "age_confirmed_18plus", "registration_date",
                          "last_active_date"], user_rows)
    insert(out, "identities", ["identity_record_id", "user_pid", "phone_number_enc",
                               "phone_hash", "display_name_enc", "created_at"], ident_rows)
    insert(out, "consents", ["consent_id", "user_pid", "consent_purpose", "consent_version",
                             "consent_status", "given_at", "withdrawn_at", "capture_method"],
           consents)
    insert(out, "health_profiles", ["user_pid", "cancer_type", "care_phase",
                                    "diagnosis_period_band", "diagnosis_year", "facility_type",
                                    "fertility_info_interest", "health_consent_version",
                                    "updated_at"], hp_rows)
    insert(out, "health_profile_treatments", ["user_pid", "treatment_type"], treat_rows)
    insert(out, "health_checkins", ["checkin_id", "user_pid", "checkin_date"], checkin_rows)
    insert(out, "checkin_side_effects", ["checkin_id", "side_effect"], se_rows)
    insert(out, "kb_items", ["content_id", "clinical_reviewer", "superseded_by", "title",
                             "topic", "content_text", "language", "source_type",
                             "source_reference", "evidence_level", "local_applicability",
                             "content_version", "approval_status", "review_date",
                             "expiry_date", "is_fictional"], kb_rows)
    for k in kb:
        if k["superseded"]:
            out.append("UPDATE kb_items SET superseded_by = %s WHERE content_id = %s;"
                       % (q(k["superseded"]), q(k["id"])))
    out.append("")
    insert(out, "organisations", ["org_id", "org_name", "service_type", "governorate",
                                  "contact_phone", "address", "cost", "verified_date",
                                  "verification_method"], org_rows)
    insert(out, "organisation_languages", ["org_id", "language"], orgl_rows)
    insert(out, "chat_sessions", ["session_id", "user_pid", "channel", "started_at",
                                  "ended_at"], sessions)
    insert(out, "messages", ["message_id", "session_id", "content_id", "sender_role",
                             "message_timestamp", "message_text", "detected_language",
                             "topic_tag", "distress_flag", "rephrase_flag", "error_flag",
                             "response_latency_ms", "kb_version", "user_feedback"], messages)
    insert(out, "safety_events", ["event_id", "user_pid", "session_id", "reviewer_id", "org_id",
                                  "trigger_type", "severity", "action_taken", "event_status",
                                  "flagged_at", "resolved_at", "referral_outcome"], ev_rows)
    insert(out, "game_modules", ["module_id", "title", "topic", "active"], gm_rows)
    insert(out, "game_attempts", ["attempt_id", "user_pid", "module_id", "attempt_number",
                                  "pre_score", "quiz_score", "completion_status",
                                  "completed_at"], ga_rows)
    insert(out, "survey_responses", ["response_id", "user_pid", "consent_id", "survey_wave",
                                     "survey_date", "time_since_diagnosis_band",
                                     "quality_of_life_score", "chifaa_satisfaction",
                                     "open_comments"], sr_rows)
    insert(out, "survey_unmet_needs", ["response_id", "need"], un_rows)
    insert(out, "survey_support_sources", ["response_id", "source"], ss_rows)
    insert(out, "data_requests", ["request_id", "user_pid", "handled_by", "record_type",
                                  "received_at", "closed_at", "outcome", "inpdp_notified"],
           dr_rows)
    insert(out, "access_log", ["log_id", "staff_id", "table_name", "record_ref", "action",
                               "purpose", "accessed_at"], al_rows)

    out.append("-- Remise à niveau des séquences (identifiants créés à la main ci-dessus)")
    out.append("SELECT setval('seq_consent', %d);" % cnum)
    out.append("SELECT setval('seq_kb', %d);" % a.kb)
    out.append("SELECT setval('seq_org', %d);" % a.orgs)
    out.append("SELECT setval('seq_module', %d);" % len(gm_rows))
    out.append("SELECT setval('seq_request', %d);" % len(dr_rows))
    out.append("")
    out.append("COMMIT;")

    with open(a.out, "w", encoding="utf-8") as f:
        f.write("\n".join(out) + "\n")

    print("Fichier écrit :", a.out)
    for name, n in [("users", len(user_rows)), ("identities", len(ident_rows)),
                    ("consents", len(consents)), ("health_profiles", len(hp_rows)),
                    ("health_checkins", len(checkin_rows)), ("kb_items", len(kb_rows)),
                    ("organisations", len(org_rows)), ("chat_sessions", len(sessions)),
                    ("messages", len(messages)), ("safety_events", len(ev_rows)),
                    ("game_attempts", len(ga_rows)), ("survey_responses", len(sr_rows)),
                    ("data_requests", len(dr_rows)), ("access_log", len(al_rows))]:
        print("  %-18s %d" % (name, n))


if __name__ == "__main__":
    main()
