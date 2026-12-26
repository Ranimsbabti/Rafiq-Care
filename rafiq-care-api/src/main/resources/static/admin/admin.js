"use strict";
/*
 * Back-office de Rafiq Care (B1 à B7), sans bibliothèque externe.
 * - Les droits sont vérifiés par l'API ; ici on masque seulement ce que le rôle ne peut pas utiliser.
 * - Tout texte venu de la base est écrit avec textContent, jamais innerHTML : pas d'injection possible.
 * - Le jeton est gardé dans sessionStorage : il disparaît à la fermeture de l'onglet.
 */

// ------------------------------------------------------------------ Libellés (valeur de l'API -> français)

const L = {
  role: { "Data steward": "Responsable des données", "Clinical reviewer": "Relecteur clinique",
    "Safety reviewer": "Référent sécurité", "Content team": "Équipe contenu", "Admin": "Administrateur" },
  kbStatus: { "Draft": "Brouillon", "Clinically approved": "Approuvé cliniquement", "Retired": "Retiré" },
  language: { "Arabic": "Arabe", "French": "Français", "English": "Anglais" },
  source: { "Guideline": "Recommandation officielle", "Peer-reviewed article": "Article scientifique",
    "Institutional site": "Site institutionnel", "Clinical expert": "Expert clinique",
    "Patient association": "Association de patientes" },
  evidence: { "High": "Élevé", "Moderate": "Modéré", "Low": "Faible", "Expert opinion": "Avis d'expert" },
  local: { "Applies": "Applicable", "Needs adaptation": "À adapter", "Not applicable": "Non applicable" },
  severity: { "Critical": "Critique", "High": "Élevée", "Medium": "Moyenne", "Low": "Faible" },
  trigger: { "Distress keyword": "Mot de détresse", "Self-harm mention": "Auto-agression",
    "Medical emergency": "Urgence médicale", "Diagnosis request": "Demande de diagnostic",
    "Dosage request": "Demande de dosage", "User request": "Demande de l'utilisatrice", "Other": "Autre" },
  eventStatus: { "Open": "Ouvert", "In progress": "En cours", "Resolved": "Résolu", "Closed": "Clos" },
  action: { "Resource shared": "Ressource partagée", "Human contacted": "Personne contactée",
    "Referral": "Orientation vers un service", "None needed": "Aucune action nécessaire" },
  referral: { "Contacted": "Service contacté", "Attended": "Rendez-vous honoré", "Declined": "Refusé",
    "Unknown": "Inconnu", "N/A": "Sans objet" },
  service: { "Oncology": "Oncologie", "Psychological": "Soutien psychologique", "Legal": "Aide juridique",
    "Fertility": "Fertilité", "Financial": "Aide financière", "Peers": "Groupes de pairs",
    "Prosthetics and wigs": "Prothèses et perruques", "Transport": "Transport", "CNAM aid": "Aide CNAM" },
  cost: { "Free": "Gratuit", "Covered by CNAM": "Pris en charge par la CNAM", "Paid": "Payant",
    "Unknown": "Non précisé" },
  verification: { "Phone call": "Appel téléphonique", "Site visit": "Visite sur place",
    "Partner confirmation": "Confirmation d'un partenaire" },
  request: { "Access request": "Accès aux données", "Rectification": "Correction",
    "Deletion request": "Suppression du compte", "Consent withdrawal": "Retrait de consentement",
    "Incident / breach": "Incident" },
  requestStatus: { "Open": "Ouverte", "Closed": "Clôturée" },
  logAction: { "Read": "Lecture", "Export": "Export", "Edit": "Modification", "Delete": "Suppression" },
  purpose: { "Safety follow-up": "Suivi de sécurité", "Support": "Support", "Analysis": "Analyse",
    "Maintenance": "Maintenance", "Audit": "Audit", "Other": "Autre" },
  table: { "safety_events": "Événements de sécurité", "data_requests": "Demandes", "access_log": "Journal d'accès",
    "health_profiles": "Parcours de santé", "health_checkins": "Bilans", "messages": "Messages",
    "identities": "Identités", "consents": "Consentements", "users": "Profils" },
  governorate: { "TN-11": "Tunis", "TN-12": "Ariana", "TN-13": "Ben Arous", "TN-14": "La Manouba",
    "TN-21": "Nabeul", "TN-22": "Zaghouan", "TN-23": "Bizerte", "TN-31": "Béja", "TN-32": "Jendouba",
    "TN-33": "Le Kef", "TN-34": "Siliana", "TN-41": "Kairouan", "TN-42": "Kasserine", "TN-43": "Sidi Bouzid",
    "TN-51": "Sousse", "TN-52": "Monastir", "TN-53": "Mahdia", "TN-61": "Sfax", "TN-71": "Gafsa",
    "TN-72": "Tozeur", "TN-73": "Kébili", "TN-81": "Gabès", "TN-82": "Médenine", "TN-83": "Tataouine" }
};
const TOPICS = ["Activité physique", "Chirurgie", "Droits et aide financière", "Effets secondaires", "Fertilité",
  "Nutrition", "Prothèses et perruques", "Radiothérapie", "Soutien psychologique", "Suivi après traitement"];

