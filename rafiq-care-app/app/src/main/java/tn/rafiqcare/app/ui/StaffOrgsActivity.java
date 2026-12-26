package tn.rafiqcare.app.ui;

import android.content.Intent;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.StaffClient;

/** B4 : annuaire. Le premier filtre peut montrer seulement les services à revérifier (plus de 12 mois). */
public class StaffOrgsActivity extends StaffListScreen {

    private static final String TO_CHECK = "to_check";

    @Override
    protected void setUp() {
        header(R.string.directory_title, R.string.staff_orgs_note);
        filter(0, R.string.label_governorate, R.string.all_governorates,
                Forms.withFirst(TO_CHECK, Governorates.CODES),
                Forms.withFirst(getString(R.string.staff_to_check), Governorates.NAMES), null);
        filter(1, R.string.label_service, R.string.all_services, Choices.SERVICE_TYPES,
                getResources().getStringArray(R.array.service_types_display), null);
        extraButton(getString(R.string.staff_new_org),
                () -> startActivity(new Intent(this, StaffOrgEditActivity.class)));
    }

    @Override
    protected void load() {
        String service = filterValue(1);
        if (TO_CHECK.equals(filterValue(0))) {
            load(StaffClient.get().organisationAlerts(), alerts -> {
                List<ApiModels.Organisation> items = new ArrayList<>();
                for (ApiModels.Organisation o : alerts.items) {
                    if (service == null || service.equals(o.serviceType)) {
                        items.add(o);
                    }
                }
                show(items, this::row);
            });
        } else {
            showAll(StaffClient.get().organisations(filterValue(0), service), this::row);
        }
    }

    private CardAdapter.Row row(ApiModels.Organisation o) {
        return new CardAdapter.Row(o.orgName,
                o.orgId + " · " + Labels.serviceType(this, o.serviceType) + " · "
                        + Governorates.nameOf(o.governorate) + "\n"
                        + getString(R.string.staff_verified_on, ApiDates.display(this, o.verifiedDate)),
                v -> startActivity(new Intent(this, StaffOrgDetailActivity.class)
                        .putExtra(StaffOrgDetailActivity.EXTRA_JSON, new Gson().toJson(o))));
    }
}
