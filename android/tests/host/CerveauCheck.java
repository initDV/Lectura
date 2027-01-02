package io.github.initdv.lectura;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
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
            rankingTop3();
            verifierVecteurs();
            lireReference();
            installationEmbarquee(tmp);
            canalMiseAJour();
            importerRefuse(tmp);
            mesuresJson();
            indexFiches();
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
        require(text.contains("\"score\":0.91234"), "Scores à pleine précision.");
        require(text.contains("\"ecart_top1_top2\":null") && text.contains("\"near_top1_count\":null"), "Écart et décompte inconnus : null.");
        require(text.contains("\"motif\":\"index_absent\""), "Le motif d’abstention doit être inscrit.");

        File out = new File(dir, "export.jsonl");
        require(j.export(out) && out.length() == new File(dir, CerveauJournal.NAME).length(), "L’export doit copier le journal.");
        j.clear();
        require(!j.file().exists() && j.read().isEmpty(), "Effacer le journal doit le supprimer.");
        require(!j.export(new File(dir, "vide.jsonl")), "Pas d’export sans journal.");
        require(CerveauJournal.WARNING.equals("Contient ton texte, reste sur ce téléphone"), "Le paragraphe du journal doit dire que le texte reste sur le téléphone.");
        require(!CerveauJournal.DEFAULT_ENABLED, "Le journal doit être désactivé par défaut.");
    }

    private static void rankingTop3() {
        float[] q = {1f, 0f};
        float[][] index = {{1f, 0f}, {0.995f, 0.0998f}, {0.9f, 0.43589f}, {0f, 1f}};
        Top3.Result r = Top3.rank(q, index, new String[]{"a", "b", "c", "d"});
        require(Arrays.equals(r.ids, new String[]{"a", "b", "c"}), "Top-3 dans l’ordre des scores.");
        require(r.scores[0] == 1.0, "Score exact du premier (cosinus identique).");
        require(Math.abs(r.gap - (r.scores[0] - r.scores[1])) < 1e-15, "Écart top1 − top2 à pleine précision.");
        require(r.gap > 0.004 && r.gap < 0.006, "Écart attendu d’environ 0,005.");
        require(r.nearTop1Count == 2, "Fiches proches du top1 : a et b seulement.");
        Top3.Result tie = Top3.rank(q, new float[][]{{1f, 0f}, {1f, 0f}}, new String[]{"x", "y"});
        require(Arrays.equals(tie.ids, new String[]{"x", "y"}) && tie.gap == 0.0 && tie.nearTop1Count == 2, "Égalité : indice le plus petit d’abord.");
        Top3.Result single = Top3.rank(q, new float[][]{{0f, 1f}}, new String[]{"seule"});
        require(Double.isNaN(single.gap) && single.nearTop1Count == 1, "Une seule fiche : écart inconnu (NaN), le top1 seul est proche de lui-même.");
        boolean refused = false;
        try {
            Top3.rank(q, new float[][]{{1f, 0f}}, new String[]{"a", "b"});
        } catch (IllegalArgumentException e) {
            refused = true;
        }
        require(refused, "Index et identifiants de tailles différentes : refus.");
    }

    private static float[] unitaire(Random r, int dims) {
        float[] v = new float[dims];
        double n = 0;
        for (int i = 0; i < dims; i++) {
            v[i] = (float) r.nextGaussian();
            n += (double) v[i] * v[i];
        }
        for (int i = 0; i < dims; i++) v[i] = (float) (v[i] / Math.sqrt(n));
        return v;
    }

    private static void verifierVecteurs() {
        int n = 20;
        require(VecteursAutocontrole.SEUIL_COSINUS == 0.999, "Seuil de cosinus : 0,999 provisoire (validé sur téléphone plus tard).");
        VecteursAutocontrole.Verdict vide = VecteursAutocontrole.verifier(new float[0][], new float[0][]);
        require(!vide.ok && vide.motif.contains("non fournis"), "Sans vecteurs de référence : refus.");
        Random r = new Random(7);
        float[][] reference = new float[n][];
        for (int i = 0; i < n; i++) reference[i] = unitaire(r, VecteursAutocontrole.DIMENSIONS);
        VecteursAutocontrole.Verdict same = VecteursAutocontrole.verifier(reference, reference);
        require(same.ok && same.cosinusMin > 0.999999 && same.cosinus.length == n, "Vecteurs identiques : accepté, cosinus de chaque vecteur.");
        float[][] bruit = new float[n][];
        for (int i = 0; i < n; i++) {
            bruit[i] = reference[i].clone();
            bruit[i][0] += 1e-5f;
        }
        require(VecteursAutocontrole.verifier(reference, bruit).ok, "Un écart de l’ordre de l’arrondi : accepté.");
        float[][] faux = reference.clone();
        faux[5] = unitaire(new Random(99), VecteursAutocontrole.DIMENSIONS);
        VecteursAutocontrole.Verdict mauvais = VecteursAutocontrole.verifier(reference, faux);
        require(!mauvais.ok && mauvais.motif.contains("cosinus 6"), "Un vecteur différent : refus au texte 6.");
        require(mauvais.cosinus.length == n && mauvais.cosinus[5] < 0.999 && mauvais.cosinus[0] > 0.999,
            "Diagnostic : le cosinus réel de chaque vecteur est conservé, même après un refus.");
        require(!VecteursAutocontrole.verifier(reference, new float[n - 1][]).ok, "Nombre de vecteurs différent : refus.");
    }

    private static String ligneReference(String id, String role, String texte, float[] v) {
        StringBuilder s = new StringBuilder();
        s.append("{\"id\":\"").append(id).append("\",\"role\":\"").append(role).append("\",\"text\":\"").append(texte).append("\",\"vector\":[");
        for (int i = 0; i < v.length; i++) {
            if (i > 0) s.append(',');
            s.append(v[i]);
        }
        return s.append("]}").toString();
    }

    private static void lireReference() {
        Random r = new Random(3);
        String model = "dd476dd0c2514e9b9be83aeb3853fac0763e0bdf4a71645407587d77c48a2d88";
        String json = "{\"model_sha256\":\"" + model + "\",\"records\":["
            + ligneReference("ref-001", "query", "Le processeur exécute.", unitaire(r, 384)) + ","
            + ligneReference("ref-001", "passage", "Le processeur exécute.", unitaire(r, 384)) + "]}";
        VecteursAutocontrole.Reference ref = VecteursAutocontrole.lire(json);
        require(ref.taille() == 2 && ref.requete[0] && !ref.requete[1] && ref.modeleSha256.equals(model),
            "Référence lue : deux éléments, rôles query puis passage, modèle attendu.");
        require(ref.textes[0].equals("Le processeur exécute.") && ref.vecteurs[1].length == 384, "Référence lue : textes et dimensions.");
        String court = "{\"model_sha256\":\"" + model + "\",\"records\":[{\"id\":\"x\",\"role\":\"passage\",\"text\":\"t\",\"vector\":[1,2]}]}";
        require(refusee(court), "Une dimension fausse dans le fichier : lecture refusée.");
        require(refusee(json.replace("\"query\"", "\"autre\"")), "Un rôle inconnu : lecture refusée.");
        require(refusee("{\"model_sha256\":\"" + model + "\",\"records\":[]}"), "Référence vide : lecture refusée.");
        require(refusee("pas du json"), "Texte non JSON : lecture refusée.");
    }

    /** Index des fiches : accepté avec les bonnes empreintes, refusé à chaque empreinte différente, classement exact. */
    private static void indexFiches() {
        String m = Cerveau.MODEL_SHA256, t = Cerveau.TOKENIZER_SHA256;
        String v1 = vecteurJson(1f, 0f), v2 = vecteurJson(0f, 1f), v3 = vecteurJson(0.6f, 0.8f);
        String corps = "{\"format\":\"" + IndexFiches.FORMAT + "\",\"representation\":\"" + IndexFiches.REPRESENTATION
            + "\",\"atlas_sha256\":\"" + IndexFiches.ATLAS_SHA256 + "\",\"model_sha256\":\"" + m
            + "\",\"tokenizer_sha256\":\"" + t + "\",\"tokenizer_version\":\"" + IndexFiches.TOKENIZER_VERSION
            + "\",\"cards\":[" + carte("a", v1) + "," + carte("b", v2) + "," + carte("c", v3) + "]}";
        IndexFiches idx = IndexFiches.lire(corps, m, t);
        require(idx.taille() == 3, "Index : trois fiches lues.");
        float[] requete = new float[VecteursAutocontrole.DIMENSIONS];
        requete[0] = 1f;
        Top3.Result r = idx.rang(requete);
        require(r.ids[0].equals("a") && r.ids[1].equals("c") && r.ids[2].equals("b"), "Index : classement par cosinus.");
        require(idx.titres[0].equals("Titre a"), "Index : titre conservé.");
        require(refuseIndex(corps.replace(IndexFiches.ATLAS_SHA256, "0".repeat(64))), "Index : empreinte Atlas différente refusée.");
        require(refuseIndex(corps.replace(m, "1".repeat(64))), "Index : modèle différent refusé.");
        require(refuseIndex(corps.replace(t, "2".repeat(64))), "Index : tokenizer différent refusé.");
        require(refuseIndex(corps.replace("\"representation\":\"" + IndexFiches.REPRESENTATION + "\"", "\"representation\":\"titre\"")), "Index : représentation différente refusée.");
        require(refuseIndex(corps.replace("\"cards\":[" + carte("a", v1) + "," + carte("b", v2) + "," + carte("c", v3) + "]", "\"cards\":[]")), "Index : aucune fiche refusé.");
        require(IndexFiches.phraseEssai("") == null && IndexFiches.phraseEssai("   \n\t ") == null && IndexFiches.phraseEssai(null) == null,
            "Essai : phrase vide ou absente ignorée.");
        require("Elle sourit.".equals(IndexFiches.phraseEssai("  Elle   sourit.\n ")), "Essai : espaces réduits, bords retirés.");
        require(idx.titre("b").equals("Titre b") && idx.titre("inconnue").isEmpty(), "Index : titre par identifiant.");
    }

    private static String vecteurJson(float x, float y) {
        StringBuilder b = new StringBuilder("[").append(x).append(',').append(y);
        for (int i = 2; i < VecteursAutocontrole.DIMENSIONS; i++) b.append(",0.0");
        return b.append(']').toString();
    }

    private static String carte(String id, String vecteur) {
        return "{\"id\":\"" + id + "\",\"title\":\"Titre " + id + "\",\"vector\":" + vecteur + "}";
    }

    private static boolean refuseIndex(String json) {
        try {
            IndexFiches.lire(json, Cerveau.MODEL_SHA256, Cerveau.TOKENIZER_SHA256);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static boolean refusee(String json) {
        try {
            VecteursAutocontrole.lire(json);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static void installationEmbarquee(Path tmp) throws IOException {
        Path vide = Files.createDirectories(tmp.resolve("assets-vides"));
        Cerveau.AssetSource rien = dossier(vide);
        Cerveau c = new Cerveau(tmp.resolve("embarque").toFile());
        require(!Cerveau.embarque(rien), "Sans fichiers embarqués : rien à installer.");
        require(c.installerEmbarque(rien, null) != null, "Sans fichiers embarqués : l’installation est refusée.");

        Path faux = Files.createDirectories(tmp.resolve("assets-faux/cerveau"));
        Files.write(faux.resolve("model.onnx"), "pas le bon modèle".getBytes(StandardCharsets.UTF_8));
        Files.write(faux.resolve("tokenizer.json"), "{}".getBytes(StandardCharsets.UTF_8));
        Files.write(faux.resolve("autocontrole-e5.json"), "{}".getBytes(StandardCharsets.UTF_8));
        Cerveau.AssetSource mauvais = dossier(tmp.resolve("assets-faux"));
        require(Cerveau.embarque(mauvais), "Les trois fichiers présents : embarqué.");
        try {
            c.installerEmbarque(mauvais, null);
            require(false, "Une empreinte fausse doit être refusée.");
        } catch (IOException e) {
            require(e.getMessage().contains("SHA-256"), "Refus : message sur l’empreinte SHA-256.");
        }
        require(!c.model().exists() && !c.tokenizer().exists() && !c.installed(), "Refus : rien n’est installé.");
        require(!new File(c.dir(), "model.onnx.part").exists(), "Refus : aucun fichier partiel laissé.");
        require(!c.verifieInstalle(), "Rien d’installé : la vérification échoue.");
    }

    private static Cerveau.AssetSource dossier(Path racine) {
        return new Cerveau.AssetSource() {
            @Override public boolean exists(String path) { return racine.resolve(path).toFile().isFile(); }
            @Override public long length(String path) { return racine.resolve(path).toFile().length(); }
            @Override public InputStream open(String path) throws IOException { return Files.newInputStream(racine.resolve(path)); }
        };
    }

    private static UpdateChoice.Candidate version(String tag, boolean draft, boolean pre, String url, long code) {
        String body = code > 0 ? "Notes.\n<!-- versionCode: " + code + " -->" : "Notes sans marqueur.";
        return new UpdateChoice.Candidate(tag, body, draft, pre, url, 42L);
    }

    private static void canalMiseAJour() {
        String apk = "https://github.com/initDV/Lectura/releases/download/x/Lectura.apk";
        java.util.List<UpdateChoice.Candidate> liste = java.util.List.of(
            version("v1.2.3", false, false, apk, 1),
            version("v1.2.12-cerveau", false, true, apk, 9),
            version("v1.0.1-cerveau", false, true, apk, 12),
            version("v1.0.2-brouillon", true, true, apk, 20),
            version("v1.0.3-sans-apk", false, true, "", 30),
            version("v1.0.4-sans-marqueur", false, true, apk, 0));
        require(UpdateChoice.pick(liste, 10, false) == null, "Canal public : une pré-version n’est jamais proposée (releases/latest seulement).");
        UpdateChoice.Candidate test = UpdateChoice.pick(liste, 10, true);
        require(test != null && test.tag.equals("v1.0.1-cerveau"), "Canal de test : le code le plus élevé est proposé (brouillon, sans APK et sans marqueur exclus).");
        require(UpdateChoice.pick(liste, 12, true) == null, "Code installé identique : rien n’est proposé.");
        require(UpdateChoice.pick(liste, 20, true) == null, "Code installé plus élevé : rien n’est proposé.");
        java.util.List<UpdateChoice.Candidate> cerveau = java.util.List.of(version("v1.2.12-cerveau", false, true, apk, 9));
        require(UpdateChoice.pick(cerveau, 11, true) == null, "Une 1.0.0 (code 11) ne propose jamais la 1.2.12 (code 9).");
        require(UpdateChoice.pick(cerveau, 10, true) == null, "Une version de code 10 ne propose jamais la 1.2.12 (code 9).");
        require(UpdateChoice.code("x\n<!-- versionCode: 11 -->") == 11, "Marqueur versionCode lu dans le corps.");
        require(UpdateChoice.code("versionCode: 99999999999") == 0 && UpdateChoice.code(null) == 0, "Marqueur absent ou hors limite : code 0.");
        require(UpdateChoice.visibleNotes("Texte\n<!-- versionCode: 11 -->").equals("Texte"), "Le marqueur n’est pas affiché à l’utilisateur.");
        require(UpdateChoice.version("v1.0.0-cerveau").equals("1.0.0-cerveau"), "Étiquette sans « v » initial.");
    }

    private static void importerRefuse(Path tmp) throws IOException {
        Cerveau c = new Cerveau(tmp.resolve("import").toFile());
        String refus = c.importer(new ByteArrayInputStream("pas un modèle".getBytes(StandardCharsets.UTF_8)));
        require(refus != null && refus.contains("non reconnu"), "Un fichier d’empreinte inconnue doit être refusé.");
        require(!c.model().exists() && !c.tokenizer().exists() && !new File(c.dir(), "import.part").exists(),
            "Refus : rien ne doit rester installé ni en cours.");
        require(!c.installed(), "Refus : le Cerveau n’est pas installé.");
    }

    private static void mesuresJson() {
        CerveauMesure vide = new CerveauMesure();
        require(MiniJson.parse(vide.json()) instanceof java.util.Map, "Mesures vides : JSON valide.");
        require(vide.json().contains("\"chargement_ms\":null") && vide.json().contains("\"ok\":false"), "Sans mesure : null et refus.");
        CerveauMesure m = new CerveauMesure();
        m.chargementMs = 1234.5;
        m.encodageMs.add(10.0);
        m.encodageMs.add(30.0);
        m.encodageMs.add(20.0);
        m.top3Ms.add(0.25);
        m.memoirePicKo = 512000;
        m.temperatureFinC = 34.5;
        m.vecteursMotif = "vecteurs de référence non fournis";
        require(CerveauMesure.mediane(m.encodageMs) == 20.0, "Médiane d’une liste impaire.");
        require(m.json().contains("\"mediane_ms\":20.0") && m.json().contains("\"pic\":512000"), "Médiane et pic dans le JSON.");
        require(m.resume().contains("Premier chargement : 1234.5"), "Résumé : premier chargement.");
        String line = CerveauJournal.lineJson(1, "texte", new String[]{"ref-02"}, new double[]{0.8}, "diagnostic", Double.NaN, -1);
        MiniJson.parse("[" + line + "]");
        Object e = MiniJson.parse(CerveauJournal.event("mesure", "x", "", "", "m", "t", "[" + line + "]", m.json()));
        require(e instanceof java.util.Map && ((java.util.Map<?, ?>) e).containsKey("mesures"), "Événement de mesure : bloc mesures présent.");
        require(!CerveauJournal.event("analyse", "", "", "", "", "", "[]").contains("mesures"), "Sans mesures : format ancien inchangé.");
        m.indexStatut = "invalide: test";
        m.indexCartes = 0;
        m.indexTop3Ms.add(0.5);
        require(MiniJson.parse(m.json()) instanceof java.util.Map && m.json().contains("\"index\":{\"statut\":\"invalide: test\""), "Journal : statut de l’index, JSON valide.");
    }

    private static void erase(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File child : children) erase(child);
        f.delete();
    }
}
