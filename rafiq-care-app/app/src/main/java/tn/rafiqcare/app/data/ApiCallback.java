package tn.rafiqcare.app.data;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.google.gson.Gson;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import tn.rafiqcare.app.R;
import tn.rafiqcare.app.ui.WelcomeActivity;

/**
 * Callback commun à tous les appels : gère l'erreur réseau, décode les erreurs de l'API et renvoie
 * vers l'écran de bienvenue si la session a expiré (401 alors qu'un jeton existait).
 */
public abstract class ApiCallback<T> implements Callback<T> {

    /** Code d'erreur quand le serveur est injoignable : l'écran peut alors lire la copie hors ligne. */
    public static final String NETWORK = "NETWORK";

    private final Context context;

    protected ApiCallback(Context context) {
        this.context = context;
    }

    public abstract void onSuccess(T body);

    /** Par défaut : affiche le message. À surcharger pour un traitement particulier (par code). */
    public void onError(String code, String message) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onResponse(Call<T> call, Response<T> response) {
        if (response.isSuccessful()) {
            onSuccess(response.body());
            return;
        }
        ApiModels.ApiError err = parse(response);
        // Compte effacé par l'équipe à la demande de l'utilisatrice : son jeton ne sert plus à rien.
        boolean deleted = "USER_NOT_FOUND".equals(err.code);
        if ((response.code() == 401 || deleted) && TokenStore.hasToken()) {
            TokenStore.clear();
            Toast.makeText(context, deleted ? R.string.error_account_deleted : R.string.error_session_expired,
                    Toast.LENGTH_LONG).show();
            Intent i = new Intent(context, WelcomeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            context.startActivity(i);
            return;
        }
        onError(err.code, display(err));
    }

    /** Affiche l'erreur sans toucher à la session (utilisé aussi par l'espace équipe). */
    protected final void fail(Response<T> response) {
        ApiModels.ApiError err = parse(response);
        onError(err.code, display(err));
    }

    @Override
    public void onFailure(Call<T> call, Throwable t) {
        onError(NETWORK, context.getString(R.string.error_network));
    }

    private ApiModels.ApiError parse(Response<T> response) {
        ApiModels.ApiError err = null;
        try {
            if (response.errorBody() != null) {
                err = new Gson().fromJson(response.errorBody().string(), ApiModels.ApiError.class);
            }
        } catch (Exception ignored) {
            // corps vide ou illisible : message générique ci-dessous
        }
        if (err == null) {
            err = new ApiModels.ApiError();
        }
        if (err.code == null) {
            err.code = "HTTP_" + response.code();
        }
        return err;
    }

    /** Les messages de l'API sont en français : pour les codes connus, on affiche notre traduction. */
    private static int translationOf(String code) {
        switch (code) {
            case "CONSENT_REQUIRED": return R.string.error_consent_required;
            case "INVALID_DIAGNOSIS_YEAR": return R.string.error_diagnosis_year;
            case "INVALID_CHECKIN_DATE": return R.string.error_checkin_date;
            case "KB_NOT_FOUND": return R.string.error_kb_not_found;
            case "CONSENT_NOT_ACTIVE": return R.string.error_consent_not_active;
            case "SESSION_NOT_FOUND": return R.string.error_session_not_found;
            case "MESSAGE_NOT_FOUND": return R.string.error_message_not_found;
            case "QUIZ_NOT_AVAILABLE": return R.string.error_quiz_not_available;
            case "ATTEMPT_FINISHED": return R.string.error_attempt_finished;
            case "ALREADY_ANSWERED": return R.string.error_already_answered;
            case "BAD_CREDENTIALS": return R.string.staff_bad_credentials;
            case "INVALID_ORG": return R.string.staff_invalid_org;
            case "INVALID_REVIEWER": return R.string.staff_invalid_reviewer;
            case "INVALID_STATE": return R.string.staff_invalid_state;
            case "ALREADY_ASSIGNED":
            case "NOT_ASSIGNED": return R.string.staff_not_assigned;
            case "NO_ACCOUNT": return R.string.staff_no_account;
            default: return 0;
        }
    }

    private String display(ApiModels.ApiError err) {
        int translation = translationOf(err.code);
        if (translation != 0) {
            return context.getString(translation);
        }
        if (err.fields != null && !err.fields.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> e : err.fields.entrySet()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(e.getValue());
            }
            return sb.toString();
        }
        return err.message != null ? err.message : context.getString(R.string.error_generic);
    }
}
