package tn.rafiqcare.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import tn.rafiqcare.app.R;

/** Liste de cartes cliquables (titre + sous-titre), commune à la bibliothèque et à l'annuaire. */
final class CardAdapter extends RecyclerView.Adapter<CardAdapter.Holder> {

    static final class Row {
        final String title;
        final String subtitle;
        final View.OnClickListener onClick;

        Row(String title, String subtitle, View.OnClickListener onClick) {
            this.title = title;
            this.subtitle = subtitle;
            this.onClick = onClick;
        }
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;

        Holder(View view) {
            super(view);
            title = view.findViewById(R.id.textTitle);
            subtitle = view.findViewById(R.id.textSubtitle);
        }
    }

    private List<Row> rows = new ArrayList<>();

    void setRows(List<Row> rows) {
        this.rows = rows;
        notifyDataSetChanged();
    }

    @Override
    public Holder onCreateViewHolder(ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false));
    }

    @Override
    public void onBindViewHolder(Holder holder, int position) {
        Row row = rows.get(position);
        holder.title.setText(row.title);
        holder.subtitle.setText(row.subtitle);
        holder.itemView.setOnClickListener(row.onClick);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }
}
