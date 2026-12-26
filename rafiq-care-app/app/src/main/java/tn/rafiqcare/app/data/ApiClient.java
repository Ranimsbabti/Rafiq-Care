package tn.rafiqcare.app.data;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import tn.rafiqcare.app.ApiConfig;

/** Client HTTP unique. Ajoute automatiquement « Authorization: Bearer <jeton> » quand on est connectée. */
public final class ApiClient {

    private static ApiService service;

    private ApiClient() {}

    /** Réservé aux tests d'interface : remplace l'API par une fausse. null = revenir à la vraie. */
    public static synchronized void replaceForTests(ApiService fake) {
        service = fake;
    }

    public static synchronized ApiService get() {
        if (service == null) {
            OkHttpClient http = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request.Builder builder = chain.request().newBuilder();
                        String token = TokenStore.getToken();
                        if (token != null) {
                            builder.header("Authorization", "Bearer " + token);
                        }
                        return chain.proceed(builder.build());
                    })
                    .build();
            service = new Retrofit.Builder()
                    .baseUrl(ApiConfig.BASE_URL)
                    .client(http)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService.class);
        }
        return service;
    }
}
