package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.OfflineStore;

/** M4 : fiche détaillée. Chaque fiche ouverte est gardée pour la lecture hors ligne. */
public class KbDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "content_id";

    private String contentId;
    private View content;
    private Button retry;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kb_detail);
        contentId = getIntent().getStringExtra(EXTRA_ID);
        content = findViewById(R.id.content);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        retry.setOnClickListener(v -> load());
        load();
    }

    private void load() {
        retry.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().kbItem(contentId).enqueue(new ApiCallback<ApiModels.KbItem>(this) {
            @Override
            public void onSuccess(ApiModels.KbItem item) {
                OfflineStore.saveSheet(item);
                show(item, false);
            }

            @Override
            public void onError(String code, String message) {
                progress.setVisibility(View.GONE);
                if ("KB_NOT_FOUND".equals(code)) {
                    OfflineStore.removeSheet(contentId);
                    super.onError(code, message);
                    finish();
                    return;
                }
                ApiModels.KbItem saved = NETWORK.equals(code) ? OfflineStore.sheet(contentId) : null;
                if (saved != null) {
                    show(saved, true);
                } else {
                    retry.setVisibility(View.VISIBLE);
                    super.onError(code, message);
                }
            }
        });
    }

    private void show(ApiModels.KbItem item, boolean offline) {
        progress.setVisibility(View.GONE);
        content.setVisibility(View.VISIBLE);
        findViewById(R.id.textOffline).setVisibility(offline ? View.VISIBLE : View.GONE);
        findViewById(R.id.textFictional).setVisibility(item.fictional ? View.VISIBLE : View.GONE);
        text(R.id.textTitle, item.title);
        text(R.id.textTopic, Labels.topic(this, item.topic) + " · " + Labels.language(this, item.language));
        text(R.id.textContent, item.contentText);
        text(R.id.textSource, getString(R.string.kb_source, item.sourceReference,
                ApiDates.display(this, item.reviewDate)));
        text(R.id.textEvidence, getString(R.string.kb_evidence, Labels.evidence(this, item.evidenceLevel)));
    }

    private void text(int id, String value) {
        TextView view = findViewById(id);
        view.setText(value);
    }
}
