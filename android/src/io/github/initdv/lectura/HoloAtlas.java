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
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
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
    /** Identifiant d’hologramme (comme dans le ZIP du domaine) et nom de miniature publié dans le catalogue. */
    private static final Pattern HOLOGRAM_ID = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    private static final Pattern THUMB = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,120}\\.png");
    /** Plafonds : un fichier publié plus gros que cela est ignoré ; un catalogue ne dépasse pas 1000 entrées. */
    static final long MAX_ASSET = 4L * 1024 * 1024;
    /** Une miniature publiée fait quelques dizaines de ko ; au-delà, le fichier est refusé. */
    static final long MAX_THUMB = 2L * 1024 * 1024;
    static final int MAX_HOLOGRAMS = 1000;

    enum State { NOT_INSTALLED, INSTALLED, UPDATE }

    /** Fichier publié à côté d’un domaine (icône, catalogue, miniatures) : taille et SHA-256 vérifiés avant usage. */
    static final class Asset {
        final String url, sha256;
        final long size;

        Asset(String url, String sha256, long size) {
            this.url = url; this.sha256 = sha256; this.size = size;
        }
    }

    /** Hologramme d’un catalogue publié. {@code thumb} : nom du fichier de miniature dans le ZIP des miniatures. */
    static final class Hologram {
        final String id, title, thumb;

        Hologram(String id, String title, String thumb) {
            this.id = id; this.title = title; this.thumb = thumb;
        }
    }

    /** Une entrée de l’index : un domaine publié, dans une version précise. */
    static final class Pack {
        final String domainId, slug, title, version, url, sha256;
        final long size;
        final int count;
        /** Fichiers optionnels publiés avec le domaine ; null si absents ou invalides. */
        Asset icon, catalog, miniatures;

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
                pack.icon = asset(p.optJSONObject("icon"));
                pack.catalog = asset(p.optJSONObject("catalog"));
                pack.miniatures = asset(p.optJSONObject("miniatures"));
                out.add(pack);
            }
            return out;
        } catch (org.json.JSONException e) {
            throw new IOException("Index HOLO illisible.", e);
        }
    }

    /** Fichier optionnel publié avec un domaine. Absent, hors de la release d’origine ou trop gros : ignoré. */
    static Asset asset(JSONObject o) {
        if (o == null) return null;
        String url = o.optString("url");
        String sha = o.optString("sha256").toLowerCase(Locale.ROOT);
        long size = o.optLong("size_bytes");
        if (!url.startsWith(PACK_PREFIX) || !SHA.matcher(sha).matches() || size <= 0 || size > MAX_ASSET) return null;
        return new Asset(url, sha, size);
    }

    /** Catalogue d’un domaine (schéma 1). Une entrée invalide refuse tout le catalogue. */
    static List<Hologram> parseCatalog(byte[] bytes, String domainId) throws IOException {
        try {
            JSONObject o = new JSONObject(new String(bytes, "UTF-8"));
            if (o.optInt("schema_version", -1) != 1 || !domainId.equals(o.optString("domain_id"))) {
                throw new IOException("Catalogue HOLO : schéma ou domaine inattendu.");
            }
            JSONArray list = o.optJSONArray("holograms");
            if (list == null || list.length() == 0 || list.length() > MAX_HOLOGRAMS) {
                throw new IOException("Catalogue HOLO : liste vide ou trop longue.");
            }
            List<Hologram> out = new ArrayList<>();
            Set<String> ids = new HashSet<>();
            for (int i = 0; i < list.length(); i++) {
                JSONObject h = list.getJSONObject(i);
                String id = h.optString("id"), title = h.optString("title_fr"), thumb = h.optString("thumb");
                if (!HOLOGRAM_ID.matcher(id).matches() || title.isEmpty() || !THUMB.matcher(thumb).matches() || !ids.add(id)) {
                    throw new IOException("Catalogue HOLO : entrée invalide.");
                }
                out.add(new Hologram(id, title, thumb));
            }
            return out;
        } catch (org.json.JSONException e) {
            throw new IOException("Catalogue HOLO illisible.", e);
        }
    }

    /** Hologrammes dont le titre ou l’identifiant contient la recherche, sans accents ni casse. Recherche vide : tous. */
    static List<Hologram> filter(List<Hologram> all, String query) {
        String needle = fold(query);
        List<Hologram> out = new ArrayList<>();
        for (Hologram h : all) {
            if (needle.isEmpty() || fold(h.title).contains(needle) || h.id.contains(needle)) out.add(h);
        }
        return out;
    }

    static String fold(String text) {
        String decomposed = java.text.Normalizer.normalize(text.trim(), java.text.Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    /** Miniatures d’un ZIP par nom de fichier, sans dossier. Le premier fichier de chaque nom est retenu. */
    static Map<String, String> thumbEntries(ZipFile zip) {
        Map<String, String> names = new HashMap<>();
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
            ZipEntry entry = e.nextElement();
            if (entry.isDirectory()) continue;
            String name = entry.getName();
            String base = name.substring(name.lastIndexOf('/') + 1);
            if (!names.containsKey(base)) names.put(base, name);
        }
        return names;
    }

    /** Télécharge un petit fichier publié ; la taille et le SHA-256 doivent correspondre à l’index. */
    static byte[] fetchVerified(Asset asset) throws IOException {
        HttpURLConnection c = open(asset.url, 0);
        try {
            if (c.getResponseCode() != 200) throw new IOException("Réponse " + c.getResponseCode() + " du site de l’Atlas.");
            byte[] bytes;
            try (InputStream in = c.getInputStream()) { bytes = readAtMost(in, (int) asset.size); }
            if (bytes.length != asset.size) throw new IOException("Taille incorrecte : fichier refusé.");
            if (!asset.sha256.equals(digest(bytes))) throw new IOException("Empreinte incorrecte : fichier refusé.");
            return bytes;
        } finally {
            c.disconnect();
        }
    }

    /**
     * Fichier publié d’un domaine, gardé à part du pack (qui sert à l’installation). Téléchargé seulement s’il
     * manque, et nommé par son SHA-256 : une version ancienne du même fichier est retirée.
     */
    File cached(Pack p, String kind, Asset asset, String ext) throws IOException {
        File dir = new File(root, "holo-atlas-assets/" + p.slug);
        File file = new File(dir, kind + "-" + asset.sha256 + ext);
        if (file.isFile() && file.length() == asset.size) return file;
        byte[] bytes = fetchVerified(asset);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Stockage HOLO indisponible.");
        File temp = new File(dir, file.getName() + ".part");
        try (OutputStream out = new FileOutputStream(temp)) { out.write(bytes); }
        if (file.exists() && !file.delete()) throw new IOException("Installation impossible.");
        if (!temp.renameTo(file)) throw new IOException("Installation impossible.");
        File[] others = dir.listFiles();
        if (others != null) for (File other : others) if (other.getName().startsWith(kind + "-") && !other.equals(file)) other.delete();
        return file;
    }

    /** Dimensions attendues des miniatures publiées : PNG 240 × 150, avec transparence. */
    static final int THUMB_WIDTH = 240, THUMB_HEIGHT = 150;

    /**
     * En-tête d’un PNG : {largeur, hauteur, type de couleur, 1 si un bloc tRNS est présent}. IOException si ce
     * n’est pas un PNG lisible. Lecture pure, sans décodage : utilisable sur JVM comme dans l’application.
     */
    static int[] pngHeader(byte[] png) throws IOException {
        byte[] signature = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
        if (png.length < 33) throw new IOException("PNG trop court.");
        for (int i = 0; i < 8; i++) if (png[i] != signature[i]) throw new IOException("Signature PNG absente.");
        if (png[12] != 'I' || png[13] != 'H' || png[14] != 'D' || png[15] != 'R') {
            throw new IOException("Premier bloc PNG différent de IHDR.");
        }
        int width = be32(png, 16), height = be32(png, 20);
        int colorType = png[25] & 0xff;
        boolean transparent = false;
        int pos = 8;
        while (pos + 12 <= png.length) {
            int length = be32(png, pos);
            if (length < 0 || pos + 12L + length > png.length) break;
            String type = new String(png, pos + 4, 4, "US-ASCII");
            if (type.equals("tRNS")) transparent = true;
            if (type.equals("IDAT")) break;
            pos += 12 + length;
        }
        return new int[] {width, height, colorType, transparent ? 1 : 0};
    }

    private static int be32(byte[] b, int o) {
        return ((b[o] & 0xff) << 24) | ((b[o + 1] & 0xff) << 16) | ((b[o + 2] & 0xff) << 8) | (b[o + 3] & 0xff);
    }

    /** Vrai si l’en-tête est 240 × 150 et porte une transparence (RGBA, ou palette avec tRNS). */
    static boolean conformingThumb(int[] header) {
        boolean alpha = header[2] == 4 || header[2] == 6 || (header[2] == 3 && header[3] == 1);
        return header[0] == THUMB_WIDTH && header[1] == THUMB_HEIGHT && alpha;
    }

    /**
     * Miniatures du catalogue lues dans le ZIP publié. Chaque entrée est {@code <id>.png} à la racine (un dossier
     * éventuel est toléré). Une miniature absente, trop lourde ou non conforme est omise : l’appelant affiche
     * alors une image de remplacement, jamais un trou.
     */
    static Map<String, byte[]> thumbnails(File zipFile, List<Hologram> items) throws IOException {
        Map<String, byte[]> out = new HashMap<>();
        try (ZipFile zip = new ZipFile(zipFile)) {
            Map<String, String> names = thumbEntries(zip);
            for (Hologram hologram : items) {
                String name = names.get(hologram.thumb);
                if (name == null) continue;
                ZipEntry entry = zip.getEntry(name);
                if (entry == null || entry.getSize() > MAX_THUMB) continue;
                byte[] bytes;
                try (InputStream in = zip.getInputStream(entry)) {
                    bytes = readAtMost(in, (int) MAX_THUMB);
                }
                try {
                    if (conformingThumb(pngHeader(bytes))) out.put(hologram.id, bytes);
                } catch (IOException e) {
                    // Fichier non conforme : omis, l’image de remplacement prend sa place.
                }
            }
        }
        return out;
    }

    static byte[] readFile(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) { return readAtMost(in, (int) file.length()); }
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
        // Avant le ZIP : un échec d’écriture n’installe rien. Sans index lu, rien à enregistrer : pas d’empreinte.
        if (new File(root, "index.json").isFile()) saveInstalledIndex();
        File target = new File(dir, p.version + ".zip");
        if (!temp.renameTo(target)) throw new IOException("Installation impossible.");
        File[] others = dir.listFiles();
        if (others != null) for (File other : others) if (!other.equals(target)) other.delete();
    }

    /**
     * Index sur lequel repose l’installation : copie de l’index affiché (cache), écrite à chaque installation
     * réussie. Le cache est réécrit à chaque lecture de l’index ; cette copie, non.
     */
    void saveInstalledIndex() throws IOException {
        File cache = new File(root, "index.json");
        if (!cache.isFile()) throw new IOException("Index HOLO absent : rien n’est enregistré.");
        byte[] bytes = readFile(cache);
        File temp = new File(root, AtlasEmpreinte.INDEX_NAME + ".part");
        try (OutputStream out = new FileOutputStream(temp)) { out.write(bytes); }
        File target = new File(root, AtlasEmpreinte.INDEX_NAME);
        if (target.isFile() && !target.delete()) throw new IOException("Index HOLO : installation impossible.");
        if (!temp.renameTo(target)) throw new IOException("Index HOLO : installation impossible.");
    }

    /**
     * Empreinte de l’Atlas installé, règle partagée avec le PC : slug/nom des JSON + packs-index.json installé.
     * Vide si aucun index n’est installé, ou si l’empreinte ne peut pas être calculée.
     */
    String installedFingerprint() throws IOException {
        File index = new File(root, AtlasEmpreinte.INDEX_NAME);
        if (!index.isFile()) return "";
        byte[] bytes = readFile(index);
        List<String> slugs = new ArrayList<>();
        for (Pack p : parseIndex(bytes)) slugs.add(p.slug);
        return AtlasEmpreinte.installee(root, slugs, bytes);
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

    static byte[] readAtMost(InputStream in, int limit) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) != -1; ) {
            out.write(buffer, 0, n);
            if (out.size() > limit) throw new IOException("Fichier HOLO trop volumineux.");
        }
        return out.toByteArray();
    }

    static String digest(byte[] bytes) throws IOException {
        try {
            java.security.MessageDigest sha = java.security.MessageDigest.getInstance("SHA-256");
            StringBuilder hex = new StringBuilder();
            for (byte b : sha.digest(bytes)) hex.append(String.format(Locale.ROOT, "%02x", b));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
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
