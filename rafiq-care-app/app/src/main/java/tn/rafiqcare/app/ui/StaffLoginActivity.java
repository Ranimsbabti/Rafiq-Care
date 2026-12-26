package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B1 : connexion de l'équipe, par identifiant et mot de passe. */
public class StaffLoginActivity extends StaffScreen {

    private EditText login;
    private EditText password;
    private Button submit;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_login);
        login = findViewById(R.id.inputLogin);
        password = findViewById(R.id.inputPassword);
        submit = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);
        submit.setOnClickListener(v -> submit());
        findViewById(R.id.btnBack).setOnClickListener(v -> {
            startActivity(new Intent(this, WelcomeActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        });
    }

    /** Seul écran de l'équipe ouvert sans connexion : on remplace la vérification commune. */
    @Override
    protected void onReady() {
        toHome();
    }

    @Override
    protected boolean needsSession() {
        return false;
    }

    private void toHome() {
        startActivity(new Intent(this, StaffHomeActivity.class));
        finish();
    }

    private void submit() {
        StaffModels.LoginRequest r = new StaffModels.LoginRequest();
        r.login = login.getText().toString().trim();
        r.password = password.getText().toString();
        if (r.login.isEmpty() || r.password.isEmpty()) {
            toast(R.string.staff_login_missing);
            return;
        }
        call(StaffClient.get().login(r), session -> {
            password.setText("");
            StaffClient.open(session);
            toHome();
        });
    }

    @Override
    protected void loading(boolean loading) {
        submit.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
