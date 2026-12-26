package tn.rafiqcare.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.BidiFormatter;
import android.text.TextDirectionHeuristics;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;

/** M6 : fiche d'un service. Elle est reçue de la liste, donc lisible aussi hors ligne. */
public class OrganisationActivity extends AppCompatActivity {

    public static final String EXTRA_JSON = "organisation";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_organisation);
        ApiModels.Organisation o = new Gson().fromJson(getIntent().getStringExtra(EXTRA_JSON),
                ApiModels.Organisation.class);

        text(R.id.textTitle, o.orgName);
        text(R.id.textSubtitle, Labels.serviceType(this, o.serviceType) + " · "
                + Governorates.nameOf(o.governorate));
        text(R.id.textAddress, orNotAvailable(o.address));
        text(R.id.textLanguages, languages(o));
        text(R.id.textCost, Labels.cost(this, o.cost));
        text(R.id.textVerified, ApiDates.display(this, o.verifiedDate));

        Button call = findViewById(R.id.btnCall);
        TextView phone = findViewById(R.id.textPhone);
        if (o.contactPhone == null || o.contactPhone.trim().isEmpty()) {
            call.setVisibility(View.GONE);
            phone.setText(R.string.not_available);
        } else {
            // Un numéro se lit toujours de gauche à droite, même quand l'interface est en arabe.
            phone.setText(BidiFormatter.getInstance().unicodeWrap(o.contactPhone, TextDirectionHeuristics.LTR));
            call.setOnClickListener(v -> dial(o.contactPhone));
        }
    }

    private String languages(ApiModels.Organisation o) {
        StringBuilder sb = new StringBuilder();
        if (o.languages != null) {
            for (String l : o.languages) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append(Labels.language(this, l));
            }
        }
        return orNotAvailable(sb.toString());
    }

    /** Ouvre le clavier d'appel avec le numéro : c'est l'utilisatrice qui lance l'appel. Aucune permission. */
    private void dial(String number) {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.error_no_phone_app, Toast.LENGTH_LONG).show();
        }
    }

    private String orNotAvailable(String s) {
        return s == null || s.trim().isEmpty() ? getString(R.string.not_available) : s;
    }

    private void text(int id, String value) {
        TextView view = findViewById(id);
        view.setText(value);
    }
}
