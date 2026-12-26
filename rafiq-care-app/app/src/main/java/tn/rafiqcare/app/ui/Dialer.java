package tn.rafiqcare.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.BidiFormatter;
import android.text.TextDirectionHeuristics;
import android.widget.Toast;

import tn.rafiqcare.app.R;

/** Appel d'un service de l'annuaire. */
final class Dialer {

    private Dialer() {}

    static boolean hasNumber(String number) {
        return number != null && !number.trim().isEmpty();
    }

    /** Un numéro se lit toujours de gauche à droite, même quand l'interface est en arabe. */
    static String display(String number) {
        return BidiFormatter.getInstance().unicodeWrap(number, TextDirectionHeuristics.LTR);
    }

    /** Ouvre le clavier d'appel avec le numéro : c'est l'utilisatrice qui lance l'appel. Aucune permission. */
    static void dial(Context context, String number) {
        try {
            context.startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.error_no_phone_app, Toast.LENGTH_LONG).show();
        }
    }
}
