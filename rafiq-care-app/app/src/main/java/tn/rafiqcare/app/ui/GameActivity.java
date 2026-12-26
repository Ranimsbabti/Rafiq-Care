package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;

/** M8 : liste des modules du jeu, avec le meilleur score. */
public class GameActivity extends AppCompatActivity {

    private final CardAdapter adapter = new CardAdapter();
    private TextView empty;
    private Button retry;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);
        empty = findViewById(R.id.textEmpty);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        findViewById(R.id.btnProgress).setOnClickListener(v ->
                startActivity(new Intent(this, GameProgressActivity.class)));
        retry.setOnClickListener(v -> load());
    }

    /** Rechargé au retour d'un quiz : le meilleur score a pu changer. */
    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        retry.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().gameModules().enqueue(new ApiCallback<List<ApiModels.GameModule>>(this) {
            @Override
            public void onSuccess(List<ApiModels.GameModule> modules) {
                progress.setVisibility(View.GONE);
                empty.setVisibility(modules.isEmpty() ? View.VISIBLE : View.GONE);
                List<CardAdapter.Row> rows = new ArrayList<>();
                for (ApiModels.GameModule m : modules) {
                    String score = m.bestScore == null ? getString(R.string.game_not_played)
                            : getString(R.string.game_best_score, m.bestScore);
                    rows.add(new CardAdapter.Row(m.title,
                            Labels.topic(GameActivity.this, m.topic) + "\n" + score,
                            v -> startActivity(new Intent(GameActivity.this, QuizActivity.class)
                                    .putExtra(QuizActivity.EXTRA_MODULE, m.moduleId)
                                    .putExtra(QuizActivity.EXTRA_TITLE, m.title)
                                    .putExtra(QuizActivity.EXTRA_TOPIC, m.topic))));
                }
                adapter.setRows(rows);
            }

            @Override
            public void onError(String code, String message) {
                progress.setVisibility(View.GONE);
                retry.setVisibility(View.VISIBLE);
                super.onError(code, message);
            }
        });
    }
}
