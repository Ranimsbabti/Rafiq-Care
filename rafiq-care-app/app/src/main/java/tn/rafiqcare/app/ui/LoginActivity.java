package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.TokenStore;

/** M1 : connexion par code à 6 chiffres (SMS simulé : en développement le code est affiché). */
public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_PHONE = "phone";

    private EditText phone;
    private EditText code;
    private Button btnGetCode;
    private Button btnVerify;
    private TextView devHint;
    private View codeSection;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        phone = findViewById(R.id.inputPhone);
        code = findViewById(R.id.inputCode);
        btnGetCode = findViewById(R.id.btnGetCode);
        btnVerify = findViewById(R.id.btnVerify);
        devHint = findViewById(R.id.textDevHint);
        codeSection = findViewById(R.id.codeSection);
        progress = findViewById(R.id.progress);

        String prefill = getIntent().getStringExtra(EXTRA_PHONE);
        if (prefill != null) {
            phone.setText(prefill);
        }
        btnGetCode.setOnClickListener(v -> requestCode());
        btnVerify.setOnClickListener(v -> verify());
    }

    private void requestCode() {
        String p = phone.getText().toString().trim();
        if (p.length() < 8) {
            Toast.makeText(this, R.string.error_fill, Toast.LENGTH_LONG).show();
            return;
        }
        setLoading(true);
        ApiClient.get().requestCode(new ApiModels.CodeRequest(p)).enqueue(new ApiCallback<ApiModels.CodeResponse>(this) {
            @Override
            public void onSuccess(ApiModels.CodeResponse body) {
                setLoading(false);
                codeSection.setVisibility(View.VISIBLE);
                if (body.devCode != null) {
                    // Mode développement uniquement : l'API renvoie le code pour éviter un vrai SMS.
                    devHint.setText(getString(R.string.dev_code_hint, body.devCode));
                    devHint.setVisibility(View.VISIBLE);
                    code.setText(body.devCode);
                } else {
                    devHint.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String errCode, String message) {
                setLoading(false);
                super.onError(errCode, message);
            }
        });
    }

    private void verify() {
        String p = phone.getText().toString().trim();
        String c = code.getText().toString().trim();
        if (c.length() != 6) {
            Toast.makeText(this, R.string.error_code_length, Toast.LENGTH_LONG).show();
            return;
        }
        setLoading(true);
        ApiClient.get().verifyCode(new ApiModels.VerifyRequest(p, c)).enqueue(new ApiCallback<ApiModels.TokenResponse>(this) {
            @Override
            public void onSuccess(ApiModels.TokenResponse body) {
                setLoading(false);
                TokenStore.save(body.accessToken);
                Intent i = new Intent(LoginActivity.this, HomeActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            }

            @Override
            public void onError(String errCode, String message) {
                setLoading(false);
                super.onError(errCode, message);
            }
        });
    }

    private void setLoading(boolean loading) {
        btnGetCode.setEnabled(!loading);
        btnVerify.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