const tr = (group, value) => value == null || value === "" ? "–" : (L[group][value] || value);
const date = v => v ? new Date(v + "T12:00:00").toLocaleDateString("fr-FR") : "–";
const dateTime = v => v ? new Date(v).toLocaleString("fr-FR", { dateStyle: "short", timeStyle: "short" }) : "–";

// ------------------------------------------------------------------ Construction de la page

const $ = id => document.getElementById(id);

/** el("p", {class: "x", onclick: f}, "texte", autreElement) */
function el(tag, attrs, ...children) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v == null || v === false) continue;
    if (k.startsWith("on")) node.addEventListener(k.slice(2), v);
    else if (k === "value") node.value = v;
    else node.setAttribute(k, v === true ? "" : v);
  }
  node.append(...children.flat(Infinity).filter(c => c != null && c !== false).map(c => c instanceof Node ? c : String(c)));
  return node;
}

let fieldNumber = 0;
/** Champ avec son étiquette. options : objet {valeur: libellé} pour une liste. */
function field(label, name, { options, empty, value, textarea, ...attrs } = {}) {
  const id = "f" + (++fieldNumber);
  let input;
  if (options) {
    input = el("select", { id, name, ...attrs },
      empty != null ? el("option", { value: "" }, empty) : null,
      Object.entries(options).map(([v, text]) => el("option", { value: v }, text)));
    input.value = value ?? "";
    if (input.selectedIndex < 0) input.selectedIndex = 0;
  } else {
    input = el(textarea ? "textarea" : "input", { id, name, ...attrs });
    input.value = value ?? "";
  }
  return el("div", null, el("label", { for: id }, label), input);
}

function table(headers, rows, emptyText) {
  if (!rows.length) return el("p", { class: "notice" }, emptyText);
  return el("div", { class: "table" }, el("table", null,
    el("thead", null, el("tr", null, headers.map(h => el("th", { scope: "col" }, h)))),
    el("tbody", null, rows.map(cells => el("tr", null, cells.map(c => el("td", null, c)))))));
}

const facts = pairs => el("dl", { class: "facts" }, pairs.map(([k, v]) => [el("dt", null, k), el("dd", null, v ?? "–")]));
const severity = v => el("span", { class: "sev " + v }, tr("severity", v));

let toastTimer;
function toast(text) {
  $("toast").textContent = text;
  $("toast").hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { $("toast").hidden = true; }, 5000);
}

/** Ouvre la fenêtre. content peut contenir des formulaires. */
function openDialog(title, ...content) {
  const d = $("dialog");
  d.replaceChildren(el("h1", { id: "dialog-title" }, title), ...content.flat(Infinity).filter(Boolean),
    el("div", { class: "actions" }, el("button", { type: "button", onclick: () => d.close() }, "Fermer")));
  if (!d.open) d.showModal();
  d.scrollTop = 0;
}

/** Formulaire : envoie les champs à send(valeurs), affiche l'erreur de l'API sous les champs. */
function form(button, fields, send, buttonClass = "primary") {
  const error = el("p", { class: "error", role: "alert" });
  const submit = el("button", { class: buttonClass }, button);
  return el("form", {
    onsubmit: async e => {
      e.preventDefault();
      const values = {};
      for (const [k, v] of new FormData(e.target)) values[k] = v.trim() === "" ? null : v.trim();
      error.textContent = "";
      submit.disabled = true;
      try { await send(values, e.target); } catch (x) { error.textContent = x.message; }
      submit.disabled = false;
    }
  }, fields, error, el("div", { class: "actions" }, submit));
}

