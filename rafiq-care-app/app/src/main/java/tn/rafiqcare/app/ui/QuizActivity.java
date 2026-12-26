package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Languages;

/**
 * M8 : une tentative, en 5 étapes : présentation → quiz avant → lecture des fiches → quiz après →
 * résultat avec l'explication de chaque question. Les scores sont calculés par l'API, qui n'envoie les
 * bonnes réponses qu'à la fin.
 */
public class QuizActivity extends AppCompatActivity {

    public static final String EXTRA_MODULE = "module_id";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_TOPIC = "topic";

    private static final String STATE = "state";
    private static final int INTRO = 0;
    private static final int BEFORE = 1;
    private static final int LEARN = 2;
    private static final int AFTER = 3;
    private static final int RESULT = 4;

    /** Tout ce qu'il faut pour reprendre, même si Android ferme l'écran pendant la lecture d'une fiche. */
    private static final class State {
        int step = INTRO;
        String attemptId;
        List<ApiModels.Question> questions = new ArrayList<>();
        /** Choix en cours, -1 = pas encore répondu. */
        int[] choices = {};
        Integer preScore;
        ApiModels.FinishResult result;
    }

    private State state = new State();
    private ScrollView scroll;
    private TextView info;
    private LinearLayout questions;
    private Button sheets;
    private Button next;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);
        scroll = findViewById(R.id.scroll);
        info = findViewById(R.id.textInfo);
        questions = findViewById(R.id.questions);
        sheets = findViewById(R.id.btnSheets);
        next = findViewById(R.id.btnNext);
        progress = findViewById(R.id.progress);
        TextView title = findViewById(R.id.textTitle);
        title.setText(getIntent().getStringExtra(EXTRA_TITLE));
        findViewById(R.id.textFrenchOnly).setVisibility(
                "French".equals(Languages.current(this)) ? View.GONE : View.VISIBLE);

        sheets.setOnClickListener(v -> startActivity(new Intent(this, LibraryActivity.class)
                .putExtra(LibraryActivity.EXTRA_TOPIC, getIntent().getStringExtra(EXTRA_TOPIC))));
        next.setOnClickListener(v -> next());
        if (savedInstanceState != null) {
            state = new Gson().fromJson(savedInstanceState.getString(STATE), State.class);
        }
        show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE, new Gson().toJson(state));
    }

    private void goTo(int step) {
        state.step = step;
        if (step == BEFORE || step == AFTER) {
            state.choices = new int[state.questions.size()];
            Arrays.fill(state.choices, -1);
        }
        show();
        scroll.scrollTo(0, 0);
    }

    private void next() {
        switch (state.step) {
            case INTRO:
                start();
                break;
            case BEFORE:
                sendBefore();
                break;
            case LEARN:
                goTo(AFTER);
                break;
            case AFTER:
                sendAfter();
                break;
            default:
                finish();
        }
    }

    // ------------------------------------------------------------------ Affichage

    private void show() {
        questions.removeAllViews();
        sheets.setVisibility(state.step == LEARN ? View.VISIBLE : View.GONE);
        switch (state.step) {
            case INTRO:
                info.setText(R.string.quiz_intro);
                next.setText(R.string.quiz_start);
                break;
            case BEFORE:
                info.setText(R.string.quiz_before);
                next.setText(R.string.quiz_submit);
                showQuestions();
                break;
            case LEARN:
                info.setText(state.preScore == null ? getString(R.string.quiz_learn)
                        : getString(R.string.quiz_before_score, state.preScore) + "\n\n"
                        + getString(R.string.quiz_learn));
                next.setText(R.string.quiz_go_after);
                break;
            case AFTER:
                info.setText(R.string.quiz_after);
                next.setText(R.string.quiz_submit);
                showQuestions();
                break;
            default:
                info.setText(getString(R.string.game_before_after, state.result.preScore, state.result.quizScore)
                        + "\n" + getString(state.result.improvement > 0 ? R.string.quiz_better
                        : R.string.quiz_encourage));
                next.setText(R.string.quiz_close);
                showReview();
        }
    }

    private void showQuestions() {
        for (int i = 0; i < state.questions.size(); i++) {
            int index = i;
            ApiModels.Question q = state.questions.get(i);
            View card = getLayoutInflater().inflate(R.layout.item_question, questions, false);
            TextView text = card.findViewById(R.id.textQuestion);
            text.setText((i + 1) + ". " + q.text);
            RadioGroup group = card.findViewById(R.id.options);
            for (int o = 0; o < q.options.size(); o++) {
                int option = o;
                RadioButton b = new RadioButton(this);
                b.setId(View.generateViewId());
                b.setText(q.options.get(o));
                b.setMinHeight(Math.round(48 * getResources().getDisplayMetrics().density));
                group.addView(b, new RadioGroup.LayoutParams(
                        RadioGroup.LayoutParams.MATCH_PARENT, RadioGroup.LayoutParams.WRAP_CONTENT));
                if (state.choices[i] == o) {
                    group.check(b.getId());
                }
                b.setOnClickListener(v -> state.choices[index] = option);
            }
            questions.addView(card);
        }
    }

    private void showReview() {
        int number = 1;
        for (ApiModels.ReviewItem r : state.result.review) {
            View card = getLayoutInflater().inflate(R.layout.item_review, questions, false);
            text(card, R.id.textQuestion, number++ + ". " + r.text);
            // Le résultat est écrit en toutes lettres, pas seulement montré par une couleur.
            text(card, R.id.textVerdict, getString(r.correct ? R.string.quiz_right : R.string.quiz_wrong));
            text(card, R.id.textYours, getString(R.string.quiz_your_answer, r.options.get(r.yourChoice)));
            TextView good = card.findViewById(R.id.textCorrect);
            good.setVisibility(r.correct ? View.GONE : View.VISIBLE);
            good.setText(getString(R.string.quiz_correct_answer, r.options.get(r.correctChoice)));
            text(card, R.id.textExplanation, r.explanation);
            questions.addView(card);
        }
    }

    private static void text(View parent, int id, String value) {
        TextView view = parent.findViewById(id);
        view.setText(value);
    }

    // ------------------------------------------------------------------ Appels à l'API

    private void start() {
        loading(true);
        ApiClient.get().startAttempt(getIntent().getStringExtra(EXTRA_MODULE))
                .enqueue(new Step<ApiModels.StartedAttempt>() {
                    @Override
                    public void onSuccess(ApiModels.StartedAttempt a) {
                        loading(false);
                        state.attemptId = a.attemptId;
                        state.questions = a.questions;
                        goTo(BEFORE);
                    }
                });
    }

    private void sendBefore() {
        ApiModels.AnswersRequest answers = answers();
        if (answers == null) {
            return;
        }
        loading(true);
        ApiClient.get().sendPreQuiz(state.attemptId, answers).enqueue(new Step<ApiModels.PreResult>() {
            @Override
            public void onSuccess(ApiModels.PreResult r) {
                loading(false);
                state.preScore = r.preScore;
                goTo(LEARN);
            }

            @Override
            public void onError(String code, String message) {
                if ("PRE_ALREADY_DONE".equals(code)) {
                    // Envoi reçu par l'API mais réponse perdue (réseau) : on continue simplement.
                    loading(false);
                    goTo(LEARN);
                } else {
                    super.onError(code, message);
                }
            }
        });
    }

    private void sendAfter() {
        ApiModels.AnswersRequest answers = answers();
        if (answers == null) {
            return;
        }
        loading(true);
        ApiClient.get().finishAttempt(state.attemptId, answers).enqueue(new Step<ApiModels.FinishResult>() {
            @Override
            public void onSuccess(ApiModels.FinishResult r) {
                loading(false);
                state.result = r;
                goTo(RESULT);
            }

            @Override
            public void onError(String code, String message) {
                super.onError(code, message);
                if ("ATTEMPT_FINISHED".equals(code)) {
                    finish(); // déjà enregistrée : le score est visible dans « Ma progression »
                }
            }
        });
    }

    /** null (avec un message) s'il manque une réponse. */
    private ApiModels.AnswersRequest answers() {
        ApiModels.AnswersRequest r = new ApiModels.AnswersRequest();
        for (int i = 0; i < state.questions.size(); i++) {
            if (state.choices[i] < 0) {
                Toast.makeText(this, R.string.quiz_answer_all, Toast.LENGTH_LONG).show();
                return null;
            }
            r.answers.add(new ApiModels.Answer(state.questions.get(i).id, state.choices[i]));
        }
        return r;
    }

    private abstract class Step<T> extends ApiCallback<T> {
        Step() {
            super(QuizActivity.this);
        }

        @Override
        public void onError(String code, String message) {
            loading(false);
            super.onError(code, message);
        }
    }

    private void loading(boolean loading) {
        next.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
