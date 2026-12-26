package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;

/** M3 : menu de l'espace santé. Ouvert depuis l'accueil seulement si le consentement santé est actif. */
public class HealthActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health);
        open(R.id.btnJourney, HealthProfileActivity.class);
        open(R.id.btnCheckin, CheckinActivity.class);
        open(R.id.btnHistory, CheckinHistoryActivity.class);
        open(R.id.btnFertility, FertilityActivity.class);
    }

    private void open(int buttonId, Class<?> screen) {
        findViewById(buttonId).setOnClickListener(v -> startActivity(new Intent(this, screen)));
    }
}
