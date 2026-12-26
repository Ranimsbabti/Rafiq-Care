package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.Languages;
import tn.rafiqcare.app.data.TokenStore;

/** Accueil : menu des modules. */
public class HomeActivity extends AppCompatActivity {

    private TextView greeting;
    private View menuHealth;
    private View menuSurvey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        greeting = findViewById(R.id.textGreeting);
        menuHealth = findViewById(R.id.menuHealth);
        menuSurvey = findViewById(R.id.menuSurvey);

        open(R.id.menuLibrary, LibraryActivity.class);
        open(R.id.menuDirectory, DirectoryActivity.class);
        open(R.id.menuChat, ChatActivity.class);
        open(R.id.menuHealth, HealthActivity.class);
        open(R.id.menuGame, GameActivity.class);
        open(R.id.menuSurvey, SurveyActivity.class);
        open(R.id.menuProfile, ProfileActivity.class);
        open(R.id.menuMyData, MyDataActivity.class);
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
    }

    private void open(int buttonId, Class<?> screen) {
        findViewById(buttonId).setOnClickListener(v -> startActivity(new Intent(this, screen)));
    }

    /** À chaque retour sur l'accueil : le profil ou les consentements ont pu changer. */
    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
        loadConsents();
    }

    private void loadProfile() {
        ApiClient.get().me().enqueue(new ApiCallback<ApiModels.UserProfile>(this) {
            @Override
            public void onSuccess(ApiModels.UserProfile p) {
                String language = Languages.displayName(p.preferredLanguage,
                        getResources().getStringArray(R.array.languages_display));
                greeting.setText(getString(R.string.home_profile, Governorates.nameOf(p.governorate),
                        p.ageBand, language));
                Languages.apply(p.preferredLanguage);
            }

            @Override
            public void onError(String code, String message) {
                greeting.setText(message);
            }
        });
    }

    /** « Mon espace santé » (M3) et « Enquête » (M9) n'apparaissent que si leur consentement est actif. */
    private void loadConsents() {
        ApiClient.get().myConsents().enqueue(new ApiCallback<List<ApiModels.ConsentView>>(this) {
            @Override
            public void onSuccess(List<ApiModels.ConsentView> consents) {
                menuHealth.setVisibility(isGiven(consents, "Health data") ? View.VISIBLE : View.GONE);
                menuSurvey.setVisibility(isGiven(consents, "Survey") ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String code, String message) {
                // Dans le doute on masque. L'erreur réseau est déjà affichée par loadProfile().
                menuHealth.setVisibility(View.GONE);
                menuSurvey.setVisibility(View.GONE);
            }
        });
    }

    /** Liste triée par date : la dernière ligne d'une finalité est la décision en vigueur. */
    private static boolean isGiven(List<ApiModels.ConsentView> consents, String purpose) {
        boolean given = false;
        for (ApiModels.ConsentView c : consents) {
            if (purpose.equals(c.purpose)) {
                given = "Given".equals(c.status);
            }
        }
        return given;
    }

    private void logout() {
        TokenStore.clear();
        Intent i = new Intent(this, WelcomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}
