package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Enumeration;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Empreinte de l’Atlas installé. Même règle que Lectura Linux (linux/src/atlas_fingerprint.cpp) :
 * chaque JSON d’un ZIP est nommé « domain_id/nom » ; tous les chemins sont triés ensemble ; SHA-256 de
 * nom + NUL + contenu + NUL.
 * Refus (chaîne vide, donc pas d’empreinte) : domaine sans ZIP unique, ZIP illisible, entrée de plus de
 * 16 Mio, chemin en double, domaine absent de la correspondance.
 * Ne dépend ni d’org.json ni de HoloAtlas, pour que les contrôles hôte compilent seuls.
 */
final class AtlasEmpreinte {
    static final long MAX_ENTREE = 16L * 1024 * 1024;

    private AtlasEmpreinte() {}

    /** Un JSON d’un ZIP : chemin « domain_id/nom » et octets. */
    static final class Fichier {
        final String nom;
        final byte[] contenu;

        Fichier(String nom, byte[] contenu) { this.nom = nom; this.contenu = contenu; }
    }

    /** Empreinte d’une liste de fichiers (triée ici). Chaîne vide si la liste est vide ou contient un doublon. */
    static String sha256(List<Fichier> fichiers) throws IOException {
        if (fichiers.isEmpty()) return "";
        List<Fichier> tries = new ArrayList<>(fichiers);
        tries.sort(Comparator.comparing(f -> f.nom));
        Set<String> vus = new HashSet<>();
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            for (Fichier f : tries) {
                if (!vus.add(f.nom)) return "";
                sha.update(f.nom.getBytes(StandardCharsets.UTF_8));
                sha.update((byte) 0);
                sha.update(f.contenu);
                sha.update((byte) 0);
            }
            return hex(sha.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** Les JSON d’un ZIP, nommés domaine/nom. Null si le ZIP est illisible ou si une entrée dépasse 16 Mio. */
    static List<Fichier> paquet(String domainId, File zip) {
        List<Fichier> out = new ArrayList<>();
        try (ZipFile archive = new ZipFile(zip, StandardCharsets.UTF_8)) {
            for (Enumeration<? extends ZipEntry> e = archive.entries(); e.hasMoreElements(); ) {
                ZipEntry entry = e.nextElement();
                String name = entry.getName();
                if (!name.endsWith(".json") || name.endsWith("/")) continue;
                if (entry.getSize() > MAX_ENTREE) return null;
                byte[] content;
                try (InputStream in = archive.getInputStream(entry)) {
                    content = readAtMost(in, MAX_ENTREE);
                }
                out.add(new Fichier(domainId + "/" + name, content));
            }
            return out;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Empreinte de l’Atlas installé. Le dossier de chaque domaine est son slug ; le nom des entrées utilise
     * le domain_id de la correspondance (slug → domain_id, venant de l’index). Un domaine sans ZIP est ignoré ;
     * deux ZIP dans un même dossier, ou une erreur de lecture, donnent une empreinte vide.
     */
    static String installee(File racine, Map<String, String> domainIdParSlug) throws IOException {
        List<Fichier> tous = new ArrayList<>();
        for (Map.Entry<String, String> entree : new TreeMap<>(domainIdParSlug).entrySet()) {
            File dir = new File(racine, entree.getKey());
            File[] zips = dir.isDirectory() ? dir.listFiles((d, n) -> n.endsWith(".zip") && new File(d, n).isFile()) : null;
            if (zips == null || zips.length == 0) continue;
            if (zips.length > 1) return "";
            List<Fichier> paquet = paquet(entree.getValue(), zips[0]);
            if (paquet == null) return "";
            tous.addAll(paquet);
        }
        return sha256(tous);
    }

    static byte[] readAtMost(InputStream in, long limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) != -1; ) {
            out.write(buffer, 0, n);
            if (out.size() > limit) throw new IOException("Entrée d’Atlas trop volumineuse.");
        }
        return out.toByteArray();
    }

    private static String hex(byte[] bytes) {
        StringBuilder b = new StringBuilder(bytes.length * 2);
        for (byte x : bytes) b.append(String.format(Locale.ROOT, "%02x", x & 0xff));
        return b.toString();
    }
}
