package tn.rafiqcare.app.ui;

import android.content.Context;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.Choices;
import tn.rafiqcare.app.data.Languages;

/** Libellés traduits des valeurs de l'API. Une valeur inconnue (nouveau sujet...) est affichée telle quelle. */
final class Labels {

    private Labels() {}

    static String topic(Context c, String value) {
        return label(c, R.array.kb_topics_display, Choices.KB_TOPICS, value);
    }

    static String language(Context c, String value) {
        return label(c, R.array.languages_display, Languages.VALUES, value);
    }

    static String evidence(Context c, String value) {
        return label(c, R.array.evidence_levels_display, Choices.EVIDENCE_LEVELS, value);
    }

    static String serviceType(Context c, String value) {
        return label(c, R.array.service_types_display, Choices.SERVICE_TYPES, value);
    }

    static String cost(Context c, String value) {
        return label(c, R.array.costs_display, Choices.COSTS, value);
    }

    private static String label(Context c, int arrayId, String[] values, String value) {
        if (value == null) {
            return c.getString(R.string.not_available);
        }
        int i = Choices.indexOf(values, value);
        return i >= 0 ? c.getResources().getStringArray(arrayId)[i] : value;
    }
}
