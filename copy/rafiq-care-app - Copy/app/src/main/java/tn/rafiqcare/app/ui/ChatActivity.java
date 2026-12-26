package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.ChatModels;

/**
 * M5 : assistant à réponses encadrées (sans IA générative). Chaque envoi est analysé côté serveur :
 * limites (diagnostic, dosage), détresse (services d'aide proposés) ou question (fiches approuvées).
 */
public class ChatActivity extends AppCompatActivity {

    private static final int USER = 0, BOT = 1, KB = 2, ORG = 3, ALERT = 4;

    private static class Row {
        final int type;
        final String text;
        final String id;     // contentId (KB) ou téléphone (ORG)

        Row(int type, String text, String id) {
            this.type = type;
            this.text = text;
            this.id = id;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private String sessionId;
    private ListView list;
    private EditText input;
    private View send;
    private BaseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        list = findViewById(R.id.list);
        input = findViewById(R.id.editMessage);
        send = findViewById(R.id.btnSend);

        rows.add(new Row(BOT, getString(R.string.chat_welcome), null));
        adapter = new BaseAdapter() {
            @Override public int getCount() { return rows.size(); }
            @Override public Object getItem(int i) { return rows.get(i); }
            @Override public long getItemId(int i) { return i; }

            @Override
            public View getView(int i, View convert, ViewGroup parent) {
                TextView t = new TextView(ChatActivity.this);
                Row r = rows.get(i);
                int pad = (int) (10 * getResources().getDisplayMetrics().density);
                t.setPadding(pad, pad, pad, pad);
                t.setText(r.text);
                t.setTextSize(16);
                t.setLayoutParams(new ListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                switch (r.type) {
                    case USER:
                        t.setGravity(Gravity.END);
                        t.setBackgroundColor(0xFFE3F2FD);
                        break;
                    case KB:
                        t.setTextColor(0xFF1565C0);
                        t.setBackgroundColor(0xFFF5F5F5);
                        break;
                    case ORG:
                        t.setTextColor(0xFFB71C1C);
                        t.setBackgroundColor(0xFFFFEBEE);
                        break;
                    case ALERT:
                        t.setTypeface(null, android.graphics.Typeface.BOLD);
                        break;
                    default:
                        break;
                }
                return t;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> onRowClick(rows.get(pos)));

        send.setEnabled(false);
        send.setOnClickListener(v -> sendMessage());
        startSession();
    }

    private void startSession() {
        ApiClient.get().startChat().enqueue(new ApiCallback<ChatModels.Session>(this) {
            @Override
            public void onSuccess(ChatModels.Session body) {
                sessionId = body.sessionId;
                send.setEnabled(true);
            }
        });
    }

    private void sendMessage() {
        String text = input.getText().toString().trim();
        if (text.isEmpty() || sessionId == null) {
            return;
        }
        input.setText("");
        add(new Row(USER, text, null));
        send.setEnabled(false);
        ApiClient.get().sendChat(sessionId, new ChatModels.SendRequest(text))
                .enqueue(new ApiCallback<ChatModels.Reply>(this) {
                    @Override
                    public void onSuccess(ChatModels.Reply r) {
                        send.setEnabled(true);
                        add(new Row(BOT, r.text, null));
                        if (r.kbItems != null && !r.kbItems.isEmpty()) {
                            add(new Row(ALERT, getString(R.string.chat_kb_header), null));
                            for (ChatModels.KbSummary k : r.kbItems) {
                                add(new Row(KB, "📖 " + k.title, k.contentId));
                            }
                        }
                        if (r.distress && r.helpResources != null && !r.helpResources.isEmpty()) {
                            add(new Row(ALERT, getString(R.string.chat_help_header), null));
                            for (ChatModels.Org o : r.helpResources) {
                                String phone = o.contactPhone == null ? "" : o.contactPhone;
                                add(new Row(ORG, "☎ " + o.orgName + "\n" + phone
                                        + (o.address == null ? "" : "\n" + o.address), phone));
                            }
                        }
                    }

                    @Override
                    public void onError(String code, String message) {
                        send.setEnabled(true);
                        super.onError(code, message);
                    }
                });
    }

    private void add(Row r) {
        rows.add(r);
        adapter.notifyDataSetChanged();
        list.setSelection(rows.size() - 1);
    }

    private void onRowClick(Row r) {
        if (r.type == KB && r.id != null) {
            ApiClient.get().kbItem(r.id).enqueue(new ApiCallback<ApiModels.KbItem>(this) {
                @Override
                public void onSuccess(ApiModels.KbItem k) {
                    String body = k.contentText + (k.fictional ? "\n\n" + getString(R.string.fictional_marker) : "");
                    new AlertDialog.Builder(ChatActivity.this)
                            .setTitle(k.title).setMessage(body)
                            .setPositiveButton(R.string.btn_close, null).show();
                }
            });
        } else if (r.type == ORG && r.id != null && !r.id.isEmpty()) {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + r.id.replaceAll("[^+0-9]", ""))));
        }
    }
}
