package tn.rafiqcare.app.data;

/** Listes fermées de l'espace équipe. MÊME ORDRE que les tableaux « staff_..._display » de arrays_staff.xml. */
public final class StaffChoices {

    private StaffChoices() {}

    public static final String[] ROLES = {"Data steward", "Clinical reviewer", "Safety reviewer", "Content team",
            "Admin"};
    public static final String[] SHEET_STATUSES = {"Draft", "Clinically approved", "Retired"};
    public static final String[] SOURCE_TYPES = {"Guideline", "Peer-reviewed article", "Institutional site",
            "Clinical expert", "Patient association"};
    public static final String[] APPLICABILITY = {"Applies", "Needs adaptation", "Not applicable"};
    /** De la plus grave à la moins grave : sert aussi au tri. */
    public static final String[] SEVERITIES = {"Critical", "High", "Medium", "Low"};
    public static final String[] TRIGGERS = {"Distress keyword", "Self-harm mention", "Medical emergency",
            "Diagnosis request", "Dosage request", "User request", "Other"};
    public static final String[] EVENT_STATUSES = {"Open", "In progress", "Resolved", "Closed"};
    public static final String[] ACTIONS_TAKEN = {"Resource shared", "Human contacted", "Referral", "None needed"};
    public static final String[] REFERRALS = {"Contacted", "Attended", "Declined", "Unknown", "N/A"};
    public static final String[] VERIFICATIONS = {"Phone call", "Site visit", "Partner confirmation"};
    public static final String[] REQUEST_TYPES = {"Access request", "Rectification", "Deletion request",
            "Consent withdrawal", "Incident / breach"};
    public static final String[] REQUEST_STATUSES = {"Open", "Closed"};
    public static final String[] LOG_ACTIONS = {"Read", "Export", "Edit", "Delete"};
    public static final String[] LOG_TABLES = {"safety_events", "data_requests", "access_log", "users"};
    public static final String[] PURPOSES = {"Safety follow-up", "Support", "Analysis", "Maintenance", "Audit",
            "Other"};
}
