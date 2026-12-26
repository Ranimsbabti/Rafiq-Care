package tn.rafiqcare.app.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import retrofit2.Call;
import retrofit2.Response;
import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.StaffClient;

/** Base des écrans de l'équipe : connexion obligatoire, appels à l'API et fenêtres de confirmation. */
abstract class StaffScreen extends AppCompatActivity {

    interface Done<T> {
        void run(T body);
    }

    /** Appelé à chaque affichage, seulement si l'équipe est connectée. */
    protected void onReady() {}

    /** Faux seulement pour l'écran de connexion. */
    protected boolean needsSession() {
        return true;
    }

    /** Affiche ou cache l'indicateur de chargement. */
    protected abstract void loading(boolean loading);

    @Override
    protected void onResume() {
        super.onResume();
        if (StaffClient.isOpen()) {
            onReady();
        } else if (needsSession()) {
            // Android a fermé l'application en arrière-plan : le jeton, gardé en mémoire, a disparu.
            toLogin();
        }
    }

    protected final void toLogin() {
        startActivity(new Intent(this, StaffLoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    protected final <T> void call(Call<T> call, Done<T> done) {
        call(call, done, () -> {});
    }

    protected final <T> void call(Call<T> call, Done<T> done, Runnable onFailure) {
        loading(true);
        call.enqueue(new ApiCallback<T>(this) {
            @Override
            public void onSuccess(T body) {
                loading(false);
                done.run(body);
            }

            @Override
            public void onError(String code, String message) {
                loading(false);
                onFailure.run();
                super.onError(code, message);
            }

            @Override
            public void onResponse(Call<T> c, Response<T> response) {
                if (response.isSuccessful()) {
                    onSuccess(response.body());
                } else if (response.code() == 401 && StaffClient.isOpen()) {
                    StaffClient.close();
                    toast(R.string.error_session_expired);
                    toLogin();
                } else {
                    fail(response); // sans passer par la session des utilisatrices
                }
            }
        });
    }

    protected final void confirm(int message, int positive, Runnable action) {
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton(positive, (d, w) -> action.run())
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    protected final void toast(int id) {
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
    }

    protected final void setText(int id, String value) {
        TextView view = findViewById(id);
        view.setText(value);
    }

    protected final String label(int arrayId, String[] values, String value) {
        return Labels.label(this, arrayId, values, value);
    }

    protected final String orDash(String value) {
        return value == null || value.trim().isEmpty() ? "–" : value;
    }

    /** Champ facultatif : l'API attend null et non une chaîne vide. */
    protected static String orNull(TextView input) {
        String s = input.getText().toString().trim();
        return s.isEmpty() ? null : s;
    }
}
