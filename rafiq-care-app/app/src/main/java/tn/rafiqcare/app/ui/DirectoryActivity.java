package tn.rafiqcare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiCallback;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.data.Choices;
import tn.rafiqcare.app.data.Governorates;
import tn.rafiqcare.app.data.OfflineStore;

/**
 * M6 : annuaire. Il est téléchargé en entier puis filtré sur le téléphone : les filtres marchent
 * donc aussi sans réseau.
 */
public class DirectoryActivity extends AppCompatActivity {

    /** Facultatif : type de service présélectionné (valeur de l'API). */
    public static final String EXTRA_SERVICE = "service_type";

    private Spinner governorate;
    private Spinner serviceType;
    private TextView info;
    private Button retry;
    private ProgressBar progress;
    private final CardAdapter adapter = new CardAdapter();

    /** null tant que rien n'est chargé. */
    private List<ApiModels.Organisation> all;
    private boolean offline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_directory);
        governorate = findViewById(R.id.spinnerGovernorate);
        serviceType = findViewById(R.id.spinnerService);
        info = findViewById(R.id.textInfo);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        Forms.fill(governorate, Forms.withFirst(getString(R.string.all_governorates), Governorates.NAMES));
        Forms.fill(serviceType, Forms.withFirst(getString(R.string.all_services),
                getResources().getStringArray(R.array.service_types_display)));
        if (savedInstanceState == null) {
            Forms.select(serviceType, Forms.withFirst(null, Choices.SERVICE_TYPES),
                    getIntent().getStringExtra(EXTRA_SERVICE));
        }
        AdapterView.OnItemSelectedListener onFilter = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        governorate.setOnItemSelectedListener(onFilter);
        serviceType.setOnItemSelectedListener(onFilter);
        retry.setOnClickListener(v -> load());
        load();
    }

    private void load() {
        retry.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        ApiClient.get().organisations().enqueue(new ApiCallback<List<ApiModels.Organisation>>(this) {
            @Override
            public void onSuccess(List<ApiModels.Organisation> body) {
                OfflineStore.saveDirectory(body);
                all = body;
                offline = false;
                progress.setVisibility(View.GONE);
                show();
            }

            @Override
            public void onError(String code, String message) {
                progress.setVisibility(View.GONE);
                retry.setVisibility(View.VISIBLE);
                ApiModels.Organisation[] saved = NETWORK.equals(code) ? OfflineStore.directory() : null;
                if (saved != null) {
                    all = Arrays.asList(saved);
                    offline = true;
                    show();
                } else {
                    super.onError(code, message);
                }
            }
        });
    }

    private void show() {
        if (all == null) {
            return;
        }
        int g = governorate.getSelectedItemPosition(); // 0 = tous
        int s = serviceType.getSelectedItemPosition(); // 0 = tous
        List<CardAdapter.Row> rows = new ArrayList<>();
        for (ApiModels.Organisation o : all) {
            if ((g == 0 || Governorates.CODES[g - 1].equals(o.governorate))
                    && (s == 0 || Choices.SERVICE_TYPES[s - 1].equals(o.serviceType))) {
                rows.add(new CardAdapter.Row(o.orgName,
                        Labels.serviceType(this, o.serviceType) + " · " + Governorates.nameOf(o.governorate),
                        v -> startActivity(new Intent(this, OrganisationActivity.class)
                                .putExtra(OrganisationActivity.EXTRA_JSON, new Gson().toJson(o)))));
            }
        }
        adapter.setRows(rows);

        String count = rows.isEmpty() ? getString(R.string.directory_empty)
                : getString(R.string.directory_count, rows.size());
        info.setText(offline ? getString(R.string.directory_offline, DateUtils.formatDateTime(this,
                OfflineStore.directorySavedAt(), DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_YEAR))
                + "\n" + count : count);
    }
}
