package tn.rafiqcare.app.ui;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.data.ApiCallback;

/**
 * Callback de l'espace santé : si le consentement a été retiré entre-temps, l'API répond
 * CONSENT_REQUIRED ; on affiche le message et on ferme l'écran.
 */
abstract class HealthCallback<T> extends ApiCallback<T> {

    private final AppCompatActivity activity;

    HealthCallback(AppCompatActivity activity) {
        super(activity);
        this.activity = activity;
    }

    /** Toute autre erreur. Par défaut : affiche le message. */
    void onHealthError(String code, String message) {
        super.onError(code, message);
    }

    @Override
    public final void onError(String code, String message) {
        if ("CONSENT_REQUIRED".equals(code)) {
            super.onError(code, message);
            activity.finish();
        } else {
            onHealthError(code, message);
        }
    }
}
