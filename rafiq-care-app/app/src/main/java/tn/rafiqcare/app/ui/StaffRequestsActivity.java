package tn.rafiqcare.app.ui;

import android.content.Intent;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B5 : demandes des utilisatrices (accès, correction, suppression, retrait) et incidents. */
public class StaffRequestsActivity extends StaffListScreen {

    @Override
    protected void setUp() {
        header(R.string.staff_requests, R.string.staff_requests_note);
        filter(0, R.string.staff_status, R.string.staff_all, StaffChoices.REQUEST_STATUSES,
                getResources().getStringArray(R.array.staff_request_statuses_display), "Open");
        filter(1, R.string.staff_type, R.string.staff_all, StaffChoices.REQUEST_TYPES,
                getResources().getStringArray(R.array.staff_request_types_display), null);
    }

    @Override
    protected void load() {
        showAll(StaffClient.get().requests(filterValue(0), filterValue(1)), this::row);
    }

    private CardAdapter.Row row(StaffModels.UserRequest r) {
        return new CardAdapter.Row(label(R.array.staff_request_types_display, StaffChoices.REQUEST_TYPES, r.recordType),
                r.requestId + " · " + ApiDates.display(this, r.receivedAt) + "\n"
                        + label(R.array.staff_request_statuses_display, StaffChoices.REQUEST_STATUSES, r.status) + " · "
                        + (r.handledBy == null ? getString(R.string.staff_unassigned) : r.handledBy),
                v -> startActivity(new Intent(this, StaffRequestDetailActivity.class)
                        .putExtra(StaffDetailScreen.EXTRA_ID, r.requestId)));
    }
}
