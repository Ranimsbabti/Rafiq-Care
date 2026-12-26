package tn.rafiqcare.app.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import tn.rafiqcare.app.R;
import tn.rafiqcare.app.data.ApiModels;

/**
 * Graphique simple, sans bibliothèque externe : une barre par bilan, hauteur = nombre d'effets cochés.
 * Il montre les derniers bilans, du plus ancien au plus récent, dans le sens de lecture de la langue.
 */
public class CheckinChartView extends View {

    private static final int MAX_BARS = 7;

    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axis = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Du plus ancien au plus récent. */
    private final List<ApiModels.Checkin> shown = new ArrayList<>();

    public CheckinChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        // Couleurs du thème : le graphique suit aussi le mode sombre.
        bar.setColor(themeColor(android.R.attr.colorPrimary));
        text.setColor(themeColor(android.R.attr.textColorSecondary));
        axis.setColor(themeColor(android.R.attr.textColorSecondary));
        axis.setStrokeWidth(px(TypedValue.COMPLEX_UNIT_DIP, 1));
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(px(TypedValue.COMPLEX_UNIT_SP, 12)); // sp : suit la taille de texte du téléphone
    }

    private int themeColor(int attribute) {
        TypedArray a = getContext().obtainStyledAttributes(new int[]{attribute});
        int color = a.getColor(0, 0xFF777777);
        a.recycle();
        return color;
    }

    private float px(int unit, float value) {
        return TypedValue.applyDimension(unit, value, getResources().getDisplayMetrics());
    }

    /** @param newestFirst liste telle que rendue par l'API */
    public void setCheckins(List<ApiModels.Checkin> newestFirst) {
        shown.clear();
        for (int i = Math.min(MAX_BARS, newestFirst.size()) - 1; i >= 0; i--) {
            shown.add(newestFirst.get(i));
        }
        // Le détail lu par TalkBack est dans la liste située sous le graphique.
        setContentDescription(getContext().getString(R.string.chart_description, shown.size()));
        invalidate();
    }

    private static int count(ApiModels.Checkin c) {
        return c.sideEffects == null ? 0 : c.sideEffects.size();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (shown.isEmpty()) {
            return;
        }
        int max = 1;
        for (ApiModels.Checkin c : shown) {
            max = Math.max(max, count(c));
        }
        float line = text.getTextSize() * 1.5f;
        float left = getPaddingLeft();
        float right = getWidth() - getPaddingRight();
        float top = getPaddingTop() + line;                       // place du nombre au-dessus des barres
        float base = getHeight() - getPaddingBottom() - line;     // place de la date sous l'axe
        float slot = (right - left) / shown.size();
        float barWidth = Math.min(slot * 0.55f, px(TypedValue.COMPLEX_UNIT_DIP, 36));
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;

        for (int i = 0; i < shown.size(); i++) {
            ApiModels.Checkin c = shown.get(i);
            int n = count(c);
            float center = left + slot * ((rtl ? shown.size() - 1 - i : i) + 0.5f);
            float barTop = base - (base - top) * n / max;
            canvas.drawRect(center - barWidth / 2, barTop, center + barWidth / 2, base, bar);
            canvas.drawText(String.valueOf(n), center, barTop - line * 0.25f, text);
            // "2026-12-25" -> "25/12"
            canvas.drawText(c.date.substring(8, 10) + "/" + c.date.substring(5, 7), center, base + line * 0.9f, text);
        }
        canvas.drawLine(left, base, right, base, axis);
    }
}
