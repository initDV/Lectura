package io.github.initdv.lectura;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Paquet « Processeur » : 100 fiches (titre, « C’est quoi », « Quand l’utiliser », mots-clés, précautions, image SVG)
 * du commit 2f34172 du dépôt Cerveau-de-lectura. Lecture pure Java, sans Android, pour que les contrôles tournent sur
 * la JVM. Toute anomalie refuse le paquet entier ; rien n’est deviné.
 */
final class ProcesseurPaquet {
    static final String ASSET = "cerveau/processeur-index-v1.zip";
    static final String ZIP_SHA256 = "4bbaf8a0dc959e17d7f374d1e4acf350e7bc39fc9c0845f57e1cfa237576491f";
    static final String ATLAS_SHA256 = "1b596971797c18a42cf3f40fdbe7c7aa2b183c56b6c332d685fb2f28f8abfe27";
    static final String SOURCE_COMMIT = "657c75136f4415d654934968552e0cf03b4e551f";
    static final String SCHEMA = "lectura-processor-index-v1";
    static final int CARTES = 100;
    static final int MAX_ZIP = 4 * 1024 * 1024;
    private static final Pattern ID = Pattern.compile("cpu-[0-9]{3}-[a-z0-9-]+");
    private static final Pattern IMAGE = Pattern.compile("cpu-[0-9]{3}-[a-z0-9-]+\\.svg");

    /** Une fiche. {@code svgBytes} : image vérifiée ; le dessin est fait ailleurs (Android). */
    static final class Fiche {
        final String id, titre, quoi, quand, image, imageSha256, passage;
        final List<String> declencheurs, termes, precautions;
        final byte[] svgBytes;

        Fiche(String id, String titre, String quoi, String quand, String image, String imageSha256,
              List<String> declencheurs, List<String> termes, List<String> precautions, String passage, byte[] svgBytes) {
            this.id = id;
            this.titre = titre;
            this.quoi = quoi;
            this.quand = quand;
            this.image = image;
            this.imageSha256 = imageSha256;
            this.declencheurs = Collections.unmodifiableList(declencheurs);
            this.termes = Collections.unmodifiableList(termes);
            this.precautions = Collections.unmodifiableList(precautions);
            this.passage = passage;
            this.svgBytes = svgBytes;
        }
    }

    private final List<Fiche> fiches;

    private ProcesseurPaquet(List<Fiche> fiches) {
        this.fiches = Collections.unmodifiableList(fiches);
    }

    List<Fiche> fiches() {
        return fiches;
    }

