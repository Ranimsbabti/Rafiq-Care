package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;
import tn.rafiqcare.app.data.Languages;
import tn.rafiqcare.app.data.OfflineStore;

/**
 * M4 : bibliothèque. L'API ne renvoie que les fiches approuvées et non expirées. Sans réseau, on
 * montre les fiches déjà ouvertes, avec les mêmes filtres.
 */
public class LibraryActivity extends AppCompatActivity {

    /** Facultatif : sujet présélectionné. */
    public static final String EXTRA_TOPIC = "topic";
    private static final String STATE_TOPIC = "topic";

    private EditText keyword;
    private Spinner topic;
    private Spinner language;
    private TextView info;
    private ProgressBar progress;
    private final CardAdapter adapter = new CardAdapter();

    /** Première ligne = null = « tous ». La suite vient de l'API. */
    private String[] topics = {null};
    private String wantedTopic;
    /** Numéro de la dernière recherche : une réponse plus ancienne, arrivée en retard, est ignorée. */
    private int searchNumber;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_library);
        keyword = findViewById(R.id.inputKeyword);
        topic = findViewById(R.id.spinnerTopic);
        // On retient le sujet lui-même et non sa position : la liste change quand l'API répond.
        topic.setSaveEnabled(false);
        language = findViewById(R.id.spinnerLanguage);
        info = findViewById(R.id.textInfo);
        progress = findViewById(R.id.progress);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        if (savedInstanceState != null) {
            wantedTopic = savedInstanceState.getString(STATE_TOPIC);
        } else {
            wantedTopic = getIntent().getStringExtra(EXTRA_TOPIC);
        }
        showTopics(Choices.KB_TOPICS); // affichés tout de suite, remplacés par ceux de l'API
        Forms.fill(language, Forms.withFirst(getString(R.string.all_languages),
                getResources().getStringArray(R.array.languages_display)));
        if (savedInstanceState == null) {
            Forms.select(language, Choices.LANGUAGE_FILTER, Languages.current(this));
        }

        AdapterView.OnItemSelectedListener onFilter = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                wantedTopic = Forms.selected(topic, topics);
                search(); // aussi appelé une fois à l'ouverture : c'est le premier chargement
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        topic.setOnItemSelectedListener(onFilter);
        language.setOnItemSelectedListener(onFilter);
        Button go = findViewById(R.id.btnSearch);
        go.setOnClickListener(v -> search());
        keyword.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                search();
            }
            return false; // le clavier se ferme normalement
        });
        loadTopics();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_TOPIC, wantedTopic);
    }

    private void showTopics(String[] values) {
        topics = Forms.withFirst(null, values);
        String[] labels = new String[topics.length];
        labels[0] = getString(R.string.all_topics);
        for (int i = 1; i < topics.length; i++) {
            labels[i] = Labels.topic(this, topics[i]);
        }
        Forms.fill(topic, labels);
        Forms.select(topic, topics, wantedTopic);
    }

    private void loadTopics() {
        ApiClient.get().kbTopics().enqueue(new ApiCallback<List<String>>(this) {
            @Override
            public void onSuccess(List<String> body) {
                showTopics(body.toArray(new String[0]));
            }

            @Override
            public void onError(String code, String message) {
                // On garde la liste de départ ; l'erreur est déjà signalée par search().
            }
        });
    }

    private void search() {
        String q = keyword.getText().toString().trim();
        String t = Forms.selected(topic, topics);
        String l = Forms.selected(language, Choices.LANGUAGE_FILTER);
        int number = ++searchNumber;
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().kbSearch(t, l, q.isEmpty() ? null : q).enqueue(new ApiCallback<List<ApiModels.KbItem>>(this) {
            @Override
            public void onSuccess(List<ApiModels.KbItem> items) {
                if (number != searchNumber) return;
                show(items, false);
            }

            @Override
            public void onError(String code, String message) {
                if (number != searchNumber) return;
                if (NETWORK.equals(code)) {
                    show(readOffline(t, l, q), true);
                } else {
                    progress.setVisibility(View.GONE);
                    super.onError(code, message);
                }
            }
        });
    }

    private static List<ApiModels.KbItem> readOffline(String topic, String language, String q) {
        String needle = q.toLowerCase(Locale.ROOT);
        List<ApiModels.KbItem> out = new ArrayList<>();
        for (ApiModels.KbItem i : OfflineStore.sheets()) {
            if ((topic == null || topic.equals(i.topic))
                    && (language == null || language.equals(i.language))
                    && (i.title + "\n" + i.contentText).toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(i);
            }
        }
        return out;
    }

    private void show(List<ApiModels.KbItem> items, boolean offline) {
        progress.setVisibility(View.GONE);
        String count = items.isEmpty() ? getString(R.string.library_empty)
                : getString(R.string.library_count, items.size());
        info.setText(offline ? getString(R.string.library_offline) + "\n" + count : count);

        List<CardAdapter.Row> rows = new ArrayList<>();
        for (ApiModels.KbItem i : items) {
            rows.add(new CardAdapter.Row(i.title,
                    Labels.topic(this, i.topic) + " · " + Labels.language(this, i.language),
                    v -> startActivity(new Intent(this, KbDetailActivity.class)
                            .putExtra(KbDetailActivity.EXTRA_ID, i.contentId))));
        }
        adapter.setRows(rows);
    }
}
