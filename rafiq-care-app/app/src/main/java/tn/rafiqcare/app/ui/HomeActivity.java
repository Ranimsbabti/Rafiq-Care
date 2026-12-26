package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.Languages;
import tn.rafiqcare.app.data.TokenStore;

/** Accueil : menu des modules (les modules sont branchés un par un). */
public class HomeActivity extends AppCompatActivity {

    private TextView greeting;
    private View menuHealth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        greeting = findViewById(R.id.textGreeting);
        menuHealth = findViewById(R.id.menuHealth);

        int[] soonButtons = {R.id.menuGame, R.id.menuSurvey};
        for (int id : soonButtons) {
            findViewById(id).setOnClickListener(v ->
                    Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show());
        }
        open(R.id.menuLibrary, LibraryActivity.class);
        open(R.id.menuDirectory, DirectoryActivity.class);
        open(R.id.menuChat, ChatActivity.class);
        open(R.id.menuHealth, HealthActivity.class);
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
        loadHealthConsent();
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

    /** M3 : « Mon espace santé » n'apparaît que si le consentement santé est actif. */
    private void loadHealthConsent() {
        ApiClient.get().myConsents().enqueue(new ApiCallback<List<ApiModels.ConsentView>>(this) {
            @Override
            public void onSuccess(List<ApiModels.ConsentView> consents) {
                boolean active = false;
                // Liste triée par date : la dernière ligne « Health data » est la décision en vigueur.
                for (ApiModels.ConsentView c : consents) {
                    if ("Health data".equals(c.purpose)) {
                        active = "Given".equals(c.status);
                    }
                }
                menuHealth.setVisibility(active ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String code, String message) {
                // Dans le doute on masque. L'erreur réseau est déjà affichée par loadProfile().
                menuHealth.setVisibility(View.GONE);
            }
        });
    }

    private void logout() {
        TokenStore.clear();
        Intent i = new Intent(this, WelcomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}
