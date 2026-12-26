package tn.rafiqcare.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

/**
 * Stockage du jeton de connexion. Il est chiffré (clé dans le Keystore Android). Si le chiffrement
 * est indisponible, le jeton reste seulement en mémoire (jamais en clair sur le disque).
 */
public final class TokenStore {

    private static final String KEY = "access_token";
    private static SharedPreferences prefs;
    private static String memoryToken;

    private TokenStore() {}

    public static synchronized void init(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            prefs = EncryptedSharedPreferences.create(context, "rafiq_secure", masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            prefs = null;
        }
    }

    public static synchronized String getToken() {
        return prefs != null ? prefs.getString(KEY, null) : memoryToken;
    }

    public static synchronized boolean hasToken() {
        return getToken() != null;
    }

    public static synchronized void save(String token) {
        if (prefs != null) {
            prefs.edit().putString(KEY, token).apply();
        } else {
            memoryToken = token;
        }
    }

    /** Fin de session : oublie le jeton et les copies hors ligne. */
    public static synchronized void clear() {
        OfflineStore.clear();
        memoryToken = null;
        if (prefs != null) {
            prefs.edit().remove(KEY).apply();
        }
    }
}
