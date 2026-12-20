package io.github.initdv.lectura;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.Properties;
import java.util.Set;

/**
 * Cerveau sur Android, étape 1 : fichiers épinglés du modèle E5 et du tokenizer, téléchargement repris,
 * SHA-256 vérifiée avant toute installation. Interrupteur éteint par défaut.
 * Pas encore : tokenizer Lectura (attend le fichier de jetons de référence), inférence, index.
 * Sans dépendance hors JDK, pour que les contrôles hôte tournent sans Android.
 */
final class Cerveau {
    static final String SETTING = "cerveauActif";
    static final boolean DEFAULT_ENABLED = false;
    /**
     * Fichiers épinglés comme dans scripts/installer-test.sh du dépôt Cerveau-de-lectura : le modèle est la variante
     * int8 (onnx/model_qint8_avx512_vnni.onnx, 113 Mo), renommée model.onnx en local. Hugging Face est la source d’origine.
     */
    static final String MODEL_REVISION = "6a0d452a575215f80b8f66276dd4ee5d504942c6";
    static final String MODEL_ORIGIN_PATH = "onnx/model_qint8_avx512_vnni.onnx";
    static final String MODEL_SHA256 = "dd476dd0c2514e9b9be83aeb3853fac0763e0bdf4a71645407587d77c48a2d88";
    static final String TOKENIZER_REVISION = MODEL_REVISION;
    static final String TOKENIZER_ORIGIN_PATH = "tokenizer.json";
    static final String TOKENIZER_SHA256 = "0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39";
    /**
     * SHA-256 de l’échantillon d’autocontrôle publié dans la Release brouillon (autocontrole-tokenizer.json).
     * Vide tant que non épinglé : refus. Doit égaler TokenizerAutocontroleData.SAMPLE_SHA256 (généré en CI).
     */
    static final String AUTOCONTROLE_SHA256 = "16911fc3bddce9d5ce8c8a058be0e2cd371277027a00f76261709cecdc7d8ec1";
    /**
     * Adresses sur la Release GitHub de Lectura (miroir des fichiers ci-dessus, mêmes SHA-256). Vides tant que la
     * Release n’est pas publiée : rien n’est téléchargé. Hugging Face n’est pas dans la liste d’hôtes de l’application.
     */
    static final String MODEL_URL = "";
    static final String TOKENIZER_URL = "";
    /** Hôtes autorisés : identique aux voix (VoicePacks). Hugging Face n’y figure pas : décision à prendre. */
    private static final Set<String> HOSTS = Set.of("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com");
    static final String MODEL_NAME = "model.onnx";
    static final String TOKENIZER_NAME = "tokenizer.json";
    static final String MARKER = "installed.properties";

    interface Progress { void update(long done, long total); }

    /** Ouvre une requête GET ; start > 0 demande une reprise (Range). */
    interface Opener { HttpURLConnection open(URL url, long start) throws IOException; }

    private final File root;
    private final Opener opener;

    Cerveau(File root) { this(root, Cerveau::connection); }

    Cerveau(File root, Opener opener) {
        this.root = root;
        this.opener = opener;
    }

    /** Le Cerveau ne sert que si l’interrupteur est allumé ET les fichiers sont installés et vérifiés. */
    static boolean usable(boolean switchOn, boolean installed) { return switchOn && installed; }

    File dir() { return new File(root, "cerveau-e5"); }
    File model() { return new File(dir(), MODEL_NAME); }
    File tokenizer() { return new File(dir(), TOKENIZER_NAME); }
    File marker() { return new File(dir(), MARKER); }

