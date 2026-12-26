package tn.rafiqcare.app;

/**
 * Adresse de l'API. UN SEUL endroit à changer.
 * - Téléphone en USB + « adb reverse tcp:8081 tcp:8081 » : http://localhost:8081/
 * - Téléphone en Wi-Fi : http://<IP de ton PC>:8081/   (ex. http://192.168.1.20:8081/)
 * - Émulateur Android Studio : http://10.0.2.2:8081/
 */
public final class ApiConfig {

    private ApiConfig() {}

    public static final String BASE_URL = "http://localhost:8081/";
}
