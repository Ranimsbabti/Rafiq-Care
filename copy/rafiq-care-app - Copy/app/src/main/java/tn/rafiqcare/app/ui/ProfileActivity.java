package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.Languages;

/** M2 : tranche d'âge, gouvernorat et langue. La langue choisie devient celle de l'interface. */
public class ProfileActivity extends AppCompatActivity {

    private static final String STATE_LOADED = "loaded";

    private String[] ageBands;
    private Spinner ageBand;
    private Spinner governorate;
    private Spinner language;
    private Button save;
    private Button retry;
    private ProgressBar progress;
    /** Tant que le profil n'est pas chargé, on n'enregistre pas : on écraserait les vraies valeurs. */
    private boolean loaded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        ageBand = findViewById(R.id.spinnerAge);
        governorate = findViewById(R.id.spinnerGovernorate);
        language = findViewById(R.id.spinnerLanguage);
        save = findViewById(R.id.btnSave);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);

        ageBands = getResources().getStringArray(R.array.age_bands);
        Forms.fill(ageBand, ageBands);
        Forms.fill(governorate, Governorates.NAMES);
        Forms.fill(language, getResources().getStringArray(R.array.languages_display));

        save.setOnClickListener(v -> save());
        retry.setOnClickListener(v -> load());

        loaded = savedInstanceState != null && savedInstanceState.getBoolean(STATE_LOADED);
        if (loaded) {
            setLoading(false); // après une rotation, Android restaure les listes lui-même
        } else {
            load();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_LOADED, loaded);
    }

    private void load() {
        setLoading(true);
        ApiClient.get().me().enqueue(new ApiCallback<ApiModels.UserProfile>(this) {
            @Override
            public void onSuccess(ApiModels.UserProfile p) {
                Forms.select(ageBand, ageBands, p.ageBand);
                Forms.select(governorate, Governorates.CODES, p.governorate);
                Forms.select(language, Languages.VALUES, p.preferredLanguage);
                loaded = true;
                setLoading(false);
            }

            @Override
            public void onError(String code, String message) {
                setLoading(false);
                super.onError(code, message);
            }
        });
    }

    private void save() {
        ApiModels.ProfileUpdateRequest r = new ApiModels.ProfileUpdateRequest();
        r.ageBand = Forms.selected(ageBand, ageBands);
        r.governorate = Forms.selected(governorate, Governorates.CODES);
        r.preferredLanguage = Forms.selected(language, Languages.VALUES);

        setLoading(true);
        ApiClient.get().updateMe(r).enqueue(new ApiCallback<ApiModels.UserProfile>(this) {
            @Override
            public void onSuccess(ApiModels.UserProfile p) {
                Toast.makeText(ProfileActivity.this, R.string.saved, Toast.LENGTH_SHORT).show();
                finish();
                Languages.apply(p.preferredLanguage);
            }

            @Override
            public void onError(String code, String message) {
                setLoading(false);
                super.onError(code, message);
            }
        });
    }

    private void setLoading(boolean loading) {
        save.setEnabled(!loading && loaded);
        retry.setVisibility(!loading && !loaded ? View.VISIBLE : View.GONE);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