// ------------------------------------------------------------------ API

let session = null;

async function api(method, path, body) {
  let response;
  try {
    response = await fetch("/api/staff" + path, {
      method,
      headers: { ...(session && { Authorization: "Bearer " + session.token }),
        ...(body !== undefined && { "Content-Type": "application/json" }) },
      body: body === undefined ? undefined : JSON.stringify(body)
    });
  } catch {
    throw new Error("Impossible de joindre le serveur. Vérifiez que l'API est lancée.");
  }
  const data = await response.json().catch(() => null);
  if (response.ok) return data;
  if (response.status === 401 && session) {
    logout("Votre session a expiré. Reconnectez-vous.");
  }
  const details = data?.fields ? Object.values(data.fields).join(" ") : null;
  throw new Error(details || data?.message || "Une erreur est survenue (" + response.status + ").");
}

/** Ajoute ?a=b en ignorant les filtres vides. */
function query(path, params) {
  const q = new URLSearchParams(Object.entries(params).filter(([, v]) => v)).toString();
  return q ? path + "?" + q : path;
}

// ------------------------------------------------------------------ B1 : connexion

const is = (...roles) => session.role === "Admin" || roles.includes(session.role);

const SECTIONS = [
  { id: "dashboard", title: "Tableau de bord", show: () => true, open: dashboard },
  { id: "safety", title: "File de sécurité", show: () => is("Safety reviewer"), open: safety },
  { id: "requests", title: "Demandes", show: () => is("Data steward"), open: requests },
  { id: "kb", title: "Contenus", show: () => is("Content team", "Clinical reviewer"), open: contents },
  { id: "orgs", title: "Annuaire", show: () => is("Content team", "Data steward"), open: directory },
  { id: "log", title: "Journal d'accès", show: () => is("Data steward"), open: accessLog }
];

function logout(message) {
  session = null;
  sessionStorage.removeItem("staff");
  if ($("dialog").open) $("dialog").close();
  $("view").replaceChildren();
  $("app").hidden = true;
  $("login").hidden = false;
  $("login-error").textContent = typeof message === "string" ? message : "";
  $("login-password").value = "";
  $("login-name").focus();
}

function enter() {
  $("login").hidden = true;
  $("app").hidden = false;
  $("who").textContent = session.staffId + ", " + tr("role", session.role);
  $("nav").replaceChildren(...SECTIONS.filter(s => s.show()).map(s =>
    el("button", { type: "button", id: "nav-" + s.id, onclick: () => go(s) }, s.title)));
  // Chacun arrive sur son travail : la première rubrique propre à son rôle.
  go(SECTIONS.find(s => s.id !== "dashboard" && s.show()) || SECTIONS[0]);
}

function go(section) {
  for (const b of $("nav").children) {
    if (b.id === "nav-" + section.id) b.setAttribute("aria-current", "page");
    else b.removeAttribute("aria-current");
  }
  const body = el("div");
  $("view").replaceChildren(el("h1", null, section.title), body);
  $("view").focus();
  section.open(body);
}

/** Remplit zone avec le résultat de load(). Une réponse en retard d'un ancien filtre est ignorée. */
async function fill(zone, load) {
  const ticket = zone.ticket = {};
  zone.replaceChildren(el("p", { class: "muted" }, "Chargement…"));
  let content;
  try {
    content = await load();
  } catch (e) {
    content = el("p", { class: "error", role: "alert" }, e.message);
  }
  if (zone.ticket === ticket) zone.replaceChildren(...[content].flat().filter(Boolean));
}

/** Ligne de filtres ; onChange reçoit les valeurs à chaque modification. */
function filters(fields, onChange) {
  const f = el("form", { class: "filters", onsubmit: e => e.preventDefault() }, fields);
  f.addEventListener("change", () => onChange(Object.fromEntries(new FormData(f))));
  return f;
}

// ------------------------------------------------------------------ B7 : tableau de bord

