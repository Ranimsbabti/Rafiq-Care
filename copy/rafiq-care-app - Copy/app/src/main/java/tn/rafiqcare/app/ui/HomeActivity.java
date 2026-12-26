package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.LocaleHelper;
import tn.rafiqcare.app.data.TokenStore;

/** Accueil : menu des modules (les modules sont branchés un par un). */
public class HomeActivity extends AppCompatActivity {

    private TextView greeting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        greeting = findViewById(R.id.textGreeting);

        open(R.id.menuProfile, ProfileActivity.class);
        open(R.id.menuHealth, HealthHomeActivity.class);
        open(R.id.menuChat, ChatActivity.class);

        int[] soonButtons = {R.id.menuLibrary, R.id.menuDirectory,
                R.id.menuGame, R.id.menuSurvey, R.id.menuMyData};
        for (int id : soonButtons) {
            findViewById(id).setOnClickListener(v ->
                    Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show());
        }
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        ApiClient.get().me().enqueue(new ApiCallback<ApiModels.UserProfile>(this) {
            @Override
            public void onSuccess(ApiModels.UserProfile p) {
                greeting.setText(getString(R.string.home_profile, Governorates.nameOf(p.governorate),
                        p.ageBand, p.preferredLanguage));
                LocaleHelper.apply(p.preferredLanguage);
            }

            @Override
            public void onError(String code, String message) {
                greeting.setText(message);
            }
        });
    }

    private void open(int buttonId, Class<?> target) {
        findViewById(buttonId).setOnClickListener(v -> startActivity(new Intent(this, target)));
    }

    private void logout() {
        TokenStore.clear();
        Intent i = new Intent(this, WelcomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}
