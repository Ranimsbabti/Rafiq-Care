package tn.rafiqcare.app.data;

/**
 * Listes fermées, envoyées telles quelles à l'API (identiques à Patterns.java côté
 * serveur). Chaque tableau a le MÊME ORDRE que le tableau traduit « ..._display » de
 * arrays_health.xml, arrays_services.xml ou arrays_survey.xml. null = pas de réponse enregistrée.
 */
public final class Choices {

    private Choices() {}

    public static final String PREFER_NOT_TO_SAY = "Prefer not to say";

    public static final String[] CANCER_TYPES = {null, "Breast", "Cervical", "Other", PREFER_NOT_TO_SAY};

    public static final String[] CARE_PHASES = {null, "Suspicion", "Diagnosis", "Treatment", "Surgery",
            "Post-treatment", "Remission", PREFER_NOT_TO_SAY};

    /** L'API n'a pas de valeur « Prefer not to say » ici : ne pas répondre = null. */
    public static final String[] DIAGNOSIS_BANDS = {null, "<1 yr", "1-2 yrs", "3-5 yrs", ">5 yrs"};

    public static final String[] FACILITY_TYPES = {null, "Public hospital", "Private clinic", "Abroad",
            PREFER_NOT_TO_SAY};

    public static final String[] TREATMENTS = {"Surgery", "Reconstruction", "Chemotherapy", "Radiotherapy",
            "Hormone therapy", "Targeted therapy", "Immunotherapy", PREFER_NOT_TO_SAY};

    public static final String[] SIDE_EFFECTS = {"Fatigue", "Nausea", "Pain", "Hair loss", "Sleep problems",
            "Anxiety", "Low mood", "Appetite change", "Skin reaction", "Lymphedema", "Hot flashes"};

    /** Sujets de la bibliothèque (taxonomie provisoire, Q-08). Sert à la traduction ; l'API donne la vraie liste. */
    public static final String[] KB_TOPICS = {"Activité physique", "Chirurgie", "Droits et aide financière",
            "Effets secondaires", "Fertilité", "Nutrition", "Prothèses et perruques", "Radiothérapie",
            "Soutien psychologique", "Suivi après traitement"};

    public static final String[] LANGUAGE_FILTER = {null, "Arabic", "French", "English"};

    public static final String[] EVIDENCE_LEVELS = {"High", "Moderate", "Low", "Expert opinion"};

    public static final String[] SERVICE_TYPES = {"Oncology", "Psychological", "Legal", "Fertility", "Financial",
            "Peers", "Prosthetics and wigs", "Transport", "CNAM aid"};

    public static final String[] COSTS = {"Free", "Covered by CNAM", "Paid", "Unknown"};

    public static final String[] UNMET_NEEDS = {"Information", "Emotional", "Financial", "Legal", "Fertility",
            "Practical", "Other"};

    public static final String[] SUPPORT_SOURCES = {"Family", "Peers", "Association", "Clinician", "Online",
            "CHIFAA"};

    /** Position de la valeur dans le tableau, ou -1. Accepte null. */
    public static int indexOf(String[] values, String value) {
        for (int i = 0; i < values.length; i++) {
            if (value == null ? values[i] == null : value.equals(values[i])) {
                return i;
            }
        }
        return -1;
    }
}
