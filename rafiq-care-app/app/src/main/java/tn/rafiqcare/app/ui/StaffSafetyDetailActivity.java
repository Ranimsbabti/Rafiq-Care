package tn.rafiqcare.app.ui;

import android.widget.EditText;
import android.widget.Spinner;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B3 : attribuer un événement, noter l'action menée, le résoudre puis le clore. */
public class StaffSafetyDetailActivity extends StaffDetailScreen {

    @Override
    protected void load() {
        call(StaffClient.get().safetyEvent(id()), this::show, this::loadFailed);
    }

    private void show(StaffModels.SafetyEvent e) {
        begin(label(R.array.staff_triggers_display, StaffChoices.TRIGGERS, e.triggerType));
        fact(R.string.staff_severity, label(R.array.staff_severities_display, StaffChoices.SEVERITIES, e.severity));
        fact(R.string.staff_status, label(R.array.staff_event_statuses_display, StaffChoices.EVENT_STATUSES, e.status));
        fact(R.string.staff_flagged_at, ApiDates.displayDateTime(this, e.flaggedAt));
        fact(R.string.staff_reviewer, e.reviewerId == null ? getString(R.string.staff_unassigned) : e.reviewerId);
        if (e.resolvedAt != null) {
            fact(R.string.staff_action_taken,
                    label(R.array.staff_actions_display, StaffChoices.ACTIONS_TAKEN, e.actionTaken));
            fact(R.string.staff_referred_to, e.orgId);
            fact(R.string.staff_referral,
                    label(R.array.staff_referrals_display, StaffChoices.REFERRALS, e.referralOutcome));
            fact(R.string.staff_resolved_at, ApiDates.displayDateTime(this, e.resolvedAt));
            fact(R.string.staff_delay, delay(e.resolutionDelaySeconds));
        }

        boolean mine = StaffClient.isAdmin() || StaffClient.staffId().equals(e.reviewerId);
        if ("Open".equals(e.status) || ("In progress".equals(e.status) && StaffClient.isAdmin())) {
            assignActions(e);
        }
        if ("In progress".equals(e.status) && mine) {
            resolveActions(e);
        } else if ("Resolved".equals(e.status) && mine) {
            button(R.string.staff_close_event, () -> update(e, status("Closed")));
        } else if (!mine && ("In progress".equals(e.status) || "Resolved".equals(e.status))) {
            note(getString(R.string.staff_assigned_to, e.reviewerId));
        }
    }

    /** Le référent prend l'événement pour lui ; l'administrateur choisit un référent. */
    private void assignActions(StaffModels.SafetyEvent e) {
        if (!StaffClient.isAdmin()) {
            button(R.string.staff_take, () -> assign(e, null));
            return;
        }
        EditText reviewer = input(R.string.staff_reviewer_code, "SR-01", false);
        button(R.string.staff_assign, () -> {
            String code = orNull(reviewer);
            if (code == null) {
                reviewer.setError(getString(R.string.staff_required));
            } else {
                assign(e, code);
            }
        });
    }

    private void assign(StaffModels.SafetyEvent e, String reviewerId) {
        StaffModels.AssignRequest r = new StaffModels.AssignRequest();
        r.reviewerId = reviewerId;
        call(StaffClient.get().assignEvent(e.eventId, r), this::saved);
    }

    private void resolveActions(StaffModels.SafetyEvent e) {
        Spinner action = choice(R.string.staff_action_taken, R.string.staff_choose,
                getResources().getStringArray(R.array.staff_actions_display));
        EditText org = input(R.string.staff_org_code, "ORG-002", false);
        Spinner referral = choice(R.string.staff_referral_optional, R.string.not_available,
                getResources().getStringArray(R.array.staff_referrals_display));
        button(R.string.staff_resolve, () -> {
            StaffModels.StatusRequest r = status("Resolved");
            r.actionTaken = Forms.selected(action, Forms.withFirst(null, StaffChoices.ACTIONS_TAKEN));
            r.orgId = orNull(org);
            r.referralOutcome = Forms.selected(referral, Forms.withFirst(null, StaffChoices.REFERRALS));
            if (r.actionTaken == null) {
                toast(R.string.staff_choose_action);
            } else {
                update(e, r);
            }
        });
    }

    private static StaffModels.StatusRequest status(String status) {
        StaffModels.StatusRequest r = new StaffModels.StatusRequest();
        r.status = status;
        return r;
    }

    private void update(StaffModels.SafetyEvent e, StaffModels.StatusRequest r) {
        call(StaffClient.get().updateEvent(e.eventId, r), this::saved);
    }

    private void saved(StaffModels.SafetyEvent e) {
        toast(R.string.saved);
        show(e);
    }

    private String delay(Long seconds) {
        if (seconds == null) {
            return null;
        }
        long hours = seconds / 3600;
        return hours >= 48 ? getString(R.string.staff_days, hours / 24)
                : getString(R.string.staff_hours_minutes, hours, seconds % 3600 / 60);
    }
}
