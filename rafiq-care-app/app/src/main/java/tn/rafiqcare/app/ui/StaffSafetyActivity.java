package tn.rafiqcare.app.ui;

import android.content.Intent;

import java.util.Collections;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.Choices;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B3 : file de sécurité, les plus graves d'abord, puis les plus anciens. */
public class StaffSafetyActivity extends StaffListScreen {

    @Override
    protected void setUp() {
        header(R.string.staff_safety, R.string.staff_safety_note);
        filter(0, R.string.staff_status, R.string.staff_all, StaffChoices.EVENT_STATUSES,
                getResources().getStringArray(R.array.staff_event_statuses_display), "Open");
    }

    @Override
    protected void load() {
        load(StaffClient.get().safetyEvents(filterValue(0)), events -> {
            Collections.sort(events, (a, b) -> {
                int bySeverity = Choices.indexOf(StaffChoices.SEVERITIES, a.severity)
                        - Choices.indexOf(StaffChoices.SEVERITIES, b.severity);
                return bySeverity != 0 ? bySeverity : a.flaggedAt.compareTo(b.flaggedAt);
            });
            show(events, this::row);
        });
    }

    private CardAdapter.Row row(StaffModels.SafetyEvent e) {
        String title = getString(R.string.staff_severity_title,
                label(R.array.staff_severities_display, StaffChoices.SEVERITIES, e.severity),
                label(R.array.staff_triggers_display, StaffChoices.TRIGGERS, e.triggerType));
        String subtitle = ApiDates.displayDateTime(this, e.flaggedAt) + "\n"
                + label(R.array.staff_event_statuses_display, StaffChoices.EVENT_STATUSES, e.status) + " · "
                + (e.reviewerId == null ? getString(R.string.staff_unassigned) : e.reviewerId);
        return new CardAdapter.Row(title, subtitle, v -> startActivity(
                new Intent(this, StaffSafetyDetailActivity.class).putExtra(StaffDetailScreen.EXTRA_ID, e.eventId)));
    }
}