function dashboard(body) {
  fill(body, async () => {
    const d = await api("GET", "/dashboard");
    const small = "Moins de " + d.minGroupSize;
    const stat = (label, hidden, text) => el("div", null, el("dt", null, label),
      el("dd", { class: hidden && "small" }, hidden ? small + " personnes ou réponses" : text));
    const note = a => a.value?.toLocaleString("fr-FR") + " / 5";
    return [
      el("p", { class: "muted" }, "Chiffres regroupés, sans donnée individuelle. Un groupe de moins de "
        + d.minGroupSize + " n'est jamais chiffré."),
      el("dl", { class: "stats" },
        stat("Actives sur 30 jours", d.activeUsersLast30Days.hidden, d.activeUsersLast30Days.count),
        stat("Inscrites", d.registeredUsers.hidden, d.registeredUsers.count),
        stat("Note moyenne du chat", d.averageMessageRating.hidden, note(d.averageMessageRating)),
        stat("Satisfaction de l'enquête", d.averageSurveySatisfaction.hidden, note(d.averageSurveySatisfaction))),
      el("h2", null, "Sujets les plus demandés dans le chat"),
      bars("Sujet", "Réponses", d.topTopics, v => v, small),
      el("h2", null, "Événements de sécurité par statut"),
      bars("Statut", "Événements", d.safetyEventsByStatus, v => tr("eventStatus", v), small)
    ];
  });
}

/** Barres horizontales dans un vrai tableau : chaque valeur est aussi écrite. */
function bars(labelHeader, countHeader, buckets, label, small) {
  if (!buckets.length) return el("p", { class: "notice" }, "Pas encore de données.");
  const max = Math.max(1, ...buckets.map(b => b.count || 0));
  return el("table", { class: "bars" },
    el("thead", null, el("tr", null, el("th", { scope: "col" }, labelHeader), el("th", { "aria-hidden": "true" }),
      el("th", { scope: "col" }, countHeader))),
    el("tbody", null, buckets.map(b => {
      const bar = el("div", { class: "bar", title: label(b.label) + " : " + (b.hidden ? small : b.count) });
      bar.style.width = 100 * (b.count || 0) / max + "%";
      return el("tr", null, el("td", null, label(b.label)), el("td", { "aria-hidden": "true" }, b.hidden ? null : bar),
        el("td", { class: "num" }, b.hidden ? small : b.count));
    })));
}

// ------------------------------------------------------------------ B3 : file de sécurité

const SEVERITIES = ["Critical", "High", "Medium", "Low"];

function safety(body) {
  const zone = el("div");
  let current = { status: "Open" };
  const load = () => fill(zone, async () => {
    const rows = await api("GET", query("/safety", current));
    rows.sort((a, b) => SEVERITIES.indexOf(a.severity) - SEVERITIES.indexOf(b.severity)
      || a.flaggedAt.localeCompare(b.flaggedAt));
    return table(["Gravité", "Origine", "Signalé le", "Statut", "Référent", "Résolu en", ""], rows.map(e => [
      severity(e.severity), tr("trigger", e.triggerType), dateTime(e.flaggedAt), tr("eventStatus", e.status),
      e.reviewerId || "Non attribué", delay(e.resolutionDelaySeconds),
      el("button", { type: "button", onclick: () => safetyDetail(e.eventId, load) }, "Traiter")
    ]), "Aucun événement avec ce statut.");
  });
  body.append(el("p", { class: "muted" }, "Les plus graves d'abord, puis les plus anciens. Chaque consultation est inscrite au journal d'accès."),
    filters([field("Statut", "status", { options: L.eventStatus, empty: "Tous", value: "Open" })],
      v => { current = v; load(); }), zone);
  load();
}

function delay(seconds) {
  if (seconds == null) return "–";
  const h = Math.floor(seconds / 3600);
  if (h >= 48) return Math.floor(h / 24) + " jours";
  return h ? h + " h " + Math.floor(seconds % 3600 / 60) + " min" : Math.floor(seconds / 60) + " min";
}

