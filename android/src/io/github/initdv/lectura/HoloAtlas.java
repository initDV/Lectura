package io.github.initdv.lectura;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Atlas HOLO téléchargeable : index publié par le dépôt initDV/atlas, packs ZIP vérifiés par SHA-256
 * avant installation, puis lus hors ligne. Seuls l’index et les téléchargements utilisent le réseau.
 * Les appels bloquants se font hors du fil principal.
 */
final class HoloAtlas {
    static final String INDEX_URL = "https://github.com/initDV/atlas/releases/latest/download/packs-index.json";
    private static final String PACK_PREFIX = "https://github.com/initDV/atlas/releases/";
    private static final Pattern SHA = Pattern.compile("[a-f0-9]{64}");
    private static final Pattern SLUG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    private static final Pattern VERSION = Pattern.compile("[0-9]+(?:\\.[0-9]+)*");
    private static final int INDEX_LIMIT = 256 * 1024;

    enum State { NOT_INSTALLED, INSTALLED, UPDATE }

    /** Une entrée de l’index : un domaine publié, dans une version précise. */
    static final class Pack {
        final String domainId, slug, title, version, url, sha256;
        final long size;
        final int count;

        Pack(String domainId, String slug, String title, String version, String url, String sha256, long size, int count) {
            this.domainId = domainId; this.slug = slug; this.title = title; this.version = version;
            this.url = url; this.sha256 = sha256; this.size = size; this.count = count;
        }
    }

    interface Progress { void update(long done, long total); }

    private final File root;

    HoloAtlas(File filesDir) { root = new File(filesDir, "holo-atlas"); }

    // Activation : un simple fichier témoin, sans réglage supplémentaire.
    boolean enabled() { return new File(root, "enabled").isFile(); }

    void setEnabled(boolean on) throws IOException {
        if (!root.isDirectory() && !root.mkdirs()) throw new IOException("Stockage HOLO indisponible.");
        File flag = new File(root, "enabled");
        if (on) {
            if (!flag.isFile() && !flag.createNewFile()) throw new IOException("Stockage HOLO indisponible.");
        } else if (flag.exists() && !flag.delete()) {
            throw new IOException("Désactivation impossible.");
        }
    }

    /** Lit l’index publié. Refuse tout ce qui ne suit pas le schéma 1 ou sort de la release d’origine. */
    static List<Pack> parseIndex(byte[] bytes) throws IOException {
        try {
            JSONObject index = new JSONObject(new String(bytes, "UTF-8"));
            if (index.optInt("schema_version", -1) != 1) throw new IOException("Index HOLO : version de schéma inconnue.");
            JSONArray list = index.optJSONArray("packs");
            if (list == null || list.length() == 0) throw new IOException("Index HOLO : aucun pack publié.");
            List<Pack> out = new ArrayList<>();
            Set<String> slugs = new HashSet<>();
            for (int i = 0; i < list.length(); i++) {
                JSONObject p = list.getJSONObject(i);
                Pack pack = new Pack(p.optString("domain_id"), p.optString("slug"), p.optString("title_fr"),
                    p.optString("version"), p.optString("url"), p.optString("sha256").toLowerCase(Locale.ROOT),
                    p.optLong("size_bytes"), p.optInt("hologram_count"));
                if (!SLUG.matcher(pack.slug).matches() || !SLUG.matcher(pack.domainId).matches()
                    || !VERSION.matcher(pack.version).matches() || pack.title.isEmpty()
                    || !pack.url.startsWith(PACK_PREFIX) || !pack.url.endsWith(".zip")
                    || !SHA.matcher(pack.sha256).matches() || pack.size <= 0 || pack.count <= 0
                    || !slugs.add(pack.slug)) {
                    throw new IOException("Index HOLO : entrée invalide.");
                }
                out.add(pack);
            }
            return out;
        } catch (org.json.JSONException e) {
            throw new IOException("Index HOLO illisible.", e);
        }
    }

    /** Index récupéré sur le réseau, puis gardé pour l’affichage hors ligne. */
    List<Pack> fetchIndex() throws IOException {
        HttpURLConnection c = open(INDEX_URL, 0);
        try {
            if (c.getResponseCode() != 200) throw new IOException("Index HOLO : réponse " + c.getResponseCode() + ".");
            byte[] bytes;
            try (InputStream in = c.getInputStream()) { bytes = readAtMost(in, INDEX_LIMIT); }
            List<Pack> packs = parseIndex(bytes);
            File cache = new File(root, "index.json");
            if (!root.isDirectory() && !root.mkdirs()) throw new IOException("Stockage HOLO indisponible.");
            try (OutputStream out = new FileOutputStream(cache)) { out.write(bytes); }
            return packs;
        } finally {
            c.disconnect();
        }
    }

