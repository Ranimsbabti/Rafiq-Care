package tn.rafiqcare.app.ui;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiModels;

/** Bulles du chat. Les services d'aide passent toujours juste sous le texte, avant tout le reste. */
final class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.Holder> {

    interface OnRate {
        void rate(ChatEntry entry, int rating);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView text;
        /** Absents de la bulle de l'utilisatrice. */
        final LinearLayout extras;
        final View ratingSection;
        final RatingBar rating;

        Holder(View view) {
            super(view);
            text = view.findViewById(R.id.textMessage);
            extras = view.findViewById(R.id.extras);
            ratingSection = view.findViewById(R.id.ratingSection);
            rating = view.findViewById(R.id.rating);
        }
    }

    private static final int USER = 0;
    private static final int BOT = 1;

    private final List<ChatEntry> entries = new ArrayList<>();
    private final OnRate onRate;

    ChatAdapter(OnRate onRate) {
        this.onRate = onRate;
    }

    void setEntries(List<ChatEntry> newEntries) {
        entries.clear();
        entries.addAll(newEntries);
        notifyDataSetChanged();
    }

    void add(ChatEntry entry) {
        entries.add(entry);
        notifyDataSetChanged();
    }

    void remove(ChatEntry entry) {
        entries.remove(entry);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    @Override
    public int getItemViewType(int position) {
        return entries.get(position).fromUser ? USER : BOT;
    }

    @Override
    public Holder onCreateViewHolder(ViewGroup parent, int viewType) {
        int layout = viewType == USER ? R.layout.item_message_user : R.layout.item_message_bot;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(Holder holder, int position) {
        ChatEntry e = entries.get(position);
        holder.text.setText(e.text);
        if (e.fromUser) {
            return;
        }
        holder.extras.removeAllViews();
        for (ApiModels.Organisation o : e.help) {
            addHelp(holder.extras, o);
        }
        if (e.distress || e.notSent) {
            addButton(holder.extras, R.string.chat_all_help, v -> openHelp(v.getContext()));
        }
        for (ApiModels.KbItem sheet : e.sheets) {
            addSheet(holder.extras, sheet);
        }

        // Pas de note sous un message de détresse : ce n'est pas le moment de demander un avis.
        boolean canRate = e.messageId != null && !e.distress;
        holder.ratingSection.setVisibility(canRate ? View.VISIBLE : View.GONE);
        holder.rating.setOnRatingBarChangeListener(null); // la vue est réutilisée d'une bulle à l'autre
        holder.rating.setRating(e.rating);
        if (canRate) {
            holder.rating.setOnRatingBarChangeListener((bar, value, fromUser) -> {
                int note = Math.round(value);
                if (fromUser && note >= 1) {
                    onRate.rate(e, note);
                } else if (fromUser) {
                    bar.setRating(e.rating); // la note va de 1 à 5 : zéro n'existe pas
                }
            });
        }
    }

    private static void addHelp(LinearLayout parent, ApiModels.Organisation o) {
        View card = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_help, parent, false);
        TextView name = card.findViewById(R.id.textTitle);
        name.setText(o.orgName);
        Button call = card.findViewById(R.id.btnCall);
        if (Dialer.hasNumber(o.contactPhone)) {
            call.setText(parent.getContext().getString(R.string.chat_call, Dialer.display(o.contactPhone)));
            call.setOnClickListener(v -> Dialer.dial(v.getContext(), o.contactPhone));
        } else {
            call.setVisibility(View.GONE);
        }
        parent.addView(card);
    }

    private static void addSheet(LinearLayout parent, ApiModels.KbItem sheet) {
        Button b = addButton(parent, R.string.chat_open_sheet, v -> v.getContext().startActivity(
                new Intent(v.getContext(), KbDetailActivity.class)
                        .putExtra(KbDetailActivity.EXTRA_ID, sheet.contentId)));
        if (sheet.title != null) {
            b.setText(sheet.title);
        }
    }

    private static Button addButton(LinearLayout parent, int text, View.OnClickListener onClick) {
        Button b = new Button(parent.getContext());
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(onClick);
        parent.addView(b, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return b;
    }

    private static void openHelp(Context context) {
        context.startActivity(new Intent(context, DirectoryActivity.class)
                .putExtra(DirectoryActivity.EXTRA_SERVICE, "Psychological"));
    }
}
