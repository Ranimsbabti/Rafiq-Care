package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;

import com.google.gson.Gson;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.Languages;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B4 : ajouter ou modifier un service. */
public class StaffOrgEditActivity extends StaffScreen {

    /** Service à modifier ; absent = nouveau service. */
    static final String EXTRA_JSON = "organisation";
    private static final String STATE_LANGUAGES = "languages";

    private final String[] services = Forms.withFirst(null, Choices.SERVICE_TYPES);
    private final String[] governorates = Forms.withFirst(null, Governorates.CODES);
    private final String[] costs = Forms.withFirst(null, Choices.COSTS);
    private final String[] verifications = Forms.withFirst(null, StaffChoices.VERIFICATIONS);
    private ApiModels.Organisation org;
    private EditText name;
    private EditText phone;
    private EditText address;
    private Spinner service;
    private Spinner governorate;
    private Spinner cost;
    private Spinner verification;
    private CheckboxGroup languages;
    private Button save;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_org_edit);
        name = findViewById(R.id.inputName);
        phone = findViewById(R.id.inputPhone);
        address = findViewById(R.id.inputAddress);
        service = findViewById(R.id.spinnerService);
        governorate = findViewById(R.id.spinnerGovernorate);
        cost = findViewById(R.id.spinnerCost);
        verification = findViewById(R.id.spinnerVerification);
        save = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);
        languages = new CheckboxGroup(findViewById(R.id.groupLanguages), Languages.VALUES,
                getResources().getStringArray(R.array.languages_display), null);

        org = new Gson().fromJson(getIntent().getStringExtra(EXTRA_JSON), ApiModels.Organisation.class);
        setText(R.id.textTitle, getString(org == null ? R.string.staff_new_org : R.string.staff_edit_org));
        // Un nouveau service vient d'être vérifié ; ensuite, la vérification a son propre bouton.
        findViewById(R.id.sectionVerification).setVisibility(org == null ? View.VISIBLE : View.GONE);
        String choose = getString(R.string.staff_choose);
        Forms.fill(service, Forms.withFirst(choose, getResources().getStringArray(R.array.service_types_display)));
        Forms.fill(governorate, Forms.withFirst(choose, Governorates.NAMES));
        Forms.fill(cost, Forms.withFirst(getString(R.string.not_available),
                getResources().getStringArray(R.array.costs_display)));
        Forms.fill(verification, Forms.withFirst(choose,
                getResources().getStringArray(R.array.staff_verifications_display)));

        if (savedInstanceState != null) {
            languages.setSelected(savedInstanceState.getStringArrayList(STATE_LANGUAGES));
        } else if (org != null) {
            name.setText(org.orgName);
            phone.setText(org.contactPhone);
            address.setText(org.address);
            Forms.select(service, services, org.serviceType);
            Forms.select(governorate, governorates, org.governorate);
            Forms.select(cost, costs, org.cost);
            languages.setSelected(org.languages);
        }
        save.setOnClickListener(v -> save());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_LANGUAGES, languages.getSelected());
    }

    private void save() {
        StaffModels.OrgRequest r = new StaffModels.OrgRequest();
        r.orgName = orNull(name);
        r.contactPhone = orNull(phone);
        r.address = orNull(address);
        r.serviceType = Forms.selected(service, services);
        r.governorate = Forms.selected(governorate, governorates);
        r.cost = Forms.selected(cost, costs);
        r.languages = languages.getSelected();
        r.verificationMethod = org == null ? Forms.selected(verification, verifications) : null;
        if (r.orgName == null || r.serviceType == null || r.governorate == null || r.languages.isEmpty()
                || (org == null && r.verificationMethod == null)) {
            toast(R.string.staff_org_missing);
            return;
        }
        call(org == null ? StaffClient.get().createOrganisation(r)
                : StaffClient.get().updateOrganisation(org.orgId, r), saved -> {
            toast(R.string.saved);
            startActivity(new Intent(this, StaffOrgDetailActivity.class)
                    .putExtra(StaffOrgDetailActivity.EXTRA_JSON, new Gson().toJson(saved))
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
        });
    }

    @Override
    protected void loading(boolean loading) {
        save.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
