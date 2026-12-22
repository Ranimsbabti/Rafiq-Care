package tn.rafiqcare.api.common;

/**
 * Listes fermées du catalogue sous forme d'expressions régulières pour la validation (@Pattern).
 * Elles doivent rester identiques aux CHECK de 01_schema.sql : la base reste la dernière barrière,
 * l'API renvoie simplement une erreur claire (400) avant d'arriver à la base.
 */
public final class Patterns {

    private Patterns() {}

    public static final String AGE_BAND = "18-29|30-39|40-49|50-59|60\\+";
    public static final String GOVERNORATE =
            "TN-(11|12|13|14|21|22|23|31|32|33|34|41|42|43|51|52|53|61|71|72|73|81|82|83)";
    /** Langue préférée de l'utilisatrice (users.preferred_language). */
    public static final String LANGUAGE = "Arabic|French|English";

    public static final String CANCER_TYPE = "Breast|Cervical|Other|Prefer not to say";
    public static final String CARE_PHASE =
            "Suspicion|Diagnosis|Treatment|Surgery|Post-treatment|Remission|Prefer not to say";
    public static final String DIAGNOSIS_BAND = "<1 yr|1-2 yrs|3-5 yrs|>5 yrs";
    public static final String FACILITY_TYPE = "Public hospital|Private clinic|Abroad|Prefer not to say";
    public static final String TREATMENT =
            "Surgery|Reconstruction|Chemotherapy|Radiotherapy|Hormone therapy|Targeted therapy|Immunotherapy|Prefer not to say";
    public static final String SIDE_EFFECT =
            "Fatigue|Nausea|Pain|Hair loss|Sleep problems|Anxiety|Low mood|Appetite change|Skin reaction|Lymphedema|Hot flashes";
}
