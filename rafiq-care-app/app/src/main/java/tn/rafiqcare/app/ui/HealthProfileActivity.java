package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;

/** M3 : « Mon parcours ». Aucun champ n'est obligatoire. */
public class HealthProfileActivity extends AppCompatActivity {

    private static final String STATE_LOADED = "loaded";
    private static final String STATE_TREATMENTS = "treatments";
    private static final int MIN_YEAR = 1950; // même limite que l'API

    private Spinner cancerType;
    private Spinner carePhase;
    private Spinner diagnosisBand;
    private EditText diagnosisYear;
    private Spinner facilityType;
    private CheckboxGroup treatments;
    private RadioGroup fertility;
    private Button save;
    private Button retry;
    private ProgressBar progress;
    /** Tant que le parcours n'est pas chargé, on n'enregistre pas : on effacerait les vraies valeurs. */
    private boolean loaded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_profile);
        cancerType = findViewById(R.id.spinnerCancerType);
        carePhase = findViewById(R.id.spinnerCarePhase);
        diagnosisBand = findViewById(R.id.spinnerDiagnosisBand);
        diagnosisYear = findViewById(R.id.inputDiagnosisYear);
        facilityType = findViewById(R.id.spinnerFacility);
        fertility = findViewById(R.id.radioFertility);
        save = findViewById(R.id.btnSave);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);

        Forms.fill(cancerType, getResources().getStringArray(R.array.cancer_types_display));
        Forms.fill(carePhase, getResources().getStringArray(R.array.care_phases_display));
        Forms.fill(diagnosisBand, getResources().getStringArray(R.array.diagnosis_bands_display));
        Forms.fill(facilityType, getResources().getStringArray(R.array.facility_types_display));
        treatments = new CheckboxGroup(findViewById(R.id.groupTreatments), Choices.TREATMENTS,
                getResources().getStringArray(R.array.treatments_display), Choices.PREFER_NOT_TO_SAY);

        // Si l'année est donnée, l'API en déduit l'ancienneté : la liste ne sert plus.
        diagnosisYear.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                diagnosisBand.setEnabled(s.length() == 0);
            }
        });
        save.setOnClickListener(v -> save());
        retry.setOnClickListener(v -> load());

        loaded = savedInstanceState != null && savedInstanceState.getBoolean(STATE_LOADED);
        if (loaded) {
            treatments.setSelected(savedInstanceState.getStringArrayList(STATE_TREATMENTS));
            setLoading(false);
        } else {
            load();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_LOADED, loaded);
        outState.putStringArrayList(STATE_TREATMENTS, treatments.getSelected());
    }

    private void load() {
        setLoading(true);
        ApiClient.get().healthProfile().enqueue(new HealthCallback<ApiModels.HealthProfile>(this) {
            @Override
            public void onSuccess(ApiModels.HealthProfile p) {
                show(p);
                loaded = true;
                setLoading(false);
            }

            @Override
            void onHealthError(String code, String message) {
                if ("HEALTH_PROFILE_NOT_FOUND".equals(code)) {
                    loaded = true; // première visite : formulaire vide, ce n'est pas une erreur
                } else {
                    super.onHealthError(code, message);
                }
                setLoading(false);
            }
        });
    }

    private void show(ApiModels.HealthProfile p) {
        Forms.select(cancerType, Choices.CANCER_TYPES, p.cancerType);
        Forms.select(carePhase, Choices.CARE_PHASES, p.carePhase);
        Forms.select(diagnosisBand, Choices.DIAGNOSIS_BANDS, p.diagnosisPeriodBand);
        diagnosisYear.setText(p.diagnosisYear == null ? "" : String.valueOf(p.diagnosisYear));
        Forms.select(facilityType, Choices.FACILITY_TYPES, p.facilityType);
        treatments.setSelected(p.treatments);
        fertility.check(p.fertilityInfoInterest == null ? R.id.radioFertilityNoAnswer
                : p.fertilityInfoInterest ? R.id.radioFertilityYes : R.id.radioFertilityNo);
    }

    private void save() {
        Integer year = null;
        String yearText = diagnosisYear.getText().toString().trim();
        if (!yearText.isEmpty()) {
            year = Integer.valueOf(yearText); // chiffres seulement, 4 au maximum (voir le layout)
            if (year < MIN_YEAR || year > Calendar.getInstance().get(Calendar.YEAR)) {
                diagnosisYear.setError(getString(R.string.error_diagnosis_year));
                diagnosisYear.requestFocus();
                return;
            }
        }

        ApiModels.HealthProfile p = new ApiModels.HealthProfile();
        p.cancerType = Forms.selected(cancerType, Choices.CANCER_TYPES);
        p.carePhase = Forms.selected(carePhase, Choices.CARE_PHASES);
        p.diagnosisYear = year;
        p.diagnosisPeriodBand = year != null ? null : Forms.selected(diagnosisBand, Choices.DIAGNOSIS_BANDS);
        p.facilityType = Forms.selected(facilityType, Choices.FACILITY_TYPES);
        p.treatments = treatments.getSelected();
        int choice = fertility.getCheckedRadioButtonId();
        if (choice == R.id.radioFertilityYes) {
            p.fertilityInfoInterest = true;
        } else if (choice == R.id.radioFertilityNo) {
            p.fertilityInfoInterest = false;
        } // sinon null : pas de réponse

        setLoading(true);
        ApiClient.get().saveHealthProfile(p).enqueue(new HealthCallback<ApiModels.HealthProfile>(this) {
            @Override
            public void onSuccess(ApiModels.HealthProfile body) {
                Toast.makeText(HealthProfileActivity.this, R.string.saved, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            void onHealthError(String code, String message) {
                setLoading(false);
                super.onHealthError(code, message);
            }
        });
    }

    private void setLoading(boolean loading) {
        save.setEnabled(!loading && loaded);
        retry.setVisibility(!loading && !loaded ? View.VISIBLE : View.GONE);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
