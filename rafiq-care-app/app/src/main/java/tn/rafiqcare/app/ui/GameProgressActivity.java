package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;

/** M8 : toutes les tentatives, regroupées par module, avec le score avant et après. */
public class GameProgressActivity extends AppCompatActivity {

    private final CardAdapter adapter = new CardAdapter();
    private TextView empty;
    private Button retry;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_progress);
        empty = findViewById(R.id.textEmpty);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        retry.setOnClickListener(v -> load());
        load();
    }

    /** Deux appels : les titres des modules, puis les tentatives (qui ne contiennent que le code du module). */
    private void load() {
        retry.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().gameModules().enqueue(new Step<List<ApiModels.GameModule>>() {
            @Override
            public void onSuccess(List<ApiModels.GameModule> modules) {
                Map<String, String> titles = new HashMap<>();
                for (ApiModels.GameModule m : modules) {
                    titles.put(m.moduleId, m.title);
                }
                loadAttempts(titles);
            }
        });
    }

    private void loadAttempts(Map<String, String> titles) {
        ApiClient.get().gameProgress().enqueue(new Step<List<ApiModels.GameAttempt>>() {
            @Override
            public void onSuccess(List<ApiModels.GameAttempt> attempts) {
                progress.setVisibility(View.GONE);
                empty.setVisibility(attempts.isEmpty() ? View.VISIBLE : View.GONE);
                List<CardAdapter.Row> rows = new ArrayList<>();
                for (ApiModels.GameAttempt a : attempts) {
                    String title = titles.containsKey(a.moduleId) ? titles.get(a.moduleId) : a.moduleId;
                    rows.add(new CardAdapter.Row(title, describe(a), null));
                }
                adapter.setRows(rows);
            }
        });
    }

    private String describe(ApiModels.GameAttempt a) {
        String number = getString(R.string.game_attempt, a.attemptNumber);
        if (a.quizScore == null || a.preScore == null) {
            return number + "\n" + getString(R.string.game_attempt_unfinished);
        }
        return number + " · " + ApiDates.displayDateTime(this, a.completedAt) + "\n"
                + getString(R.string.game_before_after, a.preScore, a.quizScore);
    }

    private abstract class Step<T> extends ApiCallback<T> {
        Step() {
            super(GameProgressActivity.this);
        }

        @Override
        public void onError(String code, String message) {
            progress.setVisibility(View.GONE);
            retry.setVisibility(View.VISIBLE);
            super.onError(code, message);
        }
    }
}
