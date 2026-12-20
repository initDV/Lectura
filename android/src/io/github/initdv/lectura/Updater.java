package io.github.initdv.lectura;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Vérifie la dernière version publiée sur GitHub (release « latest », asset Lectura.apk),
 * puis télécharge et propose l’installation. Rien n’est installé sans l’accord de l’utilisateur.
 */
final class Updater {
    static final String LATEST = "https://api.github.com/repos/initDV/Lectura/releases/latest";
    static final String ASSET = "Lectura.apk";
    static final String LIST = "https://api.github.com/repos/initDV/Lectura/releases?per_page=30";
    static final String PAGE = "https://github.com/initDV/Lectura/releases/latest";

    interface Progress { void update(long done, long total); }

    static final class Release {
        final String version, notes, url;
        final long size;
        Release(String version, String notes, String url, long size) {
            this.version = version;
            this.notes = notes;
            this.url = url;
            this.size = size;
        }
    }

    static String installed(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0";
        }
    }

    /** Comparaison numérique des versions « 1.2.3 » (voir UpdateChoice). Retourne > 0 si a est plus récente que b. */
    static int compare(String a, String b) {
        return UpdateChoice.compare(a, b);
    }

    /** Retourne la version publiée si elle est plus récente, sinon null. Lève une exception si GitHub est injoignable. */
    static Release latest(String installed) throws IOException {
        return latest(installed, false);
    }

    /**
     * prereleases = false : release « latest » seulement (comportement public). true : canal de test (option
     * « Recevoir les pré-versions »), toute release non brouillon portant Lectura.apk et plus récente que installed.
     */
    static Release latest(String installed, boolean prereleases) throws IOException {
        if (prereleases) return latestOnChannel(installed);
        return latestPublic(installed);
    }

    private static Release latestOnChannel(String installed) throws IOException {
        HttpURLConnection c = open(LIST);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        int code = c.getResponseCode();
        if (code != 200) throw new IOException("GitHub " + code);
        JSONArray releases;
        try {
            releases = new JSONArray(read(c.getInputStream()));
        } catch (JSONException e) {
            throw new IOException("Réponse GitHub illisible");
        }
        java.util.List<UpdateChoice.Candidate> candidates = new java.util.ArrayList<>();
        for (int i = 0; i < releases.length(); i++) {
            JSONObject r = releases.optJSONObject(i);
            if (r == null) continue;
            String url = "";
            long size = 0;
            JSONArray assets = r.optJSONArray("assets");
            for (int k = 0; assets != null && k < assets.length(); k++) {
                JSONObject asset = assets.optJSONObject(k);
                if (asset != null && ASSET.equals(asset.optString("name"))) {
                    url = asset.optString("browser_download_url");
                    size = asset.optLong("size");
                }
            }
            candidates.add(new UpdateChoice.Candidate(r.optString("tag_name"), r.optString("body"),
                r.optBoolean("draft", false), r.optBoolean("prerelease", false), url, size));
        }
        UpdateChoice.Candidate chosen = UpdateChoice.pick(candidates, installed, true);
        if (chosen == null) return null;
        return new Release(UpdateChoice.version(chosen.tag), chosen.body, chosen.url, chosen.size);
    }

    private static Release latestPublic(String installed) throws IOException {
        HttpURLConnection c = open(LATEST);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        int code = c.getResponseCode();
        if (code == 404) return null; // Aucune version publiée.
        if (code != 200) throw new IOException("GitHub " + code);
        JSONObject json;
        try {
            json = new JSONObject(read(c.getInputStream()));
        } catch (JSONException e) {
            throw new IOException("Réponse GitHub illisible");
        }
        String tag = json.optString("tag_name").replaceFirst("^v", "");
        if (tag.isEmpty() || compare(tag, installed) <= 0) return null;
        JSONArray assets = json.optJSONArray("assets");
        if (assets == null) return null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset != null && ASSET.equals(asset.optString("name"))) {
                return new Release(tag, json.optString("body"), asset.optString("browser_download_url"), asset.optLong("size"));
            }
        }
        return null;
    }

    /** Nom partagé accepté par SharedMedia : minuscules, chiffres et tirets. */
    static String shareName(Release r) {
        return "lectura-" + r.version.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9.]", "").replace('.', '-') + ".apk";
    }

    /** Télécharge l’APK directement dans le dossier de partage privé, avec progression. Vérifie la taille annoncée par GitHub. */
    static File download(Context c, Release r, Progress progress) throws IOException {
        File dir = Library.dir(c.getCacheDir(), "shares");
        File out = new File(dir, java.util.UUID.randomUUID() + ".apk");
        HttpURLConnection h = open(r.url);
        h.setRequestProperty("Accept", "application/octet-stream");
        long total = r.size > 0 ? r.size : h.getContentLengthLong();
        try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(out)) {
            byte[] buffer = new byte[64 * 1024];
            long done = 0;
            int n;
            while ((n = in.read(buffer)) > 0) {
                o.write(buffer, 0, n);
                done += n;
                progress.update(done, total);
            }
        }
        if (r.size > 0 && out.length() != r.size) {
            out.delete();
            throw new IOException("Téléchargement incomplet");
        }
        return out;
    }

    /** Donne à l’installateur un accès en lecture temporaire au fichier (même mécanisme que le partage). */
    static Intent installIntent(Context c, File apk, Release r) {
        Uri uri = SharedMedia.shareInPlace(c, apk, shareName(r));
        Intent install = new Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        install.setClipData(ClipData.newUri(c.getContentResolver(), "Lectura", uri));
        return install;
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Lectura-Android");
        return c;
    }

    private static String read(InputStream in) throws IOException {
        try (InputStream stream = in) {
            // InputStream.readAllBytes() n'existe pas avant Android 13 : lecture manuelle (minSdk 31).
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = stream.read(buffer)) != -1) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