async function safetyDetail(id, refresh) {
  let e;
  try { e = await api("GET", "/safety/" + id); } catch (x) { return toast(x.message); }
  const show = e => {
    const done = (updated, text) => { toast(text); refresh(); show(updated); };
    const mine = session.role === "Admin" || e.reviewerId === session.staffId;
    let work = null;
    if (e.status === "Open" || (e.status === "In progress" && session.role === "Admin")) {
      work = session.role === "Admin"
        ? form("Attribuer", field("Code du référent sécurité", "reviewerId",
            { required: true, pattern: "[A-Z]{2}-[0-9]{2,3}", placeholder: "SR-01", value: e.reviewerId }),
            async v => done(await api("POST", "/safety/" + id + "/assign", v), "Événement attribué."))
        : form("Prendre en charge", null,
            async () => done(await api("POST", "/safety/" + id + "/assign", {}), "Événement pris en charge."));
    }
    let next = null;
    if (e.status === "In progress" && mine) {
      next = form("Marquer comme résolu", [
        field("Action menée", "actionTaken", { options: L.action, value: e.actionTaken, empty: "Choisir", required: true }),
        field("Service vers lequel elle a été orientée (facultatif)", "orgId",
          { pattern: "ORG-[0-9]{3}", placeholder: "ORG-002", value: e.orgId }),
        field("Suite de l'orientation (facultatif)", "referralOutcome",
          { options: L.referral, value: e.referralOutcome, empty: "Non précisé" })
      ], async v => done(await api("POST", "/safety/" + id + "/status", { status: "Resolved", ...v }), "Événement résolu."));
    } else if (e.status === "Resolved" && mine) {
      next = form("Clore l'événement", null,
        async () => done(await api("POST", "/safety/" + id + "/status", { status: "Closed" }), "Événement clos."));
    } else if (e.status !== "Open" && e.status !== "Closed" && !mine) {
      next = el("p", { class: "notice" }, "Cet événement est attribué à " + e.reviewerId + ".");
    }
    openDialog(tr("trigger", e.triggerType), facts([
      ["Gravité", severity(e.severity)], ["Statut", tr("eventStatus", e.status)],
      ["Signalé le", dateTime(e.flaggedAt)], ["Référent", e.reviewerId || "Non attribué"],
      ["Action menée", tr("action", e.actionTaken)], ["Service", e.orgId], ["Suite", tr("referral", e.referralOutcome)],
      ["Résolu le", dateTime(e.resolvedAt)], ["Délai de résolution", delay(e.resolutionDelaySeconds)],
      ["Conversation", e.sessionId]]), work, next);
  };
  show(e);
}

// ------------------------------------------------------------------ B2 : contenus

function contents(body) {
  const zone = el("div");
  let current = { status: is() || session.role === "Clinical reviewer" ? "Draft" : "" };
  const load = () => fill(zone, async () => {
    const rows = await api("GET", query("/kb", current));
    return table(["Code", "Titre", "Sujet", "Langue", "Version", "Statut", "Expire le", ""], rows.map(k => [
      k.contentId, k.title, k.topic, tr("language", k.language), k.version, tr("kbStatus", k.status), date(k.expiryDate),
      el("button", { type: "button", onclick: () => kbDetail(k.contentId, load) }, "Ouvrir")
    ]), "Aucune fiche avec ce statut.");
  });
  body.append(
    el("p", { class: "muted" }, "L'équipe contenu écrit, le relecteur clinique approuve ou retire. Seules les fiches approuvées et non expirées sont visibles dans l'application."),
    filters([field("Statut", "status", { options: L.kbStatus, empty: "Tous", value: current.status }),
      is("Content team") && el("button", { type: "button", class: "primary", onclick: () => kbForm(null, load) }, "Nouvelle fiche")]
      .filter(Boolean), v => { current = v; load(); }), zone);
  load();
}

async function kbDetail(id, refresh) {
  let k;
  try { k = await api("GET", "/kb/" + id); } catch (x) { return toast(x.message); }
  showKb(k, refresh);
}

function showKb(k, refresh) {
  const done = (updated, text) => { toast(text); refresh(); showKb(updated, refresh); };
  const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  openDialog(k.title,
    k.fictional && el("p", { class: "notice warn" }, "Contenu fictif, non validé médicalement."),
    facts([["Code", k.contentId], ["Statut", tr("kbStatus", k.status)], ["Version", k.version], ["Sujet", k.topic],
      ["Langue", tr("language", k.language)], ["Source", tr("source", k.sourceType) + " : " + k.sourceReference],
      ["Niveau de preuve", tr("evidence", k.evidenceLevel)], ["Contexte tunisien", tr("local", k.localApplicability)],
      ["Relecteur", k.clinicalReviewer], ["Revue le", date(k.reviewDate)], ["Expire le", date(k.expiryDate)],
      ["Remplacée par", k.supersededBy]]),
    el("div", { class: "text", dir: "auto" }, k.contentText),
    k.status !== "Retired" && is("Content team") && el("div", { class: "actions" },
      el("button", { type: "button", onclick: () => kbForm(k, refresh) },
        k.status === "Draft" ? "Modifier le brouillon" : "Préparer une nouvelle version")),
    k.status === "Draft" && is("Clinical reviewer") && form("Approuver cette fiche",
      field("Date d'expiration (12 mois si vide)", "expiryDate", { type: "date", min: tomorrow }),
      async v => done(await api("POST", "/kb/" + k.contentId + "/approve", v), "Fiche approuvée.")),
    k.status !== "Retired" && is("Clinical reviewer") && form("Retirer cette fiche", null, async () => {
      if (!confirm("Retirer définitivement la fiche " + k.contentId + " ? Elle ne pourra plus être modifiée ni approuvée.")) return;
      done(await api("POST", "/kb/" + k.contentId + "/retire"), "Fiche retirée.");
    }, "danger"));
}

