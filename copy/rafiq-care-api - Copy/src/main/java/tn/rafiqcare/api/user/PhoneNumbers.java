package tn.rafiqcare.api.user;

import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.error.ApiException;

import java.util.regex.Pattern;

/** Normalise un numéro tunisien en +216XXXXXXXX pour que le hash soit toujours le même. */
public final class PhoneNumbers {

    private static final Pattern FULL = Pattern.compile("^\\+216\\d{8}$");
    private static final Pattern NO_PLUS = Pattern.compile("^216\\d{8}$");
    private static final Pattern LOCAL = Pattern.compile("^\\d{8}$");

    private PhoneNumbers() {}

    public static String normalize(String raw) {
        String s = raw == null ? "" : raw.replaceAll("[\\s.\\-()]", "");
        if (FULL.matcher(s).matches()) return s;
        if (NO_PLUS.matcher(s).matches()) return "+" + s;
        if (LOCAL.matcher(s).matches()) return "+216" + s;
        throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHONE",
                "Numéro de téléphone invalide (format attendu : 8 chiffres ou +216XXXXXXXX).");
    }
}
