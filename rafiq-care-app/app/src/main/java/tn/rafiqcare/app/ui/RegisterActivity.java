package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.Languages;

/**
 * M1 : inscription en 5 étapes. L'âge, puis un écran par finalité de consentement (service, santé,
 * enquête), puis le profil. Chaque question attend une vraie réponse, « oui » ou « non » : rien n'est
 * coché d'avance. Rien n'est envoyé à l'API avant le dernier bouton.
 */
public class RegisterActivity extends AppCompatActivity {

    private static final String STATE_STEP = "step";
    private static final String STATE_HEALTH = "health";
    private static final String STATE_SURVEY = "survey";

    private static final int AGE = 0;
    private static final int SERVICE = 1;
    private static final int HEALTH = 2;
    private static final int SURVEY = 3;
    private static final int PROFILE = 4;
    /** Écrans d'arrêt : l'inscription ne peut pas continuer. */
    private static final int UNDER_18 = 5;
    private static final int SERVICE_REFUSED = 6;

    private int step = AGE;
    private boolean healthConsent;
    private boolean surveyConsent;

    private ScrollView scroll;
    private TextView stepNumber;
    private TextView title;
    private TextView text;
    private Button yes;
    private Button no;
    private View profile;
    private EditText phone;
    private EditText displayName;
    private Spinner ageBand;
    private Spinner governorate;
    private Spinner language;
    private Button submit;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        scroll = findViewById(R.id.scroll);
        stepNumber = findViewById(R.id.textStep);
        title = findViewById(R.id.textTitle);
        text = findViewById(R.id.textMessage);
        yes = findViewById(R.id.btnYes);
        no = findViewById(R.id.btnNo);
        profile = findViewById(R.id.sectionProfile);
        phone = findViewById(R.id.inputPhone);
        displayName = findViewById(R.id.inputName);
        ageBand = findViewById(R.id.spinnerAge);
        governorate = findViewById(R.id.spinnerGovernorate);
        language = findViewById(R.id.spinnerLanguage);
        submit = findViewById(R.id.btnCreate);
        progress = findViewById(R.id.progress);

        Forms.fill(ageBand, getResources().getStringArray(R.array.age_bands));
        Forms.fill(governorate, Governorates.NAMES);
        Forms.fill(language, getResources().getStringArray(R.array.languages_display));

        yes.setOnClickListener(v -> answer(true));
        no.setOnClickListener(v -> answer(false));
        submit.setOnClickListener(v -> submit());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                back();
            }
        });

        if (savedInstanceState != null) {
            step = savedInstanceState.getInt(STATE_STEP);
            healthConsent = savedInstanceState.getBoolean(STATE_HEALTH);
            surveyConsent = savedInstanceState.getBoolean(STATE_SURVEY);
        } else {
            Forms.select(language, Languages.VALUES, Languages.current(this));
        }
        show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_STEP, step);
        outState.putBoolean(STATE_HEALTH, healthConsent);
        outState.putBoolean(STATE_SURVEY, surveyConsent);
    }

    // ------------------------------------------------------------------ Étapes

    private void answer(boolean accepted) {
        switch (step) {
            case AGE:
                goTo(accepted ? SERVICE : UNDER_18);
                break;
            case SERVICE:
                goTo(accepted ? HEALTH : SERVICE_REFUSED);
                break;
            case HEALTH:
                healthConsent = accepted;
                goTo(SURVEY);
                break;
            case SURVEY:
                surveyConsent = accepted;
                goTo(PROFILE);
                break;
            default:
                finish(); // écrans d'arrêt : un seul bouton, retour à l'accueil
        }
    }

    private void back() {
        if (progress.getVisibility() == View.VISIBLE) {
            return; // la création du compte est en cours
        }
        if (step == SERVICE_REFUSED) {
            goTo(SERVICE); // elle peut relire et changer d'avis
        } else if (step == AGE || step == UNDER_18) {
            finish();
        } else {
            goTo(step - 1);
        }
    }

    private void goTo(int newStep) {
        step = newStep;
        show();
        scroll.scrollTo(0, 0);
    }

    private void show() {
        boolean stopped = step == UNDER_18 || step == SERVICE_REFUSED;
        stepNumber.setVisibility(stopped ? View.GONE : View.VISIBLE);
        stepNumber.setText(getString(R.string.register_step, step + 1, PROFILE + 1));
        profile.setVisibility(step == PROFILE ? View.VISIBLE : View.GONE);
        yes.setVisibility(step == PROFILE || stopped ? View.GONE : View.VISIBLE);
        no.setVisibility(step == PROFILE ? View.GONE : View.VISIBLE);
        yes.setText(step == AGE ? R.string.register_age_yes : R.string.register_accept);
        no.setText(step == AGE ? R.string.register_age_no
                : stopped ? R.string.register_leave : R.string.register_refuse);
        switch (step) {
            case AGE:
                message(R.string.register_age_title, R.string.register_age_text);
                break;
            case SERVICE:
                message(R.string.register_service_title, R.string.register_service_text);
                break;
            case HEALTH:
                message(R.string.register_health_title, R.string.register_health_text);
                break;
            case SURVEY:
                message(R.string.register_survey_title, R.string.register_survey_text);
                break;
            case UNDER_18:
                message(R.string.register_under18_title, R.string.register_under18_text);
                break;
            case SERVICE_REFUSED:
                message(R.string.register_refused_title, R.string.register_refused_text);
                break;
            default:
                message(R.string.register_title, R.string.register_profile_text);
        }
    }

    private void message(int titleId, int textId) {
        title.setText(titleId);
        text.setText(textId);
    }

    // ------------------------------------------------------------------ Création du compte

    private void submit() {
        String phoneText = phone.getText().toString().trim();
        if (phoneText.length() < 8) {
            phone.setError(getString(R.string.error_phone));
            phone.requestFocus();
            return;
        }

        ApiModels.RegisterRequest r = new ApiModels.RegisterRequest();
        r.phone = phoneText;
        r.ageConfirmed18Plus = true; // sinon, elle est restée sur l'écran UNDER_18
        r.ageBand = getResources().getStringArray(R.array.age_bands)[ageBand.getSelectedItemPosition()];
        r.governorate = Forms.selected(governorate, Governorates.CODES);
        r.preferredLanguage = Forms.selected(language, Languages.VALUES);
        String name = displayName.getText().toString().trim();
        r.displayName = name.isEmpty() ? null : name;
        r.consents = new ApiModels.Consents();
        r.consents.serviceUse = true; // sinon, elle est restée sur l'écran SERVICE_REFUSED
        r.consents.healthData = healthConsent;
        r.consents.survey = surveyConsent;

        setLoading(true);
        ApiClient.get().register(r).enqueue(new ApiCallback<ApiModels.MessageResponse>(this) {
            @Override
            public void onSuccess(ApiModels.MessageResponse body) {
                Toast.makeText(RegisterActivity.this, R.string.account_created, Toast.LENGTH_LONG).show();
                startActivity(new Intent(RegisterActivity.this, LoginActivity.class)
                        .putExtra(LoginActivity.EXTRA_PHONE, phoneText));
                finish();
            }

            @Override
            public void onError(String code, String message) {
                setLoading(false);
                super.onError(code, message);
            }
        });
    }

    private void setLoading(boolean loading) {
        submit.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
