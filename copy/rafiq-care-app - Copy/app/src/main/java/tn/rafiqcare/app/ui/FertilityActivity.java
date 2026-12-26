package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;

/** M3 : fiches sur la fertilité, proposées seulement si elle l'a demandé dans « Mon parcours ». */
public class FertilityActivity extends AppCompatActivity {

    private TextView info;
    private Button openJourney;
    private Button retry;
    private LinearLayout list;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fertility);
        info = findViewById(R.id.textInfo);
        openJourney = findViewById(R.id.btnJourney);
        retry = findViewById(R.id.btnRetry);
        list = findViewById(R.id.list);
        progress = findViewById(R.id.progress);
        openJourney.setOnClickListener(v -> startActivity(new Intent(this, HealthProfileActivity.class)));
        retry.setOnClickListener(v -> load());
    }

    /** Rechargé au retour de « Mon parcours », où la réponse a pu changer. */
    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        retry.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().fertility().enqueue(new HealthCallback<ApiModels.FertilityResponse>(this) {
            @Override
            public void onSuccess(ApiModels.FertilityResponse r) {
                progress.setVisibility(View.GONE);
                show(r);
            }

            @Override
            void onHealthError(String code, String message) {
                progress.setVisibility(View.GONE);
                retry.setVisibility(View.VISIBLE);
                super.onHealthError(code, message);
            }
        });
    }

    private void show(ApiModels.FertilityResponse r) {
        openJourney.setVisibility(r.interested ? View.GONE : View.VISIBLE);
        info.setText(!r.interested ? R.string.fertility_not_interested
                : r.items.isEmpty() ? R.string.fertility_empty : R.string.fertility_intro);
        info.setVisibility(View.VISIBLE);

        list.removeAllViews();
        for (ApiModels.KbItem item : r.items) {
            ViewGroup card = (ViewGroup) getLayoutInflater().inflate(R.layout.item_kb, list, false);
            ((TextView) card.findViewById(R.id.textTitle)).setText(item.title);
            ((TextView) card.findViewById(R.id.textContent)).setText(item.contentText);
            ((TextView) card.findViewById(R.id.textSource)).setText(getString(R.string.kb_source,
                    item.sourceReference, ApiDates.display(this, item.reviewDate)));
            card.findViewById(R.id.textFictional).setVisibility(item.fictional ? View.VISIBLE : View.GONE);
            list.addView(card);
        }
    }
}
