package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.widget.Button;
import android.widget.Spinner;

import com.google.gson.Gson;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B4 : un service. L'équipe l'appelle, puis enregistre la vérification du jour. */
public class StaffOrgDetailActivity extends StaffDetailScreen {

    static final String EXTRA_JSON = "organisation";

    @Override
    protected void load() {
        show(new Gson().fromJson(getIntent().getStringExtra(EXTRA_JSON), ApiModels.Organisation.class));
    }

    private void show(ApiModels.Organisation o) {
        begin(o.orgName);
        fact(R.string.staff_code, o.orgId);
        fact(R.string.label_service, Labels.serviceType(this, o.serviceType));
        fact(R.string.label_governorate, Governorates.nameOf(o.governorate));
        fact(R.string.label_phone, Dialer.hasNumber(o.contactPhone) ? Dialer.display(o.contactPhone) : null);
        fact(R.string.label_address, o.address);
        fact(R.string.label_cost, Labels.cost(this, o.cost));
        StringBuilder languages = new StringBuilder();
        for (String l : o.languages) {
            if (languages.length() > 0) languages.append(" · ");
            languages.append(Labels.language(this, l));
        }
        fact(R.string.label_languages, languages.toString());
        fact(R.string.label_verified, ApiDates.display(this, o.verifiedDate));
        fact(R.string.staff_verification,
                label(R.array.staff_verifications_display, StaffChoices.VERIFICATIONS, o.verificationMethod));

        if (Dialer.hasNumber(o.contactPhone)) {
            Button call = button(R.string.btn_call, () -> Dialer.dial(this, o.contactPhone));
            call.setAllCaps(false);
        }
        button(R.string.staff_edit, () -> startActivity(new Intent(this, StaffOrgEditActivity.class)
                .putExtra(StaffOrgEditActivity.EXTRA_JSON, new Gson().toJson(o))));
        Spinner method = choice(R.string.staff_verification, R.string.staff_choose,
                getResources().getStringArray(R.array.staff_verifications_display));
        button(R.string.staff_verify_today, () -> {
            StaffModels.VerifyRequest r = new StaffModels.VerifyRequest();
            r.verificationMethod = Forms.selected(method, Forms.withFirst(null, StaffChoices.VERIFICATIONS));
            if (r.verificationMethod == null) {
                toast(R.string.staff_choose_verification);
                return;
            }
            call(StaffClient.get().verifyOrganisation(o.orgId, r), saved -> {
                toast(R.string.saved);
                show(saved);
            });
        });
    }
}
