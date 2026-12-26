package tn.rafiqcare.app;

import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import tn.rafiqcare.app.data.ApiClient;
import tn.rafiqcare.app.data.ApiService;

/**
 * Fausse API pour les tests d'interface : ni serveur, ni base, ni réseau. Chaque test dit quoi
 * répondre à quelle méthode d'ApiService, puis vérifie ce que l'écran a envoyé.
 */
final class FakeApi {

    interface Answer {
        /** args : paramètres de la méthode d'ApiService ; le retour est le corps de la réponse. */
        Object to(Object[] args);
    }

    private final Map<String, Answer> answers = new HashMap<>();
    private final Map<String, Object[]> received = new HashMap<>();

    /** À appeler avant d'ouvrir l'écran. */
    void install() {
        ApiClient.replaceForTests((ApiService) Proxy.newProxyInstance(ApiService.class.getClassLoader(),
                new Class<?>[]{ApiService.class}, (proxy, method, args) -> {
                    Answer answer = answers.get(method.getName());
                    if (answer == null) {
                        throw new AssertionError("Appel non prévu par le test : " + method.getName());
                    }
                    received.put(method.getName(), args);
                    return call(answer.to(args));
                }));
    }

    static void uninstall() {
        ApiClient.replaceForTests(null);
    }

    FakeApi on(String method, Answer answer) {
        answers.put(method, answer);
        return this;
    }

    boolean wasCalled(String method) {
        return received.containsKey(method);
    }

    /** Paramètre n° index du dernier appel. */
    @SuppressWarnings("unchecked")
    <T> T sent(String method, int index) {
        if (!wasCalled(method)) {
            throw new AssertionError("L'écran n'a pas appelé " + method);
        }
        return (T) received.get(method)[index];
    }

    /** Un appel Retrofit qui réussit tout de suite, sur le fil principal comme le vrai. */
    @SuppressWarnings("unchecked")
    private static Object call(Object body) {
        return Proxy.newProxyInstance(Call.class.getClassLoader(), new Class<?>[]{Call.class},
                (proxy, method, args) -> {
                    if (!"enqueue".equals(method.getName())) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    Callback<Object> callback = (Callback<Object>) args[0];
                    new Handler(Looper.getMainLooper()).post(() ->
                            callback.onResponse((Call<Object>) proxy, Response.success(body)));
                    return null;
                });
    }
}
