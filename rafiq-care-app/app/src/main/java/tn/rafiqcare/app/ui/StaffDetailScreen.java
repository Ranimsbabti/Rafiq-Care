package tn.rafiqcare.app.ui;

import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import tn.rafiqcare.app.R;

/**
 * Détail de l'équipe : des informations, puis les actions permises au rôle pour ce statut. Les actions
 * sont construites par le code, car elles changent après chaque étape (attribuer, résoudre, clore...).
 */
abstract class StaffDetailScreen extends StaffScreen {

    static final String EXTRA_ID = "id";

    private LinearLayout facts;
    private LinearLayout actions;
    private View retry;
    private ProgressBar progress;
    /** Chargé une seule fois : revenir sur l'écran ne doit pas effacer un texte en cours de saisie. */
    private boolean loaded;

    protected abstract void load();

    @Override
    protected final void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_detail);
        facts = findViewById(R.id.facts);
        actions = findViewById(R.id.actions);
        retry = findViewById(R.id.btnRetry);
        progress = findViewById(R.id.progress);
        retry.setOnClickListener(v -> startLoad());
    }

    @Override
    protected final void onReady() {
        if (!loaded) {
            startLoad();
        }
    }

    private void startLoad() {
        retry.setVisibility(View.GONE);
        load();
    }

    protected final void loadFailed() {
        retry.setVisibility(View.VISIBLE);
    }

    protected final String id() {
        return getIntent().getStringExtra(EXTRA_ID);
    }

    /** Vide l'écran avant de le remplir. */
    protected final void begin(String title) {
        loaded = true;
        facts.removeAllViews();
        actions.removeAllViews();
        body(null);
        setText(R.id.textTitle, title);
    }

    protected final void fact(int label, String value) {
        View row = getLayoutInflater().inflate(R.layout.item_fact, facts, false);
        TextView name = row.findViewById(R.id.textLabel);
        TextView text = row.findViewById(R.id.textValue);
        name.setText(label);
        text.setText(orDash(value));
        facts.addView(row);
    }

    protected final void body(String text) {
        findViewById(R.id.textBody).setVisibility(text == null ? View.GONE : View.VISIBLE);
        setText(R.id.textBody, text);
    }

    // ------------------------------------------------------------------ Actions

    protected final void note(int text) {
        note(getString(text));
    }

    protected final void note(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        add(view, 16);
    }

    protected final Button button(int text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        add(b, 8);
        return b;
    }

    /** Liste avec une première ligne vide (firstLabel). Lire le choix avec Forms.selected(s, withFirst(null, ...)). */
    protected final Spinner choice(int label, int firstLabel, String[] labels) {
        Spinner s = new Spinner(this);
        s.setMinimumHeight(px(48));
        Forms.fill(s, Forms.withFirst(getString(firstLabel), labels));
        labelled(label, s);
        return s;
    }

    protected final EditText input(int label, String hint, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(multiline
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(multiline ? 2000 : 10)});
        e.setMinHeight(px(48));
        labelled(label, e);
        return e;
    }

    private void labelled(int label, View field) {
        field.setId(View.generateViewId());
        TextView name = new TextView(this);
        name.setText(label);
        name.setLabelFor(field.getId()); // lu par TalkBack
        add(name, 16);
        add(field, 0);
    }

    private void add(View view, int marginTop) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = px(marginTop);
        actions.addView(view, p);
    }

    private int px(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    /** Pendant un appel, les actions sont désactivées : un double appui n'envoie pas deux fois. */
    @Override
    protected final void loading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        for (int i = 0; i < actions.getChildCount(); i++) {
            actions.getChildAt(i).setEnabled(!loading);
        }
    }
}
