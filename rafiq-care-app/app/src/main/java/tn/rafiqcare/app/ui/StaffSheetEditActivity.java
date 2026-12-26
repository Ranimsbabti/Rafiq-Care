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
import tn.rafiqcare.app.data.Choices;
import tn.rafiqcare.app.data.Languages;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B2 : écrire ou modifier une fiche. Modifier une fiche approuvée crée une nouvelle version. */
public class StaffSheetEditActivity extends StaffScreen {

    /** Fiche à modifier ; absent = nouvelle fiche. */
    static final String EXTRA_JSON = "sheet";

    private StaffModels.Sheet sheet;
    private String[] topics;
    private final String[] sources = Forms.withFirst(null, StaffChoices.SOURCE_TYPES);
    private final String[] evidences = Forms.withFirst(null, Choices.EVIDENCE_LEVELS);
    private final String[] applicabilities = Forms.withFirst(null, StaffChoices.APPLICABILITY);
    private EditText title;
    private EditText content;
    private EditText reference;
    private Spinner topic;
    private Spinner language;
    private Spinner source;
    private Spinner evidence;
    private Spinner applicability;
    private Button save;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_sheet_edit);
        title = findViewById(R.id.inputTitle);
        content = findViewById(R.id.inputContent);
        reference = findViewById(R.id.inputReference);
        topic = findViewById(R.id.spinnerTopic);
        language = findViewById(R.id.spinnerLanguage);
        source = findViewById(R.id.spinnerSource);
        evidence = findViewById(R.id.spinnerEvidence);
        applicability = findViewById(R.id.spinnerApplicability);
        save = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);

        sheet = new Gson().fromJson(getIntent().getStringExtra(EXTRA_JSON), StaffModels.Sheet.class);
        setText(R.id.textTitle, getString(sheet == null ? R.string.staff_new_sheet : R.string.staff_edit_sheet));
        findViewById(R.id.textNewVersion).setVisibility(
                sheet != null && "Clinically approved".equals(sheet.status) ? View.VISIBLE : View.GONE);

        String[] known = Choices.KB_TOPICS;
        if (sheet != null && Choices.indexOf(known, sheet.topic) < 0) {
            known = Forms.withFirst(sheet.topic, known); // garde un sujet absent de notre liste
        }
        topics = Forms.withFirst(null, known);
        String[] topicLabels = new String[topics.length];
        topicLabels[0] = getString(R.string.staff_choose);
        for (int i = 1; i < topics.length; i++) {
            topicLabels[i] = Labels.topic(this, topics[i]);
        }
        Forms.fill(topic, topicLabels);
        Forms.fill(language, getResources().getStringArray(R.array.languages_display));
        Forms.fill(source, Forms.withFirst(getString(R.string.staff_choose),
                getResources().getStringArray(R.array.staff_source_types_display)));
        Forms.fill(evidence, Forms.withFirst(getString(R.string.not_available),
                getResources().getStringArray(R.array.evidence_levels_display)));
        Forms.fill(applicability, Forms.withFirst(getString(R.string.not_available),
                getResources().getStringArray(R.array.staff_applicability_display)));

        if (savedInstanceState == null) { // après une rotation, Android restaure la saisie lui-même
            Forms.select(language, Languages.VALUES, sheet == null ? "French" : sheet.language);
            if (sheet != null) {
                title.setText(sheet.title);
                content.setText(sheet.contentText);
                reference.setText(sheet.sourceReference);
                Forms.select(topic, topics, sheet.topic);
                Forms.select(source, sources, sheet.sourceType);
                Forms.select(evidence, evidences, sheet.evidenceLevel);
                Forms.select(applicability, applicabilities, sheet.localApplicability);
            }
        }
        save.setOnClickListener(v -> save());
    }

    private void save() {
        StaffModels.SheetDraft d = new StaffModels.SheetDraft();
        d.title = orNull(title);
        d.contentText = orNull(content);
        d.sourceReference = orNull(reference);
        d.topic = Forms.selected(topic, topics);
        d.language = Forms.selected(language, Languages.VALUES);
        d.sourceType = Forms.selected(source, sources);
        d.evidenceLevel = Forms.selected(evidence, evidences);
        d.localApplicability = Forms.selected(applicability, applicabilities);
        if (d.title == null || d.contentText == null || d.sourceReference == null || d.topic == null
                || d.sourceType == null) {
            toast(R.string.staff_sheet_missing);
            return;
        }
        call(sheet == null ? StaffClient.get().createSheet(d) : StaffClient.get().updateSheet(sheet.contentId, d),
                saved -> {
                    toast(R.string.saved);
                    // Peut être une nouvelle fiche : on ouvre celle que l'API a rendue.
                    startActivity(new Intent(this, StaffSheetDetailActivity.class)
                            .putExtra(StaffDetailScreen.EXTRA_ID, saved.contentId)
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
