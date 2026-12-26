package tn.rafiqcare.app.ui;

import android.content.Intent;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B2 : fiches médicales, tous statuts confondus. */
public class StaffSheetsActivity extends StaffListScreen {

    @Override
    protected void setUp() {
        header(R.string.staff_sheets, R.string.staff_sheets_note);
        // Le relecteur arrive sur ce qu'il a à faire : les brouillons.
        filter(0, R.string.staff_status, R.string.staff_all, StaffChoices.SHEET_STATUSES,
                getResources().getStringArray(R.array.staff_sheet_statuses_display),
                StaffClient.can(StaffClient.CLINICAL_REVIEWER) ? "Draft" : null);
        if (StaffClient.can(StaffClient.CONTENT_TEAM)) {
            extraButton(getString(R.string.staff_new_sheet),
                    () -> startActivity(new Intent(this, StaffSheetEditActivity.class)));
        }
    }

    @Override
    protected void load() {
        showAll(StaffClient.get().sheets(filterValue(0)), this::row);
    }

    private CardAdapter.Row row(StaffModels.Sheet s) {
        return new CardAdapter.Row(s.title,
                s.contentId + " · " + s.version + " · " + Labels.language(this, s.language) + "\n"
                        + Labels.topic(this, s.topic) + " · "
                        + label(R.array.staff_sheet_statuses_display, StaffChoices.SHEET_STATUSES, s.status),
                v -> startActivity(new Intent(this, StaffSheetDetailActivity.class)
                        .putExtra(StaffDetailScreen.EXTRA_ID, s.contentId)));
    }
}
