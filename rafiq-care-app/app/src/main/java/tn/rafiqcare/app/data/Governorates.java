package tn.rafiqcare.app.data;

/** Les 24 gouvernorats (codes ISO 3166-2:TN attendus par l'API). */
public final class Governorates {

    private Governorates() {}

    public static final String[] CODES = {
            "TN-11", "TN-12", "TN-13", "TN-14", "TN-21", "TN-22", "TN-23", "TN-31", "TN-32", "TN-33", "TN-34",
            "TN-41", "TN-42", "TN-43", "TN-51", "TN-52", "TN-53", "TN-61", "TN-71", "TN-72", "TN-73",
            "TN-81", "TN-82", "TN-83"};

    public static final String[] NAMES = {
            "Tunis", "Ariana", "Ben Arous", "La Manouba", "Nabeul", "Zaghouan", "Bizerte", "Béja", "Jendouba",
            "Le Kef", "Siliana", "Kairouan", "Kasserine", "Sidi Bouzid", "Sousse", "Monastir", "Mahdia", "Sfax",
            "Gafsa", "Tozeur", "Kébili", "Gabès", "Médenine", "Tataouine"};

    public static String nameOf(String code) {
        for (int i = 0; i < CODES.length; i++) {
            if (CODES[i].equals(code)) {
                return NAMES[i];
            }
        }
        return code;
    }
}
