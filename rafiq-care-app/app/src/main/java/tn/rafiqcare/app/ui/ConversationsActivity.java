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
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;

/** M5 : conversations passées. On montre seulement la date, jamais un extrait du texte. */
public class ConversationsActivity extends AppCompatActivity {

    private final CardAdapter adapter = new CardAdapter();
    private TextView empty;
    private Button retry;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversations);
        empty = findViewById(R.id.textEmpty);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        findViewById(R.id.btnNew).setOnClickListener(v -> openChat(null));
        retry.setOnClickListener(v -> load());
        load();
    }

    /** CLEAR_TOP : remplace le chat déjà ouvert derrière cet écran au lieu d'en empiler un autre. */
    private void openChat(String sessionId) {
        startActivity(new Intent(this, ChatActivity.class)
                .putExtra(ChatActivity.EXTRA_SESSION, sessionId)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }

    private void load() {
        retry.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().chatSessions().enqueue(new ApiCallback<List<ApiModels.ChatSession>>(this) {
            @Override
            public void onSuccess(List<ApiModels.ChatSession> sessions) {
                progress.setVisibility(View.GONE);
                empty.setVisibility(sessions.isEmpty() ? View.VISIBLE : View.GONE);
                List<CardAdapter.Row> rows = new ArrayList<>();
                for (ApiModels.ChatSession s : sessions) {
                    rows.add(new CardAdapter.Row(getString(R.string.chat_session),
                            ApiDates.displayDateTime(ConversationsActivity.this, s.startedAt),
                            v -> openChat(s.sessionId)));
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
