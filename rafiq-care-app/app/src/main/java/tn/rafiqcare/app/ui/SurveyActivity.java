package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;

/** M9 : enquête, une réponse par vague. L'API vérifie elle aussi le consentement « enquête ». */
public class SurveyActivity extends AppCompatActivity {

    private static final String STATE_NEEDS = "needs";
    private static final String STATE_SOURCES = "sources";

    private View form;
    private TextView info;
    private CheckboxGroup needs;
    private CheckboxGroup sources;
    private RatingBar satisfaction;
    private EditText comment;
    private Button send;
    private Button myData;
    private Button retry;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_survey);
        form = findViewById(R.id.form);
        info = findViewById(R.id.textInfo);
        satisfaction = findViewById(R.id.rating);
        comment = findViewById(R.id.inputComment);
        send = findViewById(R.id.btnSend);
        myData = findViewById(R.id.btnMyData);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        needs = new CheckboxGroup(findViewById(R.id.groupNeeds), Choices.UNMET_NEEDS,
                getResources().getStringArray(R.array.unmet_needs_display), null);
        sources = new CheckboxGroup(findViewById(R.id.groupSources), Choices.SUPPORT_SOURCES,
                getResources().getStringArray(R.array.support_sources_display), null);
        if (savedInstanceState != null) {
            needs.setSelected(savedInstanceState.getStringArrayList(STATE_NEEDS));
            sources.setSelected(savedInstanceState.getStringArrayList(STATE_SOURCES));
        }
        send.setOnClickListener(v -> send());
        myData.setOnClickListener(v -> startActivity(new Intent(this, MyDataActivity.class)));
        retry.setOnClickListener(v -> load());
    }

    /** Rechargé au retour de « Mes données », où le consentement a pu changer. */
    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_NEEDS, needs.getSelected());
        outState.putStringArrayList(STATE_SOURCES, sources.getSelected());
    }

    private void load() {
        retry.setVisibility(View.GONE);
        loading(true);
        ApiClient.get().surveyInfo().enqueue(new Step<ApiModels.SurveyInfo>() {
            @Override
            public void onSuccess(ApiModels.SurveyInfo i) {
                loading(false);
                boolean canAnswer = i.available && !i.alreadyAnswered;
                form.setVisibility(canAnswer ? View.VISIBLE : View.GONE);
                myData.setVisibility(i.available ? View.GONE : View.VISIBLE);
                if (i.alreadyAnswered) {
                    loadMine(i.wave);
                } else {
                    info.setText(canAnswer ? R.string.survey_intro : R.string.survey_no_consent);
                }
            }

            @Override
            public void onError(String code, String message) {
                super.onError(code, message);
                if (form.getVisibility() != View.VISIBLE) {
                    retry.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void loadMine(String wave) {
        info.setText(R.string.survey_thanks);
        ApiClient.get().mySurveys().enqueue(new Step<List<ApiModels.SurveyAnswer>>() {
            @Override
            public void onSuccess(List<ApiModels.SurveyAnswer> answers) {
                for (ApiModels.SurveyAnswer a : answers) {
                    if (wave.equals(a.wave)) {
                        showMine(a);
                    }
                }
            }
        });
    }

    private void showMine(ApiModels.SurveyAnswer a) {
        String text = getString(R.string.survey_thanks) + "\n\n"
                + getString(R.string.survey_mine, ApiDates.display(this, a.date), a.satisfaction) + "\n\n"
                + getString(R.string.survey_needs) + "\n"
                + join(a.unmetNeeds, Choices.UNMET_NEEDS, R.array.unmet_needs_display) + "\n\n"
                + getString(R.string.survey_sources) + "\n"
                + join(a.supportSources, Choices.SUPPORT_SOURCES, R.array.support_sources_display);
        info.setText(a.comment == null ? text
                : text + "\n\n" + getString(R.string.survey_comment) + "\n" + a.comment);
    }

    private String join(List<String> selected, String[] values, int labelsId) {
        String[] labels = getResources().getStringArray(labelsId);
        StringBuilder sb = new StringBuilder();
        for (String s : selected) {
            int i = Choices.indexOf(values, s);
            if (sb.length() > 0) sb.append(" · ");
            sb.append(i >= 0 ? labels[i] : s);
        }
        return sb.length() == 0 ? getString(R.string.not_available) : sb.toString();
    }

    private void send() {
        int note = Math.round(satisfaction.getRating());
        if (note < 1) {
            Toast.makeText(this, R.string.survey_need_rating, Toast.LENGTH_LONG).show();
            return;
        }
        ApiModels.SurveyRequest r = new ApiModels.SurveyRequest();
        r.unmetNeeds = needs.getSelected();
        r.supportSources = sources.getSelected();
        r.satisfaction = note;
        String text = comment.getText().toString().trim();
        r.comment = text.isEmpty() ? null : text;
        loading(true);
        ApiClient.get().sendSurvey(r).enqueue(new Step<ApiModels.SurveyAnswer>() {
            @Override
            public void onSuccess(ApiModels.SurveyAnswer a) {
                loading(false);
                form.setVisibility(View.GONE);
                showMine(a);
            }

            @Override
            public void onError(String code, String message) {
                super.onError(code, message);
                if ("CONSENT_REQUIRED".equals(code) || "ALREADY_ANSWERED".equals(code)) {
                    load(); // l'écran n'était plus à jour
                }
            }
        });
    }

    private abstract class Step<T> extends ApiCallback<T> {
        Step() {
            super(SurveyActivity.this);
        }

        @Override
        public void onError(String code, String message) {
            loading(false);
            // Le message commun parle des données de santé : ici, c'est le consentement « enquête ».
            super.onError(code, "CONSENT_REQUIRED".equals(code) ? getString(R.string.survey_no_consent) : message);
        }
    }

    private void loading(boolean loading) {
        send.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
