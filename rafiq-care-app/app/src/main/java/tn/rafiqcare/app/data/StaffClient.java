package tn.rafiqcare.app.data;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import tn.rafiqcare.app.ApiConfig;

/**
 * Session et client HTTP de l'équipe, totalement séparés de ceux des utilisatrices (ApiClient).
 * Le jeton reste SEULEMENT en mémoire : fermer l'application déconnecte l'équipe, car ce compte
 * donne accès aux données de tout le monde.
 */
public final class StaffClient {

    public static final String DATA_STEWARD = "Data steward";
    public static final String CLINICAL_REVIEWER = "Clinical reviewer";
    public static final String SAFETY_REVIEWER = "Safety reviewer";
    public static final String CONTENT_TEAM = "Content team";
    private static final String ADMIN = "Admin";

    private static StaffService service;
    private static volatile StaffModels.Session session;

    private StaffClient() {}

    public static void open(StaffModels.Session s) {
        session = s;
    }

    public static void close() {
        session = null;
    }

    public static boolean isOpen() {
        return session != null;
    }

    public static String staffId() {
        StaffModels.Session s = session;
        return s == null ? null : s.staffId;
    }

    public static String role() {
        StaffModels.Session s = session;
        return s == null ? null : s.role;
    }

    public static boolean isAdmin() {
        return ADMIN.equals(role());
    }

    /** Sert à masquer ce que le rôle ne peut pas utiliser. La vraie vérification est dans l'API. */
    public static boolean can(String... roles) {
        for (String r : roles) {
            if (r.equals(role())) {
                return true;
            }
        }
        return isAdmin();
    }

    public static synchronized StaffService get() {
        if (service == null) {
            OkHttpClient http = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request.Builder builder = chain.request().newBuilder();
                        StaffModels.Session s = session;
                        if (s != null) {
                            builder.header("Authorization", "Bearer " + s.token);
                        }
                        return chain.proceed(builder.build());
                    })
                    .build();
            service = new Retrofit.Builder()
                    .baseUrl(ApiConfig.BASE_URL)
                    .client(http)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(StaffService.class);
        }
        return service;
    }
}