function kbForm(k, refresh) {
  const topics = [...new Set([...TOPICS, ...(k ? [k.topic] : [])])];
  openDialog(k ? "Modifier " + k.contentId : "Nouvelle fiche",
    k?.status === "Clinically approved" && el("p", { class: "notice" },
      "Un nouveau brouillon sera créé. La version " + k.version + " reste visible jusqu'à l'approbation de la nouvelle."),
    form(k ? "Enregistrer" : "Créer le brouillon", [
      field("Titre", "title", { required: true, maxlength: 200, value: k?.title }),
      field("Sujet", "topic", { options: Object.fromEntries(topics.map(t => [t, t])), empty: "Choisir", required: true, value: k?.topic }),
      field("Langue", "language", { options: L.language, required: true, value: k?.language || "French" }),
      field("Texte", "contentText", { textarea: true, required: true, maxlength: 20000, dir: "auto", value: k?.contentText }),
      field("Type de source", "sourceType", { options: L.source, empty: "Choisir", required: true, value: k?.sourceType }),
      field("Référence de la source", "sourceReference", { required: true, maxlength: 2000, value: k?.sourceReference }),
      field("Niveau de preuve", "evidenceLevel", { options: L.evidence, empty: "Non précisé", value: k?.evidenceLevel }),
      field("Contexte tunisien", "localApplicability", { options: L.local, empty: "Non précisé", value: k?.localApplicability })
    ], async v => {
      const saved = k ? await api("PUT", "/kb/" + k.contentId, v) : await api("POST", "/kb", v);
      toast("Brouillon " + saved.contentId + " enregistré.");
      refresh();
      showKb(saved, refresh);
    }));
}

// ------------------------------------------------------------------ B4 : annuaire

function directory(body) {
  const zone = el("div");
  const alert = el("div");
  let current = {};
  let onlyAlerts = false;
  const rowsOf = items => table(["Code", "Nom", "Service", "Gouvernorat", "Téléphone", "Vérifié le", ""], items.map(o => [
    o.orgId, o.orgName, tr("service", o.serviceType), tr("governorate", o.governorate), o.contactPhone || "–",
    date(o.verifiedDate), el("button", { type: "button", onclick: () => orgDetail(o, load) }, "Ouvrir")
  ]), "Aucun service ne correspond.");
  const load = () => {
    fill(alert, async () => {
      const a = await api("GET", "/organisations/alerts");
      if (!a.count) return [];
      return el("div", { class: "notice warn" },
        el("p", null, a.count + (a.count > 1 ? " services n'ont pas été vérifiés" : " service n'a pas été vérifié")
          + " depuis plus de 12 mois."),
        el("button", { type: "button", onclick: () => { onlyAlerts = !onlyAlerts; load(); } },
          onlyAlerts ? "Voir tout l'annuaire" : "Voir seulement ceux-là"));
    });
    fill(zone, async () => rowsOf(onlyAlerts ? (await api("GET", "/organisations/alerts")).items
      : await api("GET", query("/organisations", current))));
  };
  body.append(alert, filters([
    field("Gouvernorat", "governorate", { options: L.governorate, empty: "Tous" }),
    field("Type de service", "serviceType", { options: L.service, empty: "Tous" }),
    el("button", { type: "button", class: "primary", onclick: () => orgForm(null, load) }, "Ajouter un service")
  ], v => { current = v; onlyAlerts = false; load(); }), zone);
  load();
}

