package tn.rafiqcare.app.ui;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import tn.rafiqcare.app.data.Choices;

/** Petits outils communs aux formulaires. */
final class Forms {

    private Forms() {}

    static void fill(Spinner spinner, String[] items) {
        Context context = spinner.getContext();
        ArrayAdapter<String> a = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(a);
    }

    /** Copie du tableau avec une première ligne en plus (« Tous », ou null). */
    static String[] withFirst(String first, String[] items) {
        String[] out = new String[items.length + 1];
        out[0] = first;
        System.arraycopy(items, 0, out, 1, items.length);
        return out;
    }

    /** Sélectionne la valeur de l'API ; sans correspondance, on reste sur la première ligne. */
    static void select(Spinner spinner, String[] values, String value) {
        spinner.setSelection(Math.max(0, Choices.indexOf(values, value)));
    }

    static String selected(Spinner spinner, String[] values) {
        return values[spinner.getSelectedItemPosition()];
    }
}
