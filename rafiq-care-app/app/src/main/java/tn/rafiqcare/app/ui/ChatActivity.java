package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;

/**
 * M5 : le chat. L'application n'analyse rien elle-même : la détection de détresse et les limites
 * (diagnostic, dosage) sont dans l'API, au même endroit pour tout le monde. L'écran affiche la
 * réponse et, en cas de détresse, les services d'aide immédiatement.
 * Les messages ne sont jamais copiés dans la mémoire hors ligne du téléphone.
 */
public class ChatActivity extends AppCompatActivity {

    /** Conversation à rouvrir ; absent = nouvelle conversation. */
    public static final String EXTRA_SESSION = "session_id";
    private static final String STATE_SESSION = "session_id";

    private final ChatAdapter adapter = new ChatAdapter(this::rate);
    private RecyclerView list;
    private LinearLayoutManager layout;
    private EditText input;
    private Button send;
    private Button retry;
    private ProgressBar progress;
    /** null jusqu'au premier message : ouvrir l'écran sans écrire ne crée pas de conversation vide. */
    private String sessionId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        list = findViewById(R.id.list);
        input = findViewById(R.id.inputMessage);
        send = findViewById(R.id.btnSend);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        layout = new LinearLayoutManager(this);
        layout.setStackFromEnd(true); // les derniers messages restent visibles au-dessus du clavier
        list.setLayoutManager(layout);
        list.setAdapter(adapter);

        send.setOnClickListener(v -> send());
        retry.setOnClickListener(v -> loadHistory());
        findViewById(R.id.btnConversations).setOnClickListener(v ->
                startActivity(new Intent(this, ConversationsActivity.class)));

        sessionId = savedInstanceState != null ? savedInstanceState.getString(STATE_SESSION)
                : getIntent().getStringExtra(EXTRA_SESSION);
        if (sessionId == null) {
            adapter.add(ChatEntry.local(getString(R.string.chat_welcome)));
        } else {
            loadHistory();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SESSION, sessionId);
    }

    private void loadHistory() {
        retry.setVisibility(View.GONE);
        loading(true);
        ApiClient.get().chatHistory(sessionId).enqueue(new ApiCallback<List<ApiModels.ChatMessage>>(this) {
            @Override
            public void onSuccess(List<ApiModels.ChatMessage> messages) {
                loading(false);
                List<ChatEntry> entries = new ArrayList<>();
                for (ApiModels.ChatMessage m : messages) {
                    entries.add(ChatEntry.history(m));
                }
                adapter.setEntries(entries);
                scrollToEnd();
            }

            @Override
            public void onError(String code, String message) {
                loading(false);
                send.setEnabled(false); // pas d'envoi dans une conversation qu'on ne voit pas
                retry.setVisibility(View.VISIBLE);
                super.onError(code, message);
            }
        });
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        ChatEntry mine = ChatEntry.user(text);
        adapter.add(mine);
        input.setText("");
        scrollToEnd();
        loading(true);
        if (sessionId != null) {
            sendTo(mine);
            return;
        }
        ApiClient.get().startChat().enqueue(new ApiCallback<ApiModels.ChatSession>(this) {
            @Override
            public void onSuccess(ApiModels.ChatSession session) {
                sessionId = session.sessionId;
                sendTo(mine);
            }

            @Override
            public void onError(String code, String message) {
                notSent(mine, code, message);
            }
        });
    }

    private void sendTo(ChatEntry mine) {
        ApiClient.get().sendMessage(sessionId, new ApiModels.SendMessageRequest(mine.text))
                .enqueue(new ApiCallback<ApiModels.ChatReply>(this) {
                    @Override
                    public void onSuccess(ApiModels.ChatReply reply) {
                        loading(false);
                        adapter.add(ChatEntry.reply(reply));
                        if (reply.distress) {
                            hideKeyboard(); // toute la place pour les services d'aide
                        }
                        // On montre la réponse depuis son début, même si elle est plus haute que l'écran.
                        layout.scrollToPositionWithOffset(adapter.getItemCount() - 1, 0);
                    }

                    @Override
                    public void onError(String code, String message) {
                        notSent(mine, code, message);
                    }
                });
    }

    /** Le texte revient dans la zone de saisie : rien n'est perdu, et l'aide reste accessible. */
    private void notSent(ChatEntry mine, String code, String message) {
        loading(false);
        adapter.remove(mine);
        if (input.getText().length() == 0) {
            input.setText(mine.text);
            input.setSelection(input.getText().length());
        }
        ChatEntry info = ChatEntry.local(ApiCallback.NETWORK.equals(code)
                ? getString(R.string.chat_not_sent) : message);
        info.notSent = true;
        adapter.add(info);
        scrollToEnd();
    }

    private void rate(ChatEntry entry, int rating) {
        int before = entry.rating;
        entry.rating = rating;
        ApiClient.get().rateMessage(entry.messageId, new ApiModels.FeedbackRequest(rating))
                .enqueue(new ApiCallback<Void>(this) {
                    @Override
                    public void onSuccess(Void nothing) {
                        // les étoiles montrent déjà la note
                    }

                    @Override
                    public void onError(String code, String message) {
                        entry.rating = before;
                        adapter.notifyDataSetChanged();
                        super.onError(code, message);
                    }
                });
    }

    private void scrollToEnd() {
        if (adapter.getItemCount() > 0) {
            list.scrollToPosition(adapter.getItemCount() - 1);
        }
    }

    private void hideKeyboard() {
        InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        keyboard.hideSoftInputFromWindow(input.getWindowToken(), 0);
    }

    private void loading(boolean loading) {
        send.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