function orgDetail(o, refresh) {
  openDialog(o.orgName, facts([["Code", o.orgId], ["Service", tr("service", o.serviceType)],
    ["Gouvernorat", tr("governorate", o.governorate)], ["Téléphone", o.contactPhone], ["Adresse", o.address],
    ["Coût", tr("cost", o.cost)], ["Langues", o.languages.map(l => tr("language", l)).join(", ")],
    ["Vérifié le", date(o.verifiedDate)], ["Mode de vérification", tr("verification", o.verificationMethod)]]),
    el("div", { class: "actions" }, el("button", { type: "button", onclick: () => orgForm(o, refresh) }, "Modifier")),
    form("Marquer comme vérifié aujourd'hui",
      field("Mode de vérification", "verificationMethod", { options: L.verification, empty: "Choisir", required: true }),
      async v => {
        const saved = await api("POST", "/organisations/" + o.orgId + "/verify", v);
        toast("Vérification enregistrée.");
        refresh();
        orgDetail(saved, refresh);
      }));
}

function orgForm(o, refresh) {
  openDialog(o ? "Modifier " + o.orgId : "Ajouter un service", form(o ? "Enregistrer" : "Ajouter", [
    field("Nom", "orgName", { required: true, maxlength: 200, value: o?.orgName }),
    field("Type de service", "serviceType", { options: L.service, empty: "Choisir", required: true, value: o?.serviceType }),
    field("Gouvernorat", "governorate", { options: L.governorate, empty: "Choisir", required: true, value: o?.governorate }),
    field("Téléphone", "contactPhone", { type: "tel", pattern: "[+0-9 ]{8,20}", title: "8 à 20 chiffres, espaces ou +", value: o?.contactPhone }),
    field("Adresse", "address", { maxlength: 500, value: o?.address }),
    field("Coût", "cost", { options: L.cost, empty: "Non renseigné", value: o?.cost }),
    el("fieldset", null, el("legend", null, "Langues parlées (au moins une)"),
      Object.entries(L.language).map(([v, text]) => el("label", { class: "check" },
        el("input", { type: "checkbox", name: "languages", value: v, checked: o?.languages.includes(v) }), text))),
    !o && field("Comment l'avez-vous vérifié ?", "verificationMethod", { options: L.verification, empty: "Choisir", required: true })
  ].filter(Boolean), async (v, f) => {
    v.languages = new FormData(f).getAll("languages");
    if (!v.languages.length) throw new Error("Cochez au moins une langue.");
    const saved = o ? await api("PUT", "/organisations/" + o.orgId, v) : await api("POST", "/organisations", v);
    toast(saved.orgId + " enregistré.");
    refresh();
    orgDetail(saved, refresh);
  }));
}

// ------------------------------------------------------------------ B5 : demandes

function requests(body) {
  const zone = el("div");
  let current = { status: "Open" };
  const load = () => fill(zone, async () => {
    const rows = await api("GET", query("/requests", current));
    return table(["Code", "Type", "Reçue le", "Attente", "Prise en charge", "Statut", ""], rows.map(r => [
      r.requestId, tr("request", r.recordType), date(r.receivedAt), r.closedAt ? "–" : days(r.ageDays),
      r.handledBy || "Personne", tr("requestStatus", r.status),
      el("button", { type: "button", onclick: () => requestDetail(r.requestId, load) }, "Traiter")
    ]), "Aucune demande ne correspond.");
  });
  body.append(el("p", { class: "muted" }, "Les utilisatrices sont désignées par leur pseudonyme, jamais par leur nom. Chaque consultation est inscrite au journal d'accès."),
    filters([field("Statut", "status", { options: L.requestStatus, empty: "Tous", value: "Open" }),
      field("Type", "type", { options: L.request, empty: "Tous" })], v => { current = v; load(); }), zone);
  load();
}

const days = n => n === 0 ? "Reçue aujourd'hui" : n === 1 ? "1 jour" : n + " jours";

