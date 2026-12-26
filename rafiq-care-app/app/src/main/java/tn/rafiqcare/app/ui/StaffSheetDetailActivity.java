package tn.rafiqcare.app.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.widget.Button;

import com.google.gson.Gson;

import java.util.Calendar;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B2 : l'équipe contenu modifie ; le relecteur clinique approuve ou retire. */
public class StaffSheetDetailActivity extends StaffDetailScreen {

    /** null = 12 mois, calculés par l'API. */
    private String expiryDate;

    @Override
    protected void load() {
        call(StaffClient.get().sheet(id()), this::show, this::loadFailed);
    }

    private void show(StaffModels.Sheet s) {
        begin(s.title);
        body(s.contentText);
        if (s.fictional) {
            fact(R.string.staff_warning, getString(R.string.kb_fictional));
        }
        fact(R.string.staff_code, s.contentId + " · " + s.version);
        fact(R.string.staff_status, label(R.array.staff_sheet_statuses_display, StaffChoices.SHEET_STATUSES, s.status));
        fact(R.string.label_topic, Labels.topic(this, s.topic));
        fact(R.string.label_sheet_language, Labels.language(this, s.language));
        fact(R.string.staff_source_type, label(R.array.staff_source_types_display, StaffChoices.SOURCE_TYPES, s.sourceType));
        fact(R.string.staff_source_reference, s.sourceReference);
        fact(R.string.staff_evidence, Labels.evidence(this, s.evidenceLevel));
        fact(R.string.staff_applicability,
                label(R.array.staff_applicability_display, StaffChoices.APPLICABILITY, s.localApplicability));
        fact(R.string.staff_reviewer, s.clinicalReviewer);
        fact(R.string.staff_review_date, ApiDates.display(this, s.reviewDate));
        fact(R.string.staff_expiry_date, ApiDates.display(this, s.expiryDate));
        if (s.supersededBy != null) {
            fact(R.string.staff_superseded_by, s.supersededBy);
        }

        if ("Retired".equals(s.status)) {
            return; // une fiche retirée ne change plus
        }
        boolean draft = "Draft".equals(s.status);
        if (StaffClient.can(StaffClient.CONTENT_TEAM)) {
            button(draft ? R.string.staff_edit_draft : R.string.staff_new_version, () -> startActivity(
                    new Intent(this, StaffSheetEditActivity.class)
                            .putExtra(StaffSheetEditActivity.EXTRA_JSON, new Gson().toJson(s))));
        }
        if (StaffClient.can(StaffClient.CLINICAL_REVIEWER)) {
            if (draft) {
                approveActions(s);
            }
            button(R.string.staff_retire, () -> confirm(R.string.staff_retire_confirm, R.string.staff_retire,
                    () -> call(StaffClient.get().retireSheet(s.contentId), this::saved)));
        }
    }

    private void approveActions(StaffModels.Sheet s) {
        expiryDate = null;
        Button date = button(R.string.staff_expiry_default, () -> {});
        date.setOnClickListener(v -> pickDate(date));
        button(R.string.staff_approve, () -> {
            StaffModels.ApproveRequest r = new StaffModels.ApproveRequest();
            r.expiryDate = expiryDate;
            call(StaffClient.get().approveSheet(s.contentId, r), this::saved);
        });
    }

    private void pickDate(Button button) {
        Calendar tomorrow = ApiDates.toCalendar(ApiDates.todayUtc());
        tomorrow.add(Calendar.DAY_OF_MONTH, 1);
        Calendar shown = expiryDate != null ? ApiDates.toCalendar(expiryDate) : ApiDates.toCalendar(ApiDates.todayUtc());
        if (expiryDate == null) {
            shown.add(Calendar.YEAR, 1);
        }
        DatePickerDialog dialog = new DatePickerDialog(this, (picker, year, month, day) -> {
            expiryDate = ApiDates.of(year, month, day);
            button.setText(getString(R.string.staff_expiry_chosen, ApiDates.display(this, expiryDate)));
        }, shown.get(Calendar.YEAR), shown.get(Calendar.MONTH), shown.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(tomorrow.getTimeInMillis());
        dialog.show();
    }

    private void saved(StaffModels.Sheet s) {
        toast(R.string.saved);
        show(s);
    }
}
