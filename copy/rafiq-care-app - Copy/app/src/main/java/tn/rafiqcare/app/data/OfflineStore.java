package tn.rafiqcare.app.data;

import android.content.Context;

import com.google.gson.Gson;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Copie locale pour la lecture hors ligne : l'annuaire et les fiches déjà ouvertes, en JSON, dans le
 * dossier privé de l'application. AUCUNE donnée de santé n'est stockée ici. Tout est effacé à la
 * déconnexion (voir TokenStore.clear), car les fiches lues peuvent révéler un centre d'intérêt.
 */
public final class OfflineStore {

    private static final String DIRECTORY = "directory";
    private static final String SHEET_PREFIX = "sheet_";
    private static File folder;

    private OfflineStore() {}

    public static synchronized void init(Context context) {
        folder = new File(context.getFilesDir(), "offline");
    }

    // ------------------------------------------------------------------ Annuaire (M6)

    public static void saveDirectory(List<ApiModels.Organisation> organisations) {
        write(DIRECTORY, organisations.toArray(new ApiModels.Organisation[0]));
    }

    /** null si l'annuaire n'a jamais été téléchargé. */
    public static ApiModels.Organisation[] directory() {
        return read(DIRECTORY, ApiModels.Organisation[].class);
    }

    /** Date de la dernière mise à jour de l'annuaire, en millisecondes. */
    public static long directorySavedAt() {
        return file(DIRECTORY).lastModified();
    }

    // ------------------------------------------------------------------ Fiches consultées (M4)

    public static void saveSheet(ApiModels.KbItem item) {
        write(SHEET_PREFIX + item.contentId, item);
    }

    public static ApiModels.KbItem sheet(String contentId) {
        return read(SHEET_PREFIX + contentId, ApiModels.KbItem.class);
    }

    /** Une fiche retirée ou expirée côté serveur ne doit plus être lisible hors ligne. */
    public static synchronized void removeSheet(String contentId) {
        file(SHEET_PREFIX + contentId).delete();
    }

    public static synchronized List<ApiModels.KbItem> sheets() {
        List<ApiModels.KbItem> out = new ArrayList<>();
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().startsWith(SHEET_PREFIX)) {
                    ApiModels.KbItem item = read(f, ApiModels.KbItem.class);
                    if (item != null) {
                        out.add(item);
                    }
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------

    public static synchronized void clear() {
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                f.delete();
            }
        }
    }

    private static File file(String name) {
        return new File(folder, name + ".json");
    }

    private static synchronized void write(String name, Object value) {
        folder.mkdirs();
        File target = file(name);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8)) {
            new Gson().toJson(value, w);
        } catch (IOException e) {
            target.delete(); // mieux vaut pas de copie qu'une copie incomplète
        }
    }

    private static <T> T read(String name, Type type) {
        return read(file(name), type);
    }

    private static synchronized <T> T read(File f, Type type) {
        if (!f.exists()) {
            return null;
        }
        try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(r, type);
        } catch (Exception e) {
            return null; // fichier illisible : on fait comme s'il n'existait pas
        }
    }
}