async function requestDetail(id, refresh) {
  let r;
  try { r = await api("GET", "/requests/" + id); } catch (x) { return toast(x.message); }
  const show = r => {
    const done = (updated, text) => { toast(text); refresh(); show(updated); };
    const mine = !r.handledBy || r.handledBy === session.staffId || session.role === "Admin";
    const incident = r.recordType === "Incident / breach";
    openDialog(tr("request", r.recordType), facts([["Code", r.requestId], ["Statut", tr("requestStatus", r.status)],
      ["Utilisatrice", r.userPid || "Compte supprimé ou non lié"], ["Reçue le", date(r.receivedAt)],
      ["Prise en charge par", r.handledBy], ["Clôturée le", date(r.closedAt)], ["Suite donnée", r.outcome],
      incident && ["INPDP notifiée", r.inpdpNotified ? "Oui" : "Non"]].filter(Boolean)),
      !r.closedAt && !r.handledBy && form("Prendre en charge", null,
        async () => done(await api("POST", "/requests/" + id + "/assign"), "Demande prise en charge.")),
      !r.closedAt && !mine && el("p", { class: "notice" }, "Cette demande est prise en charge par " + r.handledBy + "."),
      !r.closedAt && mine && [
        r.recordType === "Deletion request" && r.userPid && (r.handledBy
          ? form("Effacer le compte et clôturer", el("p", { class: "notice warn" },
              "Efface définitivement le profil, l'identité, les données de santé, les conversations, le jeu et les enquêtes. "
              + "Les consentements et cette demande restent comme preuve, sans lien avec la personne."), async () => {
              if (!confirm("Effacer définitivement le compte lié à " + id + " ? Cette action est irréversible.")) return;
              done(await api("POST", "/requests/" + id + "/erase"), "Compte effacé et demande clôturée.");
            }, "danger")
          : el("p", { class: "notice" }, "Prenez la demande en charge pour pouvoir effacer le compte.")),
        r.recordType === "Deletion request" && r.userPid && el("h2", null, "Clôturer sans effacer"),
        r.recordType === "Deletion request" && r.userPid && el("p", { class: "muted" },
          "Par exemple si l'utilisatrice a changé d'avis. Le compte reste intact."),
        form(r.recordType === "Deletion request" && r.userPid ? "Clôturer sans effacer" : "Clôturer la demande", [
          field("Suite donnée", "outcome", { textarea: true, required: true, maxlength: 2000 }),
          incident && field("INPDP notifiée", "inpdpNotified", { options: { true: "Oui", false: "Non" }, empty: "Choisir", required: true })
        ].filter(Boolean), async v => done(await api("POST", "/requests/" + id + "/close",
          { outcome: v.outcome, inpdpNotified: incident ? v.inpdpNotified === "true" : null }), "Demande clôturée."))]);
  };
  show(r);
}

// ------------------------------------------------------------------ B6 : journal d'accès

function accessLog(body) {
  const zone = el("div");
  let current = {};
  const load = () => fill(zone, async () => {
    const rows = await api("GET", query("/access-log", { ...current, limit: 200 }));
    return table(["Date", "Membre", "Action", "Données", "Référence", "Motif"], rows.map(e => [
      dateTime(e.accessedAt), e.staffId, tr("logAction", e.action), tr("table", e.tableName),
      e.recordRef.startsWith("list") ? "Liste" : e.recordRef, tr("purpose", e.purpose)
    ]), "Aucune ligne ne correspond.");
  });
  body.append(el("p", { class: "muted" }, "Les 200 lignes les plus récentes. Le journal ne peut être ni modifié ni effacé, et votre consultation y est inscrite."),
    filters([
      field("Membre", "staffId", { placeholder: "SR-01" }),
      field("Données", "table", { options: L.table, empty: "Toutes" }),
      field("Action", "action", { options: L.logAction, empty: "Toutes" }),
      field("Du", "from", { type: "date" }), field("Au", "to", { type: "date" })
    ], v => { current = v; load(); }), zone);
  load();
}

// ------------------------------------------------------------------ Démarrage

$("login-form").addEventListener("submit", async e => {
  e.preventDefault();
  const button = e.target.querySelector("button");
  button.disabled = true;
  $("login-error").textContent = "";
  try {
    session = await api("POST", "/auth/login", { login: $("login-name").value.trim(), password: $("login-password").value });
    sessionStorage.setItem("staff", JSON.stringify(session));
    $("login-password").value = "";
    enter();
  } catch (x) {
    $("login-error").textContent = x.message;
  }
  button.disabled = false;
});
$("logout").addEventListener("click", logout);

(async () => {
  try {
    session = JSON.parse(sessionStorage.getItem("staff"));
    if (session) await api("GET", "/me"); // le jeton a pu expirer pendant que l'onglet était ouvert
  } catch {
    session = null;
  }
  if (session) enter(); else if ($("login-error").textContent === "") logout();
})();
