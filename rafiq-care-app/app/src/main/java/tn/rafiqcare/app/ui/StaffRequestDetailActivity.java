package tn.rafiqcare.app.ui;

import android.widget.EditText;
import android.widget.Spinner;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B5 : prendre une demande en charge, effacer le compte si c'est une suppression, puis clôturer. */
public class StaffRequestDetailActivity extends StaffDetailScreen {

    @Override
    protected void load() {
        call(StaffClient.get().request(id()), this::show, this::loadFailed);
    }

    private void show(StaffModels.UserRequest r) {
        boolean incident = "Incident / breach".equals(r.recordType);
        begin(label(R.array.staff_request_types_display, StaffChoices.REQUEST_TYPES, r.recordType));
        fact(R.string.staff_code, r.requestId);
        fact(R.string.staff_status, label(R.array.staff_request_statuses_display, StaffChoices.REQUEST_STATUSES, r.status));
        fact(R.string.staff_user, r.userPid == null ? getString(R.string.staff_no_account) : r.userPid);
        fact(R.string.staff_received_at, ApiDates.display(this, r.receivedAt));
        fact(R.string.staff_handled_by, r.handledBy == null ? getString(R.string.staff_unassigned) : r.handledBy);
        if (r.closedAt != null) {
            fact(R.string.staff_closed_at, ApiDates.display(this, r.closedAt));
            fact(R.string.staff_outcome, r.outcome);
            if (incident) {
                fact(R.string.staff_inpdp, getString(r.inpdpNotified ? R.string.yes : R.string.no));
            }
            return;
        }

        if (r.handledBy == null) {
            button(R.string.staff_take, () -> call(StaffClient.get().assignRequest(r.requestId), this::saved));
        } else if (!r.handledBy.equals(StaffClient.staffId()) && !StaffClient.isAdmin()) {
            note(getString(R.string.staff_assigned_to, r.handledBy));
            return;
        }
        if ("Deletion request".equals(r.recordType) && r.userPid != null) {
            if (r.handledBy == null) {
                note(R.string.staff_erase_take_first);
            } else {
                note(R.string.staff_erase_note);
                button(R.string.staff_erase, () -> confirm(R.string.staff_erase_confirm, R.string.staff_erase,
                        () -> call(StaffClient.get().eraseAccount(r.requestId), this::saved)));
            }
            note(R.string.staff_close_without_erase);
        }
        closeActions(r, incident);
    }

    private void closeActions(StaffModels.UserRequest r, boolean incident) {
        EditText outcome = input(R.string.staff_outcome, "", true);
        Spinner inpdp = incident ? choice(R.string.staff_inpdp, R.string.staff_choose,
                new String[]{getString(R.string.yes), getString(R.string.no)}) : null;
        button(R.string.staff_close_request, () -> {
            StaffModels.CloseRequest c = new StaffModels.CloseRequest();
            c.outcome = orNull(outcome);
            if (c.outcome == null) {
                outcome.setError(getString(R.string.staff_required));
                return;
            }
            if (inpdp != null) {
                if (inpdp.getSelectedItemPosition() == 0) {
                    toast(R.string.staff_choose_inpdp);
                    return;
                }
                c.inpdpNotified = inpdp.getSelectedItemPosition() == 1;
            }
            call(StaffClient.get().closeRequest(r.requestId, c), this::saved);
        });
    }

    private void saved(StaffModels.UserRequest r) {
        toast(R.string.saved);
        show(r);
    }
}
