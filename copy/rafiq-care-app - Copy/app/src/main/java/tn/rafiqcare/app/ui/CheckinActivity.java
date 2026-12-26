package tn.rafiqcare.app.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;

/** M3 : nouveau bilan (date + effets ressentis). Ne rien cocher est permis : « aucun effet ». */
public class CheckinActivity extends AppCompatActivity {

    private static final String STATE_DATE = "date";
    private static final String STATE_EFFECTS = "effects";

    private Button pickDate;
    private Button save;
    private ProgressBar progress;
    private CheckboxGroup effects;
    private String date;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkin);
        pickDate = findViewById(R.id.btnDate);
        save = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);
        effects = new CheckboxGroup(findViewById(R.id.groupEffects), Choices.SIDE_EFFECTS,
                getResources().getStringArray(R.array.side_effects_display), null);

        if (savedInstanceState != null) {
            showDate(savedInstanceState.getString(STATE_DATE));
            effects.setSelected(savedInstanceState.getStringArrayList(STATE_EFFECTS));
        } else {
            showDate(ApiDates.todayUtc());
        }
        pickDate.setOnClickListener(v -> openCalendar());
        save.setOnClickListener(v -> save());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DATE, date);
        outState.putStringArrayList(STATE_EFFECTS, effects.getSelected());
    }

    private void showDate(String isoDate) {
        date = isoDate;
        pickDate.setText(getString(R.string.checkin_date, ApiDates.display(this, isoDate)));
    }

    private void openCalendar() {
        Calendar c = ApiDates.toCalendar(date);
        DatePickerDialog dialog = new DatePickerDialog(this,
                (picker, year, month, day) -> showDate(ApiDates.of(year, month, day)),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(ApiDates.toCalendar(ApiDates.todayUtc()).getTimeInMillis());
        dialog.show();
    }

    private void save() {
        ApiModels.Checkin c = new ApiModels.Checkin();
        c.date = date;
        c.sideEffects = effects.getSelected();
        setLoading(true);
        ApiClient.get().addCheckin(c).enqueue(new HealthCallback<ApiModels.Checkin>(this) {
            @Override
            public void onSuccess(ApiModels.Checkin body) {
                Toast.makeText(CheckinActivity.this, R.string.saved, Toast.LENGTH_SHORT).show();
                startActivity(new Intent(CheckinActivity.this, CheckinHistoryActivity.class));
                finish();
            }

            @Override
            void onHealthError(String code, String message) {
                setLoading(false);
                super.onHealthError(code, message);
            }
        });
    }

    private void setLoading(boolean loading) {
        save.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
