package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.StaffChoices;
import tn.rafiqcare.app.data.StaffClient;
import tn.rafiqcare.app.data.StaffModels;

/** B7 : indicateurs regroupés. Un groupe de moins de 5 personnes n'est jamais chiffré. */
public class StaffDashboardActivity extends StaffScreen {

    interface Naming {
        String of(String apiValue);
    }

    private ProgressBar progress;
    private View retry;
    private String small;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_dashboard);
        progress = findViewById(R.id.progress);
        retry = findViewById(R.id.btnRetry);
        retry.setOnClickListener(v -> onReady());
    }

    @Override
    protected void onReady() {
        retry.setVisibility(View.GONE);
        call(StaffClient.get().dashboard(), this::show, () -> retry.setVisibility(View.VISIBLE));
    }

    private void show(StaffModels.Dashboard d) {
        small = getString(R.string.staff_less_than, d.minGroupSize);
        findViewById(R.id.content).setVisibility(View.VISIBLE);
        setText(R.id.textActive, count(d.activeUsersLast30Days));
        setText(R.id.textRegistered, count(d.registeredUsers));
        setText(R.id.textRating, average(d.averageMessageRating));
        setText(R.id.textSatisfaction, average(d.averageSurveySatisfaction));
        bars(R.id.topics, d.topTopics, t -> Labels.topic(this, t));
        bars(R.id.statuses, d.safetyEventsByStatus,
                s -> label(R.array.staff_event_statuses_display, StaffChoices.EVENT_STATUSES, s));
    }

    private String count(StaffModels.Bucket b) {
        return b.hidden || b.count == null ? small : String.valueOf(b.count);
    }

    private String average(StaffModels.Average a) {
        return a.hidden || a.value == null ? small : String.format(Locale.US, "%.1f / 5", a.value);
    }

    /** Une barre par ligne ; le nombre est toujours écrit à côté. */
    private void bars(int containerId, List<StaffModels.Bucket> buckets, Naming naming) {
        LinearLayout container = findViewById(containerId);
        container.removeAllViews();
        long max = 1;
        for (StaffModels.Bucket b : buckets) {
            max = Math.max(max, b.count == null ? 0 : b.count);
        }
        for (StaffModels.Bucket b : buckets) {
            View row = getLayoutInflater().inflate(R.layout.item_staff_bar, container, false);
            TextView name = row.findViewById(R.id.textLabel);
            TextView value = row.findViewById(R.id.textValue);
            ProgressBar bar = row.findViewById(R.id.bar);
            name.setText(naming.of(b.label));
            value.setText(count(b));
            bar.setMax((int) max);
            bar.setProgress(b.hidden || b.count == null ? 0 : b.count.intValue());
            container.addView(row);
        }
    }

    @Override
    protected void loading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
