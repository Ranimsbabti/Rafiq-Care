package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;

/** M3 : historique des bilans, en graphique puis en liste (du plus récent au plus ancien). */
public class CheckinHistoryActivity extends AppCompatActivity {

    private View chartSection;
    private CheckinChartView chart;
    private LinearLayout list;
    private TextView empty;
    private Button retry;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkin_history);
        chartSection = findViewById(R.id.chartSection);
        chart = findViewById(R.id.chart);
        list = findViewById(R.id.list);
        empty = findViewById(R.id.textEmpty);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        retry.setOnClickListener(v -> load());
        load();
    }

    private void load() {
        retry.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().checkins().enqueue(new HealthCallback<List<ApiModels.Checkin>>(this) {
            @Override
            public void onSuccess(List<ApiModels.Checkin> checkins) {
                progress.setVisibility(View.GONE);
                show(checkins);
            }

            @Override
            void onHealthError(String code, String message) {
                progress.setVisibility(View.GONE);
                retry.setVisibility(View.VISIBLE);
                super.onHealthError(code, message);
            }
        });
    }

    private void show(List<ApiModels.Checkin> checkins) {
        empty.setVisibility(checkins.isEmpty() ? View.VISIBLE : View.GONE);
        chartSection.setVisibility(checkins.isEmpty() ? View.GONE : View.VISIBLE);
        chart.setCheckins(checkins);

        String[] labels = getResources().getStringArray(R.array.side_effects_display);
        list.removeAllViews();
        for (ApiModels.Checkin c : checkins) {
            ViewGroup card = (ViewGroup) getLayoutInflater().inflate(R.layout.item_checkin, list, false);
            ((TextView) card.findViewById(R.id.textDate)).setText(ApiDates.display(this, c.date));
            ((TextView) card.findViewById(R.id.textEffects)).setText(describe(c.sideEffects, labels));
            list.addView(card);
        }
    }

    private String describe(List<String> effects, String[] labels) {
        if (effects == null || effects.isEmpty()) {
            return getString(R.string.no_side_effect);
        }
        StringBuilder sb = new StringBuilder();
        for (String e : effects) {
            int i = Choices.indexOf(Choices.SIDE_EFFECTS, e);
            if (sb.length() > 0) sb.append(" · ");
            sb.append(i >= 0 ? labels[i] : e);
        }
        return sb.toString();
    }
}
