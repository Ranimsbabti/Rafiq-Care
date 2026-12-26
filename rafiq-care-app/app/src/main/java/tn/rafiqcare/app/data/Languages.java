package tn.rafiqcare.app.data;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * Langue préférée (valeurs de l'API) et langue de l'interface. Il n'y a qu'une seule source de
 * vérité : le profil. L'interface suit toujours la langue préférée enregistrée dans l'API.
 */
public final class Languages {

    private Languages() {}

    /** Même ordre que le tableau languages_display. */
    public static final String[] VALUES = {"Arabic", "French", "English"};

    /** ar-TN et pas seulement ar : mêmes textes, mais chiffres 0-9 comme on les écrit en Tunisie. */
    private static String tagOf(String apiValue) {
        if ("Arabic".equals(apiValue)) return "ar-TN";
        if ("English".equals(apiValue)) return "en";
        return "fr";
    }

    /** Nom affiché de la langue ; rend la valeur de l'API si elle est inconnue. */
    public static String displayName(String apiValue, String[] displayNames) {
        int i = Choices.indexOf(VALUES, apiValue);
        return i >= 0 ? displayNames[i] : apiValue;
    }

    /** Langue actuelle de l'interface, en valeur de l'API. */
    public static String current(Context context) {
        String code = context.getResources().getConfiguration().locale.getLanguage();
        if ("ar".equals(code)) return "Arabic";
        if ("en".equals(code)) return "English";
        return "French";
    }

    /**
     * Applique la langue à toute l'application. Les écrans ouverts sont recréés par AppCompat, et
     * l'arabe passe automatiquement de droite à gauche. Ne fait rien si la langue est déjà la bonne.
     */
    public static void apply(String apiValue) {
        String tag = tagOf(apiValue);
        if (!tag.equals(AppCompatDelegate.getApplicationLocales().toLanguageTags())) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag));
        }
    }
}