    /** Dernier index reçu, lu sans réseau. Vide si l’Atlas n’a jamais été ouvert. */
    List<Pack> cachedIndex() {
        File cache = new File(root, "index.json");
        if (!cache.isFile()) return new ArrayList<>();
        try (InputStream in = new FileInputStream(cache)) { return parseIndex(readAtMost(in, INDEX_LIMIT)); }
        catch (IOException e) { return new ArrayList<>(); }
    }

    /** Version installée d’un domaine, ou vide. Une seule version est gardée par domaine. */
    String installedVersion(Pack p) {
        String[] names = dir(p).list();
        if (names == null) return "";
        for (String name : names) if (name.endsWith(".zip")) return name.substring(0, name.length() - 4);
        return "";
    }

    /** Fichier ZIP installé d’un domaine, ou null. Seul le ZIP installé sert à l’affichage hors ligne. */
    File installedZip(Pack p) {
        String installed = installedVersion(p);
        return installed.isEmpty() ? null : new File(dir(p), installed + ".zip");
    }

    State state(Pack p) {
        String installed = installedVersion(p);
        if (installed.isEmpty()) return State.NOT_INSTALLED;
        return installed.equals(p.version) ? State.INSTALLED : State.UPDATE;
    }

    /**
     * Télécharge le pack, reprend un .part interrompu, vérifie la taille et le SHA-256,
     * puis remplace l’ancienne version. Un pack qui ne correspond pas est supprimé.
     */
    void download(Pack p, Progress progress) throws IOException {
        File dir = dir(p);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Stockage HOLO indisponible.");
        File temp = new File(dir, p.version + ".zip.part");
        long from = temp.length();
        if (from > p.size) { temp.delete(); from = 0; }
        HttpURLConnection c = open(p.url, from);
        try {
            int status = c.getResponseCode();
            boolean resume = status == 206;
            // Un .part déjà complet reçoit 416 : on passe directement à la vérification.
            boolean complete = status == 416 && from == p.size;
            if (complete) {
                // rien à télécharger
            } else if (status == 206) {
                String range = String.valueOf(c.getHeaderField("Content-Range"));
                if (!range.startsWith("bytes " + from + "-")) { temp.delete(); throw new IOException("Reprise invalide : relance le téléchargement."); }
            } else if (status == 200) {
                from = 0;
            } else {
                throw new IOException("Réponse " + status + " du site de l’Atlas.");
            }
            long done = from;
            if (!complete) {
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(temp, resume)) {
                    byte[] buffer = new byte[65536];
                    for (int n; (n = in.read(buffer)) != -1; ) {
                        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Téléchargement annulé.");
                        out.write(buffer, 0, n);
                        done += n;
                        progress.update(done, p.size);
                    }
                }
            }
        } finally {
            c.disconnect();
        }
        if (temp.length() != p.size) {
            temp.delete();
            throw new IOException("Taille du pack incorrecte : relance le téléchargement.");
        }
        if (!p.sha256.equals(digest(temp))) {
            temp.delete();
            throw new IOException("Empreinte incorrecte : pack refusé.");
        }
        File target = new File(dir, p.version + ".zip");
        if (!temp.renameTo(target)) throw new IOException("Installation impossible.");
        File[] others = dir.listFiles();
        if (others != null) for (File other : others) if (!other.equals(target)) other.delete();
    }

    void remove(Pack p) {
        File[] files = dir(p).listFiles();
        if (files != null) for (File f : files) f.delete();
        dir(p).delete();
    }

    private File dir(Pack p) { return new File(root, p.slug); }

    private static HttpURLConnection open(String url, long from) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("Accept-Encoding", "identity");
        if (from > 0) c.setRequestProperty("Range", "bytes=" + from + "-");
        return c;
    }

    private static byte[] readAtMost(InputStream in, int limit) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) != -1; ) {
            out.write(buffer, 0, n);
            if (out.size() > limit) throw new IOException("Index HOLO trop volumineux.");
        }
        return out.toByteArray();
    }

    static String digest(File file) throws IOException {
        try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[65536];
            for (int n; (n = in.read(buffer)) != -1; ) sha.update(buffer, 0, n);
            StringBuilder hex = new StringBuilder();
            for (byte b : sha.digest()) hex.append(String.format(Locale.ROOT, "%02x", b));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }
}
