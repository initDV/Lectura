package io.github.initdv.lectura;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Carnet des choix d’hologrammes : mémoire globale à l’application (pas par projet).
 *
 * <ul>
 * <li>Une ligne JSON par choix, ajoutée à la fin : l’historique est conservé. Le dernier choix pour une même clé gagne.</li>
 * <li>Clé = phrase normalisée + phrases voisines normalisées : même phrase et mêmes voisines, même fiche proposée.</li>
 * <li>Jeu de test : répartition par hash SHA-256 de la phrase normalisée (environ 20 %). Ces phrases ne servent à
 * rien d’autre que d’évaluation : aucun entraînement n’est fait à partir du carnet.</li>
 * <li>Local. Le carnet ne quitte l’appareil que par {@link #exporter(File)}, sur action explicite.</li>
 * </ul>
 * Pur Java (pas d’Android, pas d’org.json) : testé sur l’hôte. Le texte des phrases est écrit en clair, comme dans le journal.
 */
final class CarnetHolo {
    static final String NAME = "carnet-hologrammes.jsonl";
    /** Part des phrases dans le jeu de test, en pour cent. */
    static final int POURCENT_TEST = 20;

    private final File fichier;

    CarnetHolo(File fichier) {
        this.fichier = fichier;
    }

    File fichier() {
        return fichier;
    }

    /** Origine d’un choix : fiche proposée (« choose »), fiche trouvée par recherche (« search »), « aucune » (« none »). */
    static final String SOURCE_CHOIX = "choose";
    static final String SOURCE_RECHERCHE = "search";
    static final String SOURCE_AUCUNE = "none";

    /** Un choix : fiche retenue, ou « aucune illustration » (fiche null et aucune = true). « Je ne sais pas » n’est pas écrit. */
    static final class Choix {
        final String date;
        final String phrase;
        final List<String> voisines;
        final String projet;
        final String fiche;
        final boolean aucune;
        final String source;
        final boolean test;
        final String cle;

        Choix(String date, String phrase, List<String> voisines, String projet, String fiche, boolean aucune) {
            this(date, phrase, voisines, projet, fiche, aucune, null);
        }

        Choix(String date, String phrase, List<String> voisines, String projet, String fiche, boolean aucune, String source) {
            this.date = date;
            this.phrase = phrase;
            this.voisines = Collections.unmodifiableList(voisines == null ? new ArrayList<String>() : new ArrayList<>(voisines));
            this.projet = projet == null ? "" : projet;
            this.fiche = fiche;
            this.aucune = aucune;
            // Sans source explicite (anciennes lignes) : déduite du contenu, sans rien inventer de plus.
            this.source = source != null ? source : (aucune ? SOURCE_AUCUNE : SOURCE_CHOIX);
            this.test = estTest(phrase);
            this.cle = cle(phrase, voisines);
        }
    }

    // ----- Normalisation, empreintes, jeu de test (fonctions pures) -----

    /** Phrase normalisée : forme NFC, espaces réduits, bords coupés, minuscules. Les accents sont conservés. */
    static String normaliser(String phrase) {
        if (phrase == null) return "";
        String s = Normalizer.normalize(phrase, Normalizer.Form.NFC);
        return s.replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }

    /** SHA-256 en hexadécimal minuscules, UTF-8. */
    static String sha256(String texte) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            StringBuilder hex = new StringBuilder();
            for (byte b : sha.digest(texte.getBytes(StandardCharsets.UTF_8))) {
                hex.append(String.format(Locale.ROOT, "%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }

    /** Clé de mémoire : phrase normalisée et voisines normalisées, séparées par des caractères de contrôle. */
    static String cle(String phrase, List<String> voisines) {
        StringBuilder b = new StringBuilder(normaliser(phrase)).append('\u001f');
        if (voisines != null) {
            for (int i = 0; i < voisines.size(); i++) {
                if (i > 0) b.append('\u001e');
                b.append(normaliser(voisines.get(i)));
            }
        }
        return sha256(b.toString());
    }

    /** Jeu de test : vrai pour environ POURCENT_TEST % des phrases, fixé par le hash SHA-256 de la phrase normalisée. */
    static boolean estTest(String phrase) {
        String h = sha256(normaliser(phrase));
        long valeur = Long.parseLong(h.substring(0, 8), 16);
        return valeur % 100 < POURCENT_TEST;
    }

    // ----- Un seul hologramme par intervalle -----

    /**
     * Affecte une fiche à l’intervalle. Un intervalle n’a jamais qu’une fiche : la nouvelle remplace l’ancienne.
     * fiche null retire la fiche (intervalle sans illustration). Renvoie une nouvelle table.
     */
    static Map<Integer, String> assigner(Map<Integer, String> plan, int intervalle, String fiche) {
        java.util.TreeMap<Integer, String> out = new java.util.TreeMap<>(plan);
        if (fiche == null) out.remove(intervalle);
        else out.put(intervalle, fiche);
        return out;
    }

    // ----- Découpage d’un segment sur demande -----

    /**
     * Coupe l’intervalle {@code index} de {@code bornes} (paires debut, fin en ms) au temps tMs.
     * tMs doit être strictement entre debut et fin. Renvoie une nouvelle liste ; la source n’est pas modifiée.
     */
    static List<long[]> decouper(List<long[]> bornes, int index, long tMs) {
        if (index < 0 || index >= bornes.size()) throw new IllegalArgumentException("intervalle inconnu");
        long[] seg = bornes.get(index);
        if (tMs <= seg[0] || tMs >= seg[1]) throw new IllegalArgumentException("point hors de l’intervalle");
        List<long[]> out = new ArrayList<>(bornes.size() + 1);
        for (int i = 0; i < bornes.size(); i++) {
            if (i == index) {
                out.add(new long[] {seg[0], tMs});
                out.add(new long[] {tMs, seg[1]});
            } else {
                out.add(bornes.get(i).clone());
            }
        }
        return out;
    }

    /** Libellé de la frise selon la source de la durée. spans = durées réellement mesurées pendant la synthèse. */
    static String libelleDuree(boolean spans) {
        return spans ? "durée réelle" : "durée estimée";
    }

    // ----- Stockage JSONL -----

    /** Ajoute un choix en fin de fichier. Le fichier n’est jamais réécrit : l’historique reste complet. */
    void ajouter(Choix c) throws IOException {
        if (fichier.getParentFile() != null) fichier.getParentFile().mkdirs();
        String ligne = ligne(c);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(fichier, true), StandardCharsets.UTF_8)) {
            w.write(ligne);
            w.write('\n');
        }
    }

    /** Nouveau choix, daté de maintenant. */
    static Choix nouveau(String phrase, List<String> voisines, String projet, String fiche, boolean aucune) {
        return new Choix(Instant.now().toString(), phrase, voisines, projet, fiche, aucune);
    }

    /** Nouveau choix avec son origine (« choose », « search » ou « none »). */
    static Choix nouveau(String phrase, List<String> voisines, String projet, String fiche, boolean aucune, String source) {
        return new Choix(Instant.now().toString(), phrase, voisines, projet, fiche, aucune, source);
    }

    /** Tous les choix, du plus ancien au plus récent. Une ligne illisible est ignorée (jamais effacée du fichier). */
    List<Choix> lire() throws IOException {
        List<Choix> out = new ArrayList<>();
        if (!fichier.isFile()) return out;
        for (String ligne : new String(Files.readAllBytes(fichier.toPath()), StandardCharsets.UTF_8).split("\n")) {
            if (ligne.trim().isEmpty()) continue;
            try {
                out.add(depuisLigne(ligne));
            } catch (RuntimeException e) {
                // Ligne altérée : ignorée. Le fichier n’est pas réécrit, donc rien n’est perdu.
            }
        }
        return out;
    }

    /** Fiche présélectionnée pour cette phrase et ces voisines : le dernier choix gagne. Null si aucun choix. */
    Choix preselection(String phrase, List<String> voisines) throws IOException {
        String cle = cle(phrase, voisines);
        Choix dernier = null;
        for (Choix c : lire()) {
            if (c.cle.equals(cle)) dernier = c;
        }
        return dernier;
    }

    /** Historique d’une même clé, du plus ancien au plus récent. */
    List<Choix> historique(String phrase, List<String> voisines) throws IOException {
        String cle = cle(phrase, voisines);
        List<Choix> out = new ArrayList<>();
        for (Choix c : lire()) {
            if (c.cle.equals(cle)) out.add(c);
        }
        return out;
    }

    /** Choix du jeu de test uniquement (pour évaluer, jamais pour entraîner). */
    List<Choix> jeuDeTest() throws IOException {
        List<Choix> out = new ArrayList<>();
        for (Choix c : lire()) {
            if (c.test) out.add(c);
        }
        return out;
    }

    /** Copie du carnet vers dest, sur action explicite de l’utilisateur. Renvoie false si le carnet est vide. */
    boolean exporter(File dest) throws IOException {
        if (!fichier.isFile()) return false;
        Files.copy(fichier.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    // ----- JSON écrit et lu à la main -----

    static String ligne(Choix c) {
        StringBuilder b = new StringBuilder("{\"date\":").append(CerveauJournal.quote(c.date))
            .append(",\"phrase\":").append(CerveauJournal.quote(c.phrase))
            .append(",\"phrase_normalisee_sha256\":").append(CerveauJournal.quote(sha256(normaliser(c.phrase))))
            .append(",\"cle\":").append(CerveauJournal.quote(c.cle))
            .append(",\"voisines\":[");
        for (int i = 0; i < c.voisines.size(); i++) {
            if (i > 0) b.append(',');
            b.append(CerveauJournal.quote(c.voisines.get(i)));
        }
        b.append("],\"projet\":").append(CerveauJournal.quote(c.projet))
            .append(",\"fiche\":").append(c.fiche == null ? "null" : CerveauJournal.quote(c.fiche))
            .append(",\"aucune\":").append(c.aucune)
            .append(",\"source\":").append(CerveauJournal.quote(c.source))
            .append(",\"jeu_de_test\":").append(c.test)
            .append('}');
        return b.toString();
    }

    @SuppressWarnings("unchecked")
    static Choix depuisLigne(String ligne) {
        Object racine = MiniJson.parse(ligne);
        if (!(racine instanceof Map)) throw new IllegalArgumentException("ligne du carnet : objet attendu");
        Map<String, Object> o = (Map<String, Object>) racine;
        String phrase = texte(o, "phrase");
        List<String> voisines = new ArrayList<>();
        Object v = o.get("voisines");
        if (v instanceof List) {
            for (Object x : (List<Object>) v) voisines.add(String.valueOf(x));
        }
        Object fiche = o.get("fiche");
        boolean aucune = Boolean.TRUE.equals(o.get("aucune"));
        Object source = o.get("source");
        Choix c = new Choix(texte(o, "date"), phrase, voisines, texte(o, "projet"),
            fiche instanceof String ? (String) fiche : null, aucune, source instanceof String ? (String) source : null);
        if (!c.cle.equals(texte(o, "cle"))) throw new IllegalArgumentException("ligne du carnet : clé incohérente");
        return c;
    }

    private static String texte(Map<String, Object> o, String champ) {
        Object x = o.get(champ);
        if (!(x instanceof String)) throw new IllegalArgumentException("ligne du carnet : champ « " + champ + " » manquant");
        return (String) x;
    }
}
