package tn.rafiqcare.app;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.data.TokenStore;
import tn.rafiqcare.app.ui.HomeActivity;
import tn.rafiqcare.app.ui.WelcomeActivity;

/** Point d'entrée : aiguille vers l'accueil si un jeton existe, sinon vers l'écran de bienvenue. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Class<?> next = TokenStore.hasToken() ? HomeActivity.class : WelcomeActivity.class;
        startActivity(new Intent(this, next));
        finish();
    }
}