    /** Lit le ZIP complet (paquet embarqué) et vérifie toutes les empreintes avant d’accepter les fiches. */
    static ProcesseurPaquet lire(byte[] zip) throws IOException {
        if (zip.length == 0 || zip.length > MAX_ZIP) throw new IOException("taille du paquet inattendue");
        if (!ZIP_SHA256.equals(sha256(zip))) throw new IOException("empreinte du paquet inattendue");
        Map<String, byte[]> fichiers = new HashMap<>();
        try (ZipInputStream zs = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e = zs.getNextEntry(); e != null; e = zs.getNextEntry()) {
                if (!e.isDirectory()) fichiers.put(e.getName(), octets(zs));
            }
        }
        byte[] index = fichiers.get("processor/index.json");
        if (index == null) throw new IOException("index.json absent du paquet");
        Map<String, Object> racine = objet(MiniJson.parse(new String(index, StandardCharsets.UTF_8)), "racine");
        if (!SCHEMA.equals(texte(racine.get("schema"), "schema"))) throw new IOException("schéma inattendu");
        Map<String, Object> source = objet(racine.get("source"), "source");
        if (!SOURCE_COMMIT.equals(texte(source.get("commit"), "source.commit"))) throw new IOException("commit source inattendu");
        if (!ATLAS_SHA256.equals(texte(racine.get("content_sha256"), "content_sha256"))) {
            throw new IOException("empreinte du corpus Atlas inattendue");
        }
        List<Object> lignes = liste(racine.get("cards"), "cards");
        if (lignes.size() != CARTES || nombre(racine.get("count")) != CARTES) throw new IOException("nombre de fiches inattendu");
        List<Fiche> out = new ArrayList<>(CARTES);
        Set<String> ids = new HashSet<>();
        for (Object o : lignes) {
            Map<String, Object> c = objet(o, "carte");
            String id = texte(c.get("id"), "id");
            if (!ID.matcher(id).matches() || !ids.add(id)) throw new IOException("identifiant invalide ou dupliqué : " + id);
            String image = texte(c.get("image"), "image");
            if (!IMAGE.matcher(image).matches()) throw new IOException("nom d’image invalide : " + id);
            String imageSha = texte(c.get("image_sha256"), "image_sha256");
            byte[] svg = fichiers.get("processor/" + image);
            if (svg == null || !imageSha.equals(sha256(svg))) throw new IOException("image absente ou altérée : " + id);
            String titre = texte(c.get("title_fr"), "title_fr");
            String quoi = texte(c.get("description_fr"), "description_fr");
            String quand = texte(c.get("when_to_use"), "when_to_use");
            if (titre.trim().isEmpty() || quoi.trim().isEmpty() || quand.trim().isEmpty()) {
                throw new IOException("texte vide : " + id);
            }
            List<String> decl = chaines(c.get("triggers"), "triggers");
            List<String> termes = chaines(c.get("search_terms"), "search_terms");
            List<String> prec = chaines(c.get("pitfalls"), "pitfalls");
            out.add(new Fiche(id, titre, quoi, quand, image, imageSha, decl, termes, prec,
                passage(titre, quoi, quand, decl, termes, prec), svg));
        }
        return new ProcesseurPaquet(out);
    }

    /** Passage d’une fiche : même composition que ProcessorAtlasIndexLoader (titre, description, usage, mots-clés). */
    static String passage(String titre, String quoi, String quand, List<String> decl, List<String> termes, List<String> prec) {
        StringBuilder b = new StringBuilder();
        b.append("Titre: ").append(titre).append("\nDescription: ").append(quoi).append("\nQuand utiliser: ").append(quand);
        if (!decl.isEmpty()) b.append("\nDéclencheurs: ").append(String.join(" ", decl));
        if (!termes.isEmpty()) b.append("\nRecherche: ").append(String.join(" ", termes));
        if (!prec.isEmpty()) b.append("\nPrécautions: ").append(String.join(" ", prec));
        return b.toString();
    }

    /** Fiches dont le titre, l’identifiant, un mot-clé ou un déclencheur contient la recherche (sans accents ni casse). */
    List<Fiche> chercher(String requete) {
        String aiguille = fold(requete);
        List<Fiche> out = new ArrayList<>();
        for (Fiche f : fiches) {
            if (aiguille.isEmpty() || fold(f.titre).contains(aiguille) || f.id.contains(aiguille)
                || contient(f.termes, aiguille) || contient(f.declencheurs, aiguille)) {
                out.add(f);
            }
        }
        return out;
    }

    Fiche parId(String id) {
        for (Fiche f : fiches) {
            if (f.id.equals(id)) return f;
        }
        return null;
    }

    private static boolean contient(List<String> mots, String aiguille) {
        for (String m : mots) {
            if (fold(m).contains(aiguille)) return true;
        }
        return false;
    }

    static String fold(String texte) {
        String decompose = Normalizer.normalize(texte.trim(), Normalizer.Form.NFD);
        return decompose.replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    /** Lit un flux entier (plafonné à MAX_ZIP). */
    static byte[] octets(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int total = 0;
        for (int n; (n = in.read(buf)) >= 0; ) {
            total += n;
            if (total > MAX_ZIP) throw new IOException("fichier du paquet trop grand");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    static String sha256(byte[] data) throws IOException {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder hex = new StringBuilder(d.length * 2);
            for (byte b : d) hex.append(Character.forDigit((b & 255) >>> 4, 16)).append(Character.forDigit(b & 15, 16));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private static Map<String, Object> objet(Object o, String quoi) throws IOException {
        if (!(o instanceof Map)) throw new IOException(quoi + " : objet attendu");
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) o;
        return m;
    }

    private static List<Object> liste(Object o, String quoi) throws IOException {
        if (!(o instanceof List)) throw new IOException(quoi + " : liste attendue");
        @SuppressWarnings("unchecked")
        List<Object> l = (List<Object>) o;
        return l;
    }

    private static String texte(Object o, String quoi) throws IOException {
        if (!(o instanceof String)) throw new IOException(quoi + " : texte attendu");
        return (String) o;
    }

    private static List<String> chaines(Object o, String quoi) throws IOException {
        List<String> out = new ArrayList<>();
        for (Object x : liste(o, quoi)) out.add(texte(x, quoi));
        return out;
    }

    private static int nombre(Object o) throws IOException {
        if (!(o instanceof Number)) throw new IOException("nombre attendu");
        return ((Number) o).intValue();
    }
}
