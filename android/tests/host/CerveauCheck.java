package io.github.initdv.lectura;

import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/** Contrôles hôte du Cerveau (étape 1 et journal) : interrupteur éteint, reprise, empreinte, adresses, journal. */
public final class CerveauCheck {
    static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("cerveau-check");
        try {
            defaultsOff(tmp);
            urlPolicy();
            resumeAndVerify(tmp);
            wrongHashRefused(tmp);
            removeClears(tmp);
            journal(tmp);
            System.out.println("cerveau-check : tous les contrôles passent");
        } finally {
            erase(tmp.toFile());
        }
    }

    private static void defaultsOff(Path tmp) throws Exception {
        require(!Cerveau.DEFAULT_ENABLED, "Le Cerveau doit être éteint par défaut.");
        require(!CerveauJournal.DEFAULT_ENABLED, "Le journal doit être éteint par défaut.");
        Cerveau c = new Cerveau(tmp.resolve("off").toFile());
        require(!c.installed(), "Rien ne doit être installé sur un dossier vide.");
        require(c.tokenizerRefusal() != null, "Sans tokenizer, l’autocontrôle doit refuser l’activation.");
        Files.createDirectories(c.dir().toPath());
        Files.write(c.tokenizer().toPath(), new byte[]{0, 1, 2});
        require(c.tokenizerRefusal() != null, "Un tokenizer illisible ou non conforme doit être refusé.");
        c.remove();
        // Interrupteur éteint : jamais utilisable, même installé.
        require(!Cerveau.usable(false, true), "Interrupteur éteint : le Cerveau ne doit pas servir.");
        require(Cerveau.usable(true, true) && !Cerveau.usable(true, false), "Il faut interrupteur allumé ET fichiers vérifiés.");
    }

    /** Hôte hors liste : refusé avant toute connexion (aucune requête réseau). */
    private static void urlPolicy() {
        require(Cerveau.allowedUrl("https://github.com/initDV/Lectura/releases/download/x/y.zip"), "GitHub doit être autorisé.");
        require(!Cerveau.allowedUrl("http://github.com/x"), "HTTP clair refusé.");
        require(!Cerveau.allowedUrl("https://user@github.com/x"), "Identifiants dans l’URL refusés.");
        require(!Cerveau.allowedUrl("https://github.com.evil.example/x"), "Faux sous-domaine refusé.");
        require(!Cerveau.allowedUrl("https://github.com:8443/x"), "Port non standard refusé.");
        require(!Cerveau.allowedUrl("https://huggingface.co/intfloat/multilingual-e5-small/resolve/"
            + Cerveau.MODEL_REVISION + "/" + Cerveau.MODEL_ORIGIN_PATH), "Hugging Face n’est pas dans la liste d’hôtes de l’application.");
        if (!Cerveau.MODEL_URL.isEmpty()) {
            require(Cerveau.allowedUrl(Cerveau.MODEL_URL) && Cerveau.allowedUrl(Cerveau.TOKENIZER_URL), "Les URL publiées doivent passer la liste d’hôtes.");
            require(Cerveau.MODEL_URL.startsWith("https://github.com/initDV/Lectura/releases/download/"), "Le modèle doit venir de la Release de Lectura.");
        }
    }

    private static byte[] fixture() {
        byte[] data = new byte[300_000];
        new Random(7).nextBytes(data);
        return data;
    }

    private static String shaOf(byte[] bytes, Path tmp) throws IOException {
        File f = Files.write(tmp.resolve("sha-" + bytes.length + ".bin"), bytes).toFile();
        return Cerveau.sha256(f);
    }

    /** Serveur local avec reprise (Range) : 200 sans Range, 206 avec Content-Range. */
    private static HttpServer server(byte[] data) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/file", ex -> {
            String range = ex.getRequestHeaders().getFirst("Range");
            long start = 0;
            int status = 200;
            if (range != null && range.startsWith("bytes=")) {
                start = Long.parseLong(range.substring(6, range.indexOf('-')));
                status = 206;
            }
            byte[] body = Arrays.copyOfRange(data, (int) start, data.length);
            if (status == 206) ex.getResponseHeaders().add("Content-Range", "bytes " + start + "-" + (data.length - 1) + "/" + data.length);
            ex.sendResponseHeaders(status, body.length);
            try (OutputStream out = ex.getResponseBody()) { out.write(body); }
        });
        server.start();
        return server;
    }

    private static Cerveau.Opener opener(AtomicInteger requests) {
        return (url, start) -> {
            requests.incrementAndGet();
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            c.setInstanceFollowRedirects(false);
            if (start > 0) c.setRequestProperty("Range", "bytes=" + start + "-");
            return c;
        };
    }

    /** Reprise d’un .part de 120 000 octets, puis empreinte vérifiée ; un second appel ne retélécharge pas. */
    private static void resumeAndVerify(Path tmp) throws IOException {
        byte[] data = fixture();
        String sha = shaOf(data, tmp);
        HttpServer server = server(data);
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/file";
            Path dir = Files.createDirectories(tmp.resolve("resume"));
            AtomicInteger requests = new AtomicInteger();
            Cerveau c = new Cerveau(dir.toFile(), opener(requests));
            File target = new File(dir.toFile(), "cerveau-e5/model.onnx");
            Files.createDirectories(target.getParentFile().toPath());
            Files.write(new File(target.getPath() + ".part").toPath(), Arrays.copyOf(data, 120_000));

            long[] last = {0};
            c.fetch(url, sha, target, (done, total) -> last[0] = done);
            require(target.length() == data.length, "Taille finale incorrecte après reprise.");
            require(sha.equals(Cerveau.sha256(target)), "Empreinte finale incorrecte après reprise.");
            require(!new File(target.getPath() + ".part").exists(), "Le .part doit disparaître après vérification.");
            require(requests.get() == 1, "Une seule requête attendue pour la reprise.");
            require(last[0] == data.length, "La progression doit atteindre la taille totale.");

            c.fetch(url, sha, target, (done, total) -> {});
            require(requests.get() == 1, "Un fichier déjà bon ne doit pas être retéléchargé.");
        } finally {
            server.stop(0);
        }
    }

    /** Mauvaise empreinte : refus, .part supprimé, cible absente. */
    private static void wrongHashRefused(Path tmp) throws IOException {
        byte[] data = fixture();
        HttpServer server = server(data);
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/file";
            Path dir = Files.createDirectories(tmp.resolve("wrong"));
            Cerveau c = new Cerveau(dir.toFile(), opener(new AtomicInteger()));
            File target = new File(dir.toFile(), "cerveau-e5/tokenizer.json");
            Files.createDirectories(target.getParentFile().toPath());
            String bad = "0".repeat(64);
            boolean refused = false;
            try {
                c.fetch(url, bad, target, (done, total) -> {});
            } catch (IOException e) {
                refused = e.getMessage().contains("SHA-256");
            }
            require(refused, "Une empreinte fausse doit être refusée avec un message clair.");
            require(!target.exists(), "Rien ne doit être installé après une empreinte fausse.");
            require(!new File(target.getPath() + ".part").exists(), "Le .part trompeur doit être supprimé.");
        } finally {
            server.stop(0);
        }
    }

    /** Sans installation, le téléchargement épinglé est refusé avant toute connexion. */
    private static void removeClears(Path tmp) throws IOException {
        Path dir = Files.createDirectories(tmp.resolve("remove"));
        Cerveau c = new Cerveau(dir.toFile());
        Files.createDirectories(c.dir().toPath());
        Files.write(c.model().toPath(), new byte[]{1, 2, 3});
        Files.write(new File(c.model().getPath() + ".part").toPath(), new byte[]{4});
        c.remove();
        require(!c.dir().exists(), "remove() doit supprimer le dossier du Cerveau.");
        boolean refused = false;
        try {
            c.download((done, total) -> {});
        } catch (IOException e) {
            refused = e.getMessage().contains("non publiée");
        }
        require(refused, "Sans Release publiée, rien ne doit être téléchargé.");
    }

    private static void journal(Path tmp) throws IOException {
        File dir = Files.createDirectories(tmp.resolve("journal")).toFile();
        CerveauJournal j = new CerveauJournal(dir);
        require(!j.append(false, "{}"), "Journal éteint : rien ne doit être écrit.");
        require(!j.file().exists(), "Journal éteint : aucun fichier.");

        String line = CerveauJournal.lineJson(1, "Un \"mot\"\nsur deux lignes", new String[]{"fiche-a", "fiche-b"},
            new double[]{0.91234, 0.5}, "à vérifier");
        String event = CerveauJournal.event("analyse", "", "abc", "valide", "m", "t", "[" + line + "]");
        require(j.append(true, event), "Journal allumé : une ligne doit être écrite.");
        require(j.append(true, CerveauJournal.event("abstention", "index_absent", "", "absent", "", "", "[]")), "Deuxième ligne attendue.");
        String text = j.read();
        require(text.split("\n").length == 2, "Une ligne par événement, même si le texte contient un saut de ligne.");
        require(text.contains("\\\"mot\\\"") && text.contains("\\n"), "Guillemets et sauts de ligne doivent être échappés.");
        require(text.contains("\"score\":0.9123"), "Scores à quatre décimales.");
        require(text.contains("\"motif\":\"index_absent\""), "Le motif d’abstention doit être inscrit.");

        File out = new File(dir, "export.jsonl");
        require(j.export(out) && out.length() == new File(dir, CerveauJournal.NAME).length(), "L’export doit copier le journal.");
        j.clear();
        require(!j.file().exists() && j.read().isEmpty(), "Effacer le journal doit le supprimer.");
        require(!j.export(new File(dir, "vide.jsonl")), "Pas d’export sans journal.");
        require(CerveauJournal.WARNING.contains("texte analysé"), "L’avertissement sur le texte doit être présent.");
    }

    private static void erase(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File child : children) erase(child);
        f.delete();
    }
}
