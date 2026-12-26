package tn.rafiqcare.app.ui;

import android.widget.CheckBox;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/** Groupe de cases à cocher construit à partir d'une liste de valeurs et de leurs libellés traduits. */
final class CheckboxGroup {

    private final String[] values;
    private final CheckBox[] boxes;

    /**
     * @param exclusive valeur qui décoche toutes les autres (« Je préfère ne pas répondre »), ou null
     */
    CheckboxGroup(LinearLayout container, String[] values, String[] labels, String exclusive) {
        this.values = values;
        this.boxes = new CheckBox[values.length];
        for (int i = 0; i < values.length; i++) {
            CheckBox box = new CheckBox(container.getContext());
            box.setText(labels[i]);
            box.setMinHeight(Math.round(48 * container.getResources().getDisplayMetrics().density));
            boxes[i] = box;
            container.addView(box, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        if (exclusive != null) {
            for (int i = 0; i < values.length; i++) {
                boolean isExclusive = exclusive.equals(values[i]);
                boxes[i].setOnCheckedChangeListener((b, checked) -> {
                    if (checked) {
                        uncheckWhere(exclusive, !isExclusive);
                    }
                });
            }
        }
    }

    private void uncheckWhere(String exclusive, boolean uncheckExclusive) {
        for (int i = 0; i < values.length; i++) {
            if (exclusive.equals(values[i]) == uncheckExclusive) {
                boxes[i].setChecked(false);
            }
        }
    }

    ArrayList<String> getSelected() {
        ArrayList<String> out = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            if (boxes[i].isChecked()) {
                out.add(values[i]);
            }
        }
        return out;
    }

    void setSelected(List<String> selected) {
        for (int i = 0; i < values.length; i++) {
            boxes[i].setChecked(selected != null && selected.contains(values[i]));
        }
    }
}