    /** Vrai seulement si les empreintes épinglées sont inscrites et que les tailles correspondent. */
    boolean installed() {
        File m = marker();
        if (!m.isFile() || !model().isFile() || !tokenizer().isFile()) return false;
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(m)) {
            p.load(in);
        } catch (IOException e) {
            return false;
        }
        return MODEL_SHA256.equals(p.getProperty("model_sha256"))
            && TOKENIZER_SHA256.equals(p.getProperty("tokenizer_sha256"))
            && String.valueOf(model().length()).equals(p.getProperty("model_bytes"))
            && String.valueOf(tokenizer().length()).equals(p.getProperty("tokenizer_bytes"));
    }

    /**
     * Null si le tokenizer installé passe l’autocontrôle (chaque encodage de l’échantillon identique à la référence) ;
     * sinon le motif du refus. Un seul ID différent, un échantillon absent ou un fichier illisible = refus.
     */
    String tokenizerRefusal() {
        if (AUTOCONTROLE_SHA256.isEmpty()) return "échantillon d’autocontrôle non épinglé";
        if (!AUTOCONTROLE_SHA256.equals(TokenizerAutocontroleData.SAMPLE_SHA256)) return "échantillon d’autocontrôle différent de l’empreinte épinglée";
        if (!tokenizer().isFile()) return "tokenizer absent";
        try {
            return TokenizerAutocontrole.verify(Tokenizer.load(tokenizer()));
        } catch (IOException | RuntimeException e) {
            return "tokenizer illisible (" + e.getClass().getSimpleName() + ")";
        }
    }

    /** Accès aux fichiers embarqués dans l’APK (AssetManager sur Android ; un dossier en contrôle hôte). */
    interface AssetSource {
        boolean exists(String path);
        long length(String path) throws IOException;
        InputStream open(String path) throws IOException;
    }

    static final String ASSET_MODEL = "cerveau/model.onnx";
    static final String ASSET_TOKENIZER = "cerveau/tokenizer.json";

    /** Vrai si l’APK embarque le modèle, le tokenizer et le fichier de référence de l’autocontrôle. */
    static boolean embarque(AssetSource src) {
        return src.exists(ASSET_MODEL) && src.exists(ASSET_TOKENIZER) && src.exists(VecteursAutocontroleData.ASSET);
    }

    /**
     * Copie le modèle et le tokenizer embarqués dans le stockage privé. Chaque copie est vérifiée (SHA-256 épinglé)
     * avant d’être renommée : une empreinte fausse supprime le fichier partiel et rien n’est marqué installé.
     * Si les fichiers installés passent déjà la vérification, rien n’est recopié. Renvoie null si tout est installé.
     */
    String installerEmbarque(AssetSource src, Progress progress) throws IOException {
        if (!embarque(src)) return "le Cerveau n’est pas embarqué dans cette version";
        if (verifieInstalle()) return null;
        dir().mkdirs();
        copierVerifie(src, ASSET_MODEL, MODEL_SHA256, model(), progress);
        copierVerifie(src, ASSET_TOKENIZER, TOKENIZER_SHA256, tokenizer(), progress);
        writeMarker();
        return null;
    }

    /** Vrai si le modèle et le tokenizer installés ont exactement les empreintes épinglées (relit les fichiers). */
    boolean verifieInstalle() {
        if (!installed()) return false;
        try {
            return MODEL_SHA256.equals(sha256(model())) && TOKENIZER_SHA256.equals(sha256(tokenizer()));
        } catch (IOException e) {
            return false;
        }
    }

    private static void copierVerifie(AssetSource src, String asset, String sha, File target, Progress progress) throws IOException {
        File part = new File(target.getPath() + ".part");
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        long total = src.length(asset);
        long done = 0;
        try (InputStream in = src.open(asset); OutputStream out = new FileOutputStream(part)) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) >= 0; ) {
                digest.update(buf, 0, n);
                out.write(buf, 0, n);
                done += n;
                if (progress != null) progress.update(done, total);
            }
        } catch (IOException | RuntimeException e) {
            part.delete();
            throw e;
        }
        if (!sha.equals(hex(digest.digest()))) {
            part.delete();
            throw new IOException("empreinte SHA-256 de " + asset + " différente de l’empreinte épinglée : rien n’est installé");
        }
        Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    private static String hex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) hex.append(Character.forDigit((b & 255) >>> 4, 16)).append(Character.forDigit(b & 15, 16));
        return hex.toString();
    }

    /** Télécharge et vérifie les fichiers épinglés. Rien n’est marqué installé si une empreinte diffère. */
    void download(Progress progress) throws IOException {
        if (installed()) return;
        if (MODEL_URL.isEmpty() || TOKENIZER_URL.isEmpty()) throw new IOException("Source du Cerveau non publiée : rien n’est téléchargé.");
        fetch(MODEL_URL, MODEL_SHA256, model(), progress);
        fetch(TOKENIZER_URL, TOKENIZER_SHA256, tokenizer(), progress);
        writeMarker();
    }

    /**
     * Télécharge url dans target avec reprise (.part), puis vérifie sha256 avant de renommer.
     * Une empreinte fausse supprime le .part : rien n’est installé. Un fichier déjà bon n’est pas retéléchargé.
     */
    void fetch(String url, String sha, File target, Progress progress) throws IOException {
        if (target.getParentFile() != null) target.getParentFile().mkdirs();
        if (target.isFile() && sha.equals(sha256(target))) return;
        File part = new File(target.getPath() + ".part");
        long start = part.length();
        HttpURLConnection c = opener.open(new URL(url), start);
        try {
            int status = c.getResponseCode();
            if (status == 200) {
                start = 0;
            } else if (status == 206) {
                String range = String.valueOf(c.getHeaderField("Content-Range"));
                if (!range.startsWith("bytes " + start + "-")) throw new IOException("Reprise du téléchargement refusée (Content-Range).");
            } else {
                throw new IOException("Téléchargement : réponse HTTP " + status + ".");
            }
            long remaining = c.getContentLengthLong();
            long total = remaining < 0 ? -1 : start + remaining;
            long done = start;
            progress.update(done, total);
            try (InputStream in = new BufferedInputStream(c.getInputStream());
                 OutputStream out = new FileOutputStream(part, start > 0)) {
                byte[] buf = new byte[65536];
                for (int n; (n = in.read(buf)) >= 0; ) {
                    if (Thread.currentThread().isInterrupted()) throw new IOException("Téléchargement annulé.");
                    out.write(buf, 0, n);
                    done += n;
                    progress.update(done, total);
                }
            }
            if (total >= 0 && done != total) throw new IOException("Téléchargement incomplet : relance l’installation pour reprendre.");
        } finally {
            c.disconnect();
        }
        if (!sha.equals(sha256(part))) {
            part.delete();
            throw new IOException("Empreinte SHA-256 inattendue : fichier refusé, rien n’est installé.");
        }
        Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    private void writeMarker() throws IOException {
        Properties p = new Properties();
        p.setProperty("model_sha256", MODEL_SHA256);
        p.setProperty("tokenizer_sha256", TOKENIZER_SHA256);
        p.setProperty("model_bytes", String.valueOf(model().length()));
        p.setProperty("tokenizer_bytes", String.valueOf(tokenizer().length()));
        try (OutputStream out = new FileOutputStream(marker())) {
            p.store(out, "Cerveau E5 : empreintes vérifiées");
        }
    }

    /**
     * Importe un fichier choisi par l’utilisateur (téléchargé à la main depuis la Release, puis copié sur le téléphone).
     * Le fichier est copié, son SHA-256 calculé, et il n’est installé que s’il correspond au modèle ou au tokenizer
     * épinglés. Une empreinte inconnue est refusée : rien n’est installé. Renvoie null si le fichier est accepté.
     */
    String importer(InputStream source) throws IOException {
        dir().mkdirs();
        File part = new File(dir(), "import.part");
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        try (InputStream in = source; OutputStream out = new FileOutputStream(part)) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) >= 0; ) {
                digest.update(buf, 0, n);
                out.write(buf, 0, n);
            }
        } catch (IOException | RuntimeException e) {
            part.delete();
            throw e;
        }
        StringBuilder hex = new StringBuilder(64);
        for (byte b : digest.digest()) hex.append(Character.forDigit((b & 255) >>> 4, 16)).append(Character.forDigit(b & 15, 16));
        String sha = hex.toString();
        File target;
        if (MODEL_SHA256.equals(sha)) {
            target = model();
        } else if (TOKENIZER_SHA256.equals(sha)) {
            target = tokenizer();
        } else {
            part.delete();
            return "fichier non reconnu : son empreinte SHA-256 ne correspond à aucun fichier du Cerveau";
        }
        Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        if (model().isFile() && tokenizer().isFile()
            && MODEL_SHA256.equals(sha256(model())) && TOKENIZER_SHA256.equals(sha256(tokenizer()))) {
            writeMarker();
        }
        return null;
    }

    /** Supprime les fichiers installés et les téléchargements partiels. Le journal n’est pas touché ici. */
    void remove() { erase(dir()); }

    private static void erase(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File child : children) erase(child);
        f.delete();
    }

    static String sha256(File f) throws IOException {
        try (InputStream in = new BufferedInputStream(new FileInputStream(f))) {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) >= 0; ) sha.update(buf, 0, n);
            StringBuilder hex = new StringBuilder(64);
            for (byte b : sha.digest()) hex.append(Character.forDigit((b & 255) >>> 4, 16)).append(Character.forDigit(b & 15, 16));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** https uniquement, sans identifiants, port 443, hôte de la liste. */
    static boolean allowedUrl(String url) {
        try {
            URL u = new URL(url);
            return "https".equals(u.getProtocol()) && u.getUserInfo() == null
                && (u.getPort() == -1 || u.getPort() == 443) && HOSTS.contains(u.getHost());
        } catch (MalformedURLException e) {
            return false;
        }
    }

    /** Connexion réelle : refuse toute adresse hors liste avant d’ouvrir la connexion, suit 5 redirections au plus. */
    static HttpURLConnection connection(URL url, long start) throws IOException {
        URL current = url;
        for (int redirect = 0; redirect < 5; redirect++) {
            if (!allowedUrl(current.toString())) throw new IOException("Adresse de téléchargement non autorisée.");
            HttpURLConnection c = (HttpURLConnection) current.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(16000);
            c.setReadTimeout(15000);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (start > 0) c.setRequestProperty("Range", "bytes=" + start + "-");
            int status = c.getResponseCode();
            if (status < 300 || status > 399) return c;
            String next = c.getHeaderField("Location");
            c.disconnect();
            if (next == null) throw new IOException("Redirection incomplète.");
            current = new URL(current, next);
        }
        throw new IOException("Trop de redirections.");
    }
}
