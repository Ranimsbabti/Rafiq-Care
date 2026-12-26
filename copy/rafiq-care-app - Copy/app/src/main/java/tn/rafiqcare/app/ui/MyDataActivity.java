package tn.rafiqcare.app.ui;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;

/** M7 : consentements (donner ou retirer un par un), export JSON, demande de suppression du compte. */
public class MyDataActivity extends AppCompatActivity {

    private static final int REQUEST_EXPORT = 1;
    private static final String SERVICE = "Service use";
    private static final String HEALTH = "Health data";
    private static final String SURVEY = "Survey";

    private Button healthButton;
    private Button surveyButton;
    private Button export;
    private Button delete;
    private Button retry;
    private ProgressBar progress;
    private int pending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_data);
        healthButton = findViewById(R.id.btnHealth);
        surveyButton = findViewById(R.id.btnSurvey);
        export = findViewById(R.id.btnExport);
        delete = findViewById(R.id.btnDelete);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);

        export.setOnClickListener(v -> chooseExportFile());
        delete.setOnClickListener(v -> confirm(R.string.delete_title, R.string.delete_message,
                R.string.btn_delete_confirm, this::requestDeletion));
        retry.setOnClickListener(v -> load());
        load();
    }

    private void load() {
        retry.setVisibility(View.GONE);
        loading(true);
        ApiClient.get().myConsents().enqueue(new Callback<List<ApiModels.ConsentView>>() {
            @Override
            void onDone(List<ApiModels.ConsentView> body) {
                showConsents(body);
            }

            @Override
            void onFailed() {
                retry.setVisibility(View.VISIBLE);
            }
        });
        loadRequests();
    }

    // ------------------------------------------------------------------ Consentements

    private void showConsents(List<ApiModels.ConsentView> consents) {
        text(R.id.textService, status(latest(consents, SERVICE)));
        showOptional(consents, HEALTH, R.id.textHealth, healthButton, R.string.withdraw_health_message);
        showOptional(consents, SURVEY, R.id.textSurvey, surveyButton, R.string.withdraw_survey_message);
    }

    private void showOptional(List<ApiModels.ConsentView> consents, String purpose, int textId, Button button,
                              int withdrawMessage) {
        ApiModels.ConsentView c = latest(consents, purpose);
        text(textId, status(c));
        button.setVisibility(View.VISIBLE);
        if (isGiven(c)) {
            button.setText(R.string.btn_withdraw);
            button.setOnClickListener(v -> confirm(R.string.withdraw_title, withdrawMessage,
                    R.string.btn_withdraw, () -> change(purpose, false)));
        } else {
            button.setText(R.string.btn_give);
            button.setOnClickListener(v -> confirm(R.string.give_title,
                    HEALTH.equals(purpose) ? R.string.check_consent_health : R.string.check_consent_survey,
                    R.string.btn_give, () -> change(purpose, true)));
        }
    }

    /** La liste de l'API est triée par date : la dernière ligne d'une finalité est la décision en vigueur. */
    private static ApiModels.ConsentView latest(List<ApiModels.ConsentView> consents, String purpose) {
        ApiModels.ConsentView last = null;
        for (ApiModels.ConsentView c : consents) {
            if (purpose.equals(c.purpose)) {
                last = c;
            }
        }
        return last;
    }

    private static boolean isGiven(ApiModels.ConsentView c) {
        return c != null && "Given".equals(c.status);
    }

    private String status(ApiModels.ConsentView c) {
        if (c == null) {
            return getString(R.string.consent_never);
        }
        if (isGiven(c)) {
            return getString(R.string.consent_given, day(c.givenAt), c.version);
        }
        return c.withdrawnAt != null ? getString(R.string.consent_withdrawn, day(c.withdrawnAt))
                : getString(R.string.consent_expired);
    }

    /** "2026-12-26T00:05:00Z" -> date affichée. */
    private String day(String isoDateTime) {
        return ApiDates.display(this, isoDateTime.substring(0, 10));
    }

    private void change(String purpose, boolean give) {
        ApiModels.ConsentChangeRequest r = new ApiModels.ConsentChangeRequest(purpose);
        loading(true);
        (give ? ApiClient.get().grantConsent(r) : ApiClient.get().withdrawConsent(r))
                .enqueue(new Callback<List<ApiModels.ConsentView>>() {
                    @Override
                    void onDone(List<ApiModels.ConsentView> body) {
                        toast(R.string.saved);
                        showConsents(body);
                    }
                });
    }

    // ------------------------------------------------------------------ Export

    /** L'utilisatrice choisit elle-même où enregistrer : aucune permission de stockage n'est nécessaire. */
    private void chooseExportFile() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json")
                .putExtra(Intent.EXTRA_TITLE, "rafiq-care-mes-donnees.json");
        try {
            startActivityForResult(i, REQUEST_EXPORT);
        } catch (ActivityNotFoundException e) {
            toast(R.string.export_failed);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_EXPORT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            exportTo(data.getData());
        }
    }

    private void exportTo(Uri file) {
        loading(true);
        ApiClient.get().export().enqueue(new Callback<JsonElement>() {
            @Override
            void onDone(JsonElement body) {
                if (write(file, body)) {
                    toast(R.string.export_done);
                } else {
                    deleteFile(file);
                    toast(R.string.export_failed);
                }
            }

            @Override
            void onFailed() {
                deleteFile(file); // le sélecteur a déjà créé un fichier vide
            }
        });
    }

    private boolean write(Uri file, JsonElement json) {
        String content = new GsonBuilder().setPrettyPrinting().serializeNulls().disableHtmlEscaping()
                .create().toJson(json);
        try (OutputStream out = getContentResolver().openOutputStream(file)) {
            if (out == null) {
                return false;
            }
            out.write(content.getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private void deleteFile(Uri file) {
        try {
            DocumentsContract.deleteDocument(getContentResolver(), file);
        } catch (Exception ignored) {
            // tant pis : il reste un fichier vide
        }
    }

    // ------------------------------------------------------------------ Suppression du compte

    private void loadRequests() {
        loading(true);
        ApiClient.get().myRequests().enqueue(new Callback<List<ApiModels.DataRequest>>() {
            @Override
            void onDone(List<ApiModels.DataRequest> requests) {
                ApiModels.DataRequest open = null;
                for (ApiModels.DataRequest r : requests) {
                    if ("Deletion request".equals(r.recordType) && "Open".equals(r.status)) {
                        open = r;
                    }
                }
                showDeletion(open);
            }

            @Override
            void onFailed() {
                retry.setVisibility(View.VISIBLE);
            }
        });
    }

    private void requestDeletion() {
        loading(true);
        ApiClient.get().requestDeletion().enqueue(new Callback<ApiModels.DataRequest>() {
            @Override
            void onDone(ApiModels.DataRequest body) {
                showDeletion(body);
            }
        });
    }

    private void showDeletion(ApiModels.DataRequest open) {
        delete.setVisibility(open == null ? View.VISIBLE : View.GONE);
        text(R.id.textDeletion, open == null ? getString(R.string.delete_info)
                : getString(R.string.delete_pending, open.requestId, ApiDates.display(this, open.receivedAt)));
    }

    // ------------------------------------------------------------------ Outils

    /** Callback de cet écran : gère l'indicateur de chargement, puis appelle onDone ou onFailed. */
    private abstract class Callback<T> extends ApiCallback<T> {
        Callback() {
            super(MyDataActivity.this);
        }

        abstract void onDone(T body);

        void onFailed() {}

        @Override
        public final void onSuccess(T body) {
            loading(false);
            onDone(body);
        }

        @Override
        public final void onError(String code, String message) {
            loading(false);
            super.onError(code, message);
            onFailed();
        }
    }

    /** Plusieurs appels peuvent être en cours : on compte pour cacher l'indicateur au dernier. */
    private void loading(boolean start) {
        pending += start ? 1 : -1;
        boolean busy = pending > 0;
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        healthButton.setEnabled(!busy);
        surveyButton.setEnabled(!busy);
        export.setEnabled(!busy);
        delete.setEnabled(!busy);
    }

    private void confirm(int title, int message, int positive, Runnable action) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positive, (d, w) -> action.run())
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void text(int id, String value) {
        TextView view = findViewById(id);
        view.setText(value);
    }

    private void toast(int id) {
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
    }
}
