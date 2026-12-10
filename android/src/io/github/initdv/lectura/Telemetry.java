package io.github.initdv.lectura;

import android.os.Build;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Données d’usage anonymes pour améliorer Lectura.
 * Désactivé par défaut : rien n’est enregistré sans l’accord de l’utilisateur, et rien n’est envoyé
 * tant qu’aucun serveur de collecte n’est configuré (ENDPOINT). Jamais de texte saisi, de nom de projet,
 * de nom de fichier ni de message d’erreur : seulement des noms d’événements et des durées.
 */
final class Telemetry {
    static final String SETTING = "partageDonnees";
    /** Serveur de collecte. Vide tant qu’il n’est pas défini : les événements restent sur l’appareil. */
    static final String ENDPOINT = "";
    private static final String FILE = "usage.jsonl";
    private static final int MAX_LINES = 500, BATCH = 200;
    private final Library db;
    private final File file;
    private final String version;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "lectura-usage");
        t.setDaemon(true);
        return t;
    });

    Telemetry(Library db, File dir, String version) {
        this.db = db;
        this.file = new File(dir, FILE);
        this.version = version;
    }

    boolean enabled() { return db.settings.optBoolean(SETTING); }

    void enable(boolean on) { db.set(SETTING, on); }

    /** Enregistre un événement si l’utilisateur l’a accepté. Les paires clé/valeur ne contiennent que des libellés techniques. */
    void event(String name, String... pairs) {
        if (!enabled()) return;
        JSONObject e = new JSONObject();
        try {
            e.put("t", System.currentTimeMillis()).put("e", name).put("v", version)
                .put("sdk", Build.VERSION.SDK_INT).put("id", installId());
            for (int i = 0; i + 1 < pairs.length; i += 2) e.put(pairs[i], pairs[i + 1]);
        } catch (JSONException ex) {
            return;
        }
        String line = e.toString();
        io.execute(() -> append(line));
    }

    private String installId() {
        String id = db.settings.optString("idAnonyme");
        if (id.isEmpty()) {
            id = UUID.randomUUID().toString();
            db.set("idAnonyme", id);
        }
        return id;
    }

    /** Dernières lignes enregistrées, pour que l’utilisateur voie ce qui est gardé. */
    List<String> recent(int max) {
        List<String> lines = readAll();
        return lines.subList(Math.max(0, lines.size() - max), lines.size());
    }

    /** Efface les données locales et l’identifiant anonyme. */
    void clear() {
        db.set("idAnonyme", "");
        io.execute(() -> file.delete());
    }

    /** Envoie un lot au serveur, seulement si l’accord existe et si un serveur est configuré. */
    void flush() {
        if (ENDPOINT.isEmpty() || !enabled()) return;
        io.execute(this::send);
    }

    private void append(String line) {
        try {
            Files.write(file.toPath(), (line + "\n").getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            if (file.length() > 256 * 1024) rewrite(readAll());
        } catch (IOException ignored) {
            // Une écriture manquée ne doit jamais gêner l’usage de l’application.
        }
    }

    private List<String> readAll() {
        List<String> out = new ArrayList<>();
        if (!file.isFile()) return out;
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                if (!line.isEmpty()) out.add(line);
            }
        } catch (IOException ignored) {
            return out;
        }
        return out.size() > MAX_LINES ? new ArrayList<>(out.subList(out.size() - MAX_LINES, out.size())) : out;
    }

    private void rewrite(List<String> lines) throws IOException {
        Files.write(file.toPath(), (String.join("\n", lines) + (lines.isEmpty() ? "" : "\n")).getBytes(StandardCharsets.UTF_8));
    }

    private void send() {
        List<String> lines = readAll();
        if (lines.isEmpty()) return;
        List<String> batch = lines.subList(0, Math.min(BATCH, lines.size()));
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(ENDPOINT).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/x-ndjson");
            c.setRequestProperty("User-Agent", "Lectura-Android/" + version);
            try (OutputStream out = c.getOutputStream()) {
                out.write((String.join("\n", batch) + "\n").getBytes(StandardCharsets.UTF_8));
            }
            int code = c.getResponseCode();
            if (code >= 200 && code < 300) rewrite(new ArrayList<>(lines.subList(batch.size(), lines.size())));
        } catch (IOException ignored) {
            // Réessayé au prochain lancement.
        }
    }

    void close() { io.shutdown(); }
}
