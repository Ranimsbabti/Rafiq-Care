package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;

import static tn.rafiqcare.app.data.StaffClient.CLINICAL_REVIEWER;
import static tn.rafiqcare.app.data.StaffClient.CONTENT_TEAM;
import static tn.rafiqcare.app.data.StaffClient.DATA_STEWARD;
import static tn.rafiqcare.app.data.StaffClient.SAFETY_REVIEWER;

/** Accueil de l'équipe : chaque rôle ne voit que ses rubriques. */
public class StaffHomeActivity extends StaffScreen {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_home);
        open(R.id.btnSafety, StaffSafetyActivity.class);
        open(R.id.btnRequests, StaffRequestsActivity.class);
        open(R.id.btnSheets, StaffSheetsActivity.class);
        open(R.id.btnOrganisations, StaffOrgsActivity.class);
        open(R.id.btnLog, StaffLogActivity.class);
        open(R.id.btnDashboard, StaffDashboardActivity.class);
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            StaffClient.close();
            toLogin();
        });
    }

    private void open(int button, Class<?> screen) {
        findViewById(button).setOnClickListener(v -> startActivity(new Intent(this, screen)));
    }

    @Override
    protected void onReady() {
        setText(R.id.textWho, getString(R.string.staff_who, StaffClient.staffId(),
                label(R.array.staff_roles_display, StaffChoices.ROLES, StaffClient.role())));
        show(R.id.btnSafety, StaffClient.can(SAFETY_REVIEWER));
        show(R.id.btnRequests, StaffClient.can(DATA_STEWARD));
        show(R.id.btnSheets, StaffClient.can(CONTENT_TEAM, CLINICAL_REVIEWER));
        show(R.id.btnOrganisations, StaffClient.can(CONTENT_TEAM, DATA_STEWARD));
        show(R.id.btnLog, StaffClient.can(DATA_STEWARD));
    }

    private void show(int button, boolean visible) {
        findViewById(button).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void loading(boolean loading) {
        // aucun appel à l'API sur cet écran
    }
}
