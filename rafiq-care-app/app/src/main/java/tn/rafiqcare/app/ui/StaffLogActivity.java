package tn.rafiqcare.app.ui;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B6 : journal d'accès (qui, quoi, quand, pourquoi), en lecture seule. */
public class StaffLogActivity extends StaffListScreen {

    @Override
    protected void setUp() {
        header(R.string.staff_log, R.string.staff_log_note);
        filter(0, R.string.staff_data, R.string.staff_all, StaffChoices.LOG_TABLES,
                getResources().getStringArray(R.array.staff_log_tables_display), null);
        filter(1, R.string.staff_action, R.string.staff_all, StaffChoices.LOG_ACTIONS,
                getResources().getStringArray(R.array.staff_log_actions_display), null);
    }

    @Override
    protected void load() {
        showAll(StaffClient.get().accessLog(filterValue(0), filterValue(1)), this::row);
    }

    private CardAdapter.Row row(StaffModels.LogEntry e) {
        String ref = e.recordRef.startsWith("list") ? getString(R.string.staff_list_ref) : e.recordRef;
        return new CardAdapter.Row(
                e.staffId + " · " + label(R.array.staff_log_actions_display, StaffChoices.LOG_ACTIONS, e.action),
                ApiDates.displayDateTime(this, e.accessedAt) + "\n"
                        + label(R.array.staff_log_tables_display, StaffChoices.LOG_TABLES, e.tableName) + " · " + ref
                        + "\n" + label(R.array.staff_purposes_display, StaffChoices.PURPOSES, e.purpose), null);
    }
}
