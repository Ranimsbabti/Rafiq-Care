package tn.rafiqcare.app.data;

import android.content.Context;
import android.text.format.DateUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Dates « yyyy-MM-dd » échangées avec l'API. Locale.US est volontaire : avec la langue de
 * l'interface, un téléphone en arabe pourrait envoyer des chiffres que l'API ne lit pas.
 */
public final class ApiDates {

    private ApiDates() {}

    /** Aujourd'hui en UTC, comme l'API : sinon un bilan saisi juste après minuit serait « dans le futur ». */
    public static String todayUtc() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date());
    }

    /** month va de 0 à 11, comme dans Calendar et DatePickerDialog. */
    public static String of(int year, int month, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day);
    }

    /** Midi, heure du téléphone, le jour donné : le jour ne change pas quel que soit le fuseau. */
    public static Calendar toCalendar(String isoDate) {
        Calendar c = Calendar.getInstance();
        try {
            c.setTime(new SimpleDateFormat("yyyy-MM-dd HH", Locale.US).parse(isoDate + " 12"));
        } catch (ParseException e) {
            throw new IllegalArgumentException("Date invalide : " + isoDate, e);
        }
        return c;
    }

    /** Date et heure UTC de l'API ("2026-12-26T00:05:00.123Z") affichées à l'heure du téléphone. */
    public static String displayDateTime(Context context, String isoUtc) {
        if (isoUtc == null) {
            return "–";
        }
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            long millis = f.parse(isoUtc.substring(0, 16)).getTime();
            return DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_DATE
                    | DateUtils.FORMAT_SHOW_YEAR | DateUtils.FORMAT_SHOW_TIME);
        } catch (ParseException e) {
            return isoUtc;
        }
    }

    /** Date affichée dans la langue de l'interface. */
    public static String display(Context context, String isoDate) {
        return isoDate == null ? "–"
                : android.text.format.DateFormat.getMediumDateFormat(context).format(toCalendar(isoDate).getTime());
    }
}
