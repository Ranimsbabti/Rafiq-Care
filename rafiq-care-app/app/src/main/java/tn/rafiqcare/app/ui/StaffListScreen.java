package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import tn.rafiqcare.app.R;

/** Liste de l'équipe : un titre, jusqu'à deux filtres, un bouton facultatif et des cartes. */
abstract class StaffListScreen extends StaffScreen {

    interface RowMaker<T> {
        CardAdapter.Row make(T item);
    }

    private final CardAdapter adapter = new CardAdapter();
    private final Spinner[] spinners = new Spinner[2];
    private final TextView[] spinnerLabels = new TextView[2];
    private final String[][] values = new String[2][];
    /** Filtres du dernier chargement. */
    private final int[] shown = {0, 0};
    private Button extra;
    private Button retry;
    private TextView info;
    private ProgressBar progress;
    /** Une réponse en retard, demandée avant un changement de filtre, est ignorée. */
    private int loadNumber;

    /** Titre, explication et filtres. */
    protected abstract void setUp();

    /** Appelle showAll(...) avec les filtres en cours. */
    protected abstract void load();

    @Override
    protected final void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_list);
        spinners[0] = findViewById(R.id.spinnerFirst);
        spinners[1] = findViewById(R.id.spinnerSecond);
        spinnerLabels[0] = findViewById(R.id.labelFirst);
        spinnerLabels[1] = findViewById(R.id.labelSecond);
        extra = findViewById(R.id.btnExtra);
        retry = findViewById(R.id.btnRetry);
        info = findViewById(R.id.textInfo);
        progress = findViewById(R.id.progress);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        retry.setOnClickListener(v -> onReady());
        setUp();
    }

    /** Rechargé à chaque retour sur la liste : la ligne ouverte a pu changer. */
    @Override
    protected final void onReady() {
        for (int i = 0; i < 2; i++) {
            shown[i] = values[i] == null ? 0 : spinners[i].getSelectedItemPosition();
        }
        load();
    }

    protected final void header(int title, int note) {
        setText(R.id.textTitle, getString(title));
        setText(R.id.textNote, getString(note));
    }

    protected final void filter(int index, int label, int all, String[] apiValues, String[] labels, String initial) {
        values[index] = Forms.withFirst(null, apiValues);
        spinnerLabels[index].setText(label);
        spinnerLabels[index].setVisibility(View.VISIBLE);
        spinners[index].setVisibility(View.VISIBLE);
        Forms.fill(spinners[index], Forms.withFirst(getString(all), labels));
        Forms.select(spinners[index], values[index], initial);
        spinners[index].setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Android appelle aussi cette méthode à l'ouverture. On ne recharge que si le filtre
                // a vraiment changé : chaque lecture est inscrite au journal d'accès.
                if (position != shown[index]) {
                    onReady();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    protected final String filterValue(int index) {
        return Forms.selected(spinners[index], values[index]);
    }

    protected final void extraButton(String text, Runnable action) {
        extra.setText(text);
        extra.setVisibility(View.VISIBLE);
        extra.setOnClickListener(v -> action.run());
    }

    protected final <T> void showAll(Call<List<T>> call, RowMaker<T> maker) {
        load(call, body -> show(body, maker));
    }

    protected final <T> void load(Call<T> call, Done<T> done) {
        int number = ++loadNumber;
        retry.setVisibility(View.GONE);
        call(call, body -> {
            if (number == loadNumber) {
                done.run(body);
            }
        }, () -> retry.setVisibility(View.VISIBLE));
    }

    protected final <T> void show(List<T> items, RowMaker<T> maker) {
        info.setText(items.isEmpty() ? getString(R.string.staff_list_empty)
                : getString(R.string.staff_list_count, items.size()));
        List<CardAdapter.Row> rows = new ArrayList<>();
        for (T item : items) {
            rows.add(maker.make(item));
        }
        adapter.setRows(rows);
    }

    @Override
    protected final void loading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
