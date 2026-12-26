package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;

/** M1 : inscription avec âge, profil minimal et consentements (un par finalité). */
public class RegisterActivity extends AppCompatActivity {

    private static final String[] LANGUAGE_VALUES = {"Arabic", "French", "English"};

    private EditText phone;
    private EditText displayName;
    private Spinner ageBand;
    private Spinner governorate;
    private Spinner language;
    private CheckBox checkAge;
    private CheckBox checkService;
    private CheckBox checkHealth;
    private CheckBox checkSurvey;
    private Button submit;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        phone = findViewById(R.id.inputPhone);
        displayName = findViewById(R.id.inputName);
        ageBand = findViewById(R.id.spinnerAge);
        governorate = findViewById(R.id.spinnerGovernorate);
        language = findViewById(R.id.spinnerLanguage);
        checkAge = findViewById(R.id.checkAge);
        checkService = findViewById(R.id.checkService);
        checkHealth = findViewById(R.id.checkHealth);
        checkSurvey = findViewById(R.id.checkSurvey);
        submit = findViewById(R.id.btnCreate);
        progress = findViewById(R.id.progress);

        ageBand.setAdapter(spinnerAdapter(getResources().getStringArray(R.array.age_bands)));
        governorate.setAdapter(spinnerAdapter(Governorates.NAMES));
        language.setAdapter(spinnerAdapter(getResources().getStringArray(R.array.languages_display)));

        submit.setOnClickListener(v -> submit());
    }

    private ArrayAdapter<String> spinnerAdapter(String[] items) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    private void submit() {
        String phoneText = phone.getText().toString().trim();
        if (phoneText.length() < 8) {
            toast(R.string.error_fill);
            return;
        }
        if (!checkAge.isChecked()) {
            toast(R.string.error_age);
            return;
        }
        if (!checkService.isChecked()) {
            toast(R.string.error_consent_service);
            return;
        }

        ApiModels.RegisterRequest r = new ApiModels.RegisterRequest();
        r.phone = phoneText;
        r.ageConfirmed18Plus = true;
        r.ageBand = getResources().getStringArray(R.array.age_bands)[ageBand.getSelectedItemPosition()];
        r.governorate = Governorates.CODES[governorate.getSelectedItemPosition()];
        r.preferredLanguage = LANGUAGE_VALUES[language.getSelectedItemPosition()];
        String name = displayName.getText().toString().trim();
        r.displayName = name.isEmpty() ? null : name;
        r.consents = new ApiModels.Consents();
        r.consents.serviceUse = true;
        r.consents.healthData = checkHealth.isChecked();
        r.consents.survey = checkSurvey.isChecked();

        setLoading(true);
        ApiClient.get().register(r).enqueue(new ApiCallback<ApiModels.MessageResponse>(this) {
            @Override
            public void onSuccess(ApiModels.MessageResponse body) {
                setLoading(false);
                toast(R.string.account_created);
                Intent i = new Intent(RegisterActivity.this, LoginActivity.class);
                i.putExtra(LoginActivity.EXTRA_PHONE, phoneText);
                startActivity(i);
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

    private void toast(int resId) {
        Toast.makeText(this, resId, Toast.LENGTH_LONG).show();
    }
}
