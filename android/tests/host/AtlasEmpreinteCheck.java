package io.github.initdv.lectura;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Contrôles hôte de l’empreinte Atlas (AtlasEmpreinte), règle slug/nom + packs-index.json.
 * Usage : AtlasEmpreinteCheck [racine slugs index attendu]
 *  - sans argument : contrôles synthétiques seulement ;
 *  - racine : dossier holo-atlas (un sous-dossier par slug, un ZIP par dossier) ;
 *  - slugs : fichier, un slug par ligne (première colonne seulement) ;
 *  - index : packs-index.json de la release ; attendu : empreinte attendue. Code 1 si elle diffère.
 */
public final class AtlasEmpreinteCheck {
    private static int echecs = 0;

    public static void main(String[] args) throws Exception {
        controles();
        if (args.length == 4) concordance(new File(args[0]), new File(args[1]), new File(args[2]), args[3]);
        if (echecs > 0) {
            System.out.println("ÉCHECS : " + echecs);
            System.exit(1);
        }
        System.out.println("AtlasEmpreinteCheck : OK");
    }

    private static void controles() throws Exception {
        File tmp = Files.createTempDirectory("empreinte").toFile();
        byte[] index = "{\"schema_version\":1}".getBytes(StandardCharsets.UTF_8);
        File zip = zip(new File(tmp, "un.zip"), new String[][] {{"a.json", "{}"}, {"sous/b.json", "[1]"}, {"note.txt", "x"}});
        // 1. paquet : JSON seulement, nommés slug/nom
        List<AtlasEmpreinte.Fichier> p = AtlasEmpreinte.paquet("dom", zip);
        verifie("paquet : deux JSON, texte ignoré", p != null && p.size() == 2);
        verifie("paquet : nom préfixé slug/nom", p != null && p.stream().anyMatch(f -> f.nom.equals("dom/sous/b.json")));
        // 2. sha256 : règle NUL, tri global, indépendant de l’ordre, index à plat
        String attendu = manuel(new String[][] {{"dom/a.json", "{}"}, {"dom/sous/b.json", "[1]"}, {"packs-index.json", "{\"schema_version\":1}"}});
        List<AtlasEmpreinte.Fichier> complet = new ArrayList<>(p);
        complet.add(new AtlasEmpreinte.Fichier("packs-index.json", index));
        verifie("sha256 : règle NUL, index à plat", attendu.equals(AtlasEmpreinte.sha256(complet)));
        List<AtlasEmpreinte.Fichier> inverse = new ArrayList<>(complet);
        Collections.reverse(inverse);
        verifie("sha256 : indépendant de l’ordre d’entrée", attendu.equals(AtlasEmpreinte.sha256(inverse)));
        List<AtlasEmpreinte.Fichier> doublon = new ArrayList<>(complet);
        doublon.add(new AtlasEmpreinte.Fichier("dom/a.json", new byte[0]));
        verifie("doublon : empreinte vide", AtlasEmpreinte.sha256(doublon).isEmpty());
        verifie("liste vide : vide", AtlasEmpreinte.sha256(new ArrayList<>()).isEmpty());
        // 3. ZIP illisible et entrée > 16 Mio : null
        File faux = new File(tmp, "faux.zip");
        Files.write(faux.toPath(), "pas un zip".getBytes(StandardCharsets.UTF_8));
        verifie("ZIP illisible : null", AtlasEmpreinte.paquet("dom", faux) == null);
        File grand = zip(new File(tmp, "grand.zip"), new String[][] {{"petit.json", "x"}}, AtlasEmpreinte.MAX_ENTREE + 1);
        verifie("entrée > 16 Mio : null", AtlasEmpreinte.paquet("dom", grand) == null);
        // 4. installé : dossier par slug, un ZIP ; slug sans ZIP ignoré ; deux ZIP : vide ; index absent : vide
        File racine = new File(tmp, "holo-atlas");
        File d1 = new File(racine, "001-x");
        d1.mkdirs();
        Files.copy(zip.toPath(), new File(d1, "1.0.zip").toPath());
        List<String> slugs = Arrays.asList("001-x", "002-vide");
        String attenduInstalle = manuel(new String[][] {{"001-x/a.json", "{}"}, {"001-x/sous/b.json", "[1]"}, {"packs-index.json", "{\"schema_version\":1}"}});
        verifie("installé : un ZIP, slug sans ZIP ignoré", attenduInstalle.equals(AtlasEmpreinte.installee(racine, slugs, index)));
        verifie("installé : index absent : vide", AtlasEmpreinte.installee(racine, slugs, new byte[0]).isEmpty());
        Files.copy(zip.toPath(), new File(d1, "2.0.zip").toPath());
        verifie("installé : deux ZIP dans un dossier : vide", AtlasEmpreinte.installee(racine, slugs, index).isEmpty());
        System.out.println("contrôles synthétiques terminés");
    }

    private static void concordance(File racine, File slugsFile, File indexFile, String attendu) throws IOException {
        List<String> slugs = new ArrayList<>();
        for (String ligne : Files.readAllLines(slugsFile.toPath(), StandardCharsets.UTF_8)) {
            String[] c = ligne.trim().split("\\s+");
            if (c.length >= 1 && !c[0].isEmpty()) slugs.add(c[0]);
        }
        byte[] index = Files.readAllBytes(indexFile.toPath());
        String obtenu = AtlasEmpreinte.installee(racine, slugs, index);
        System.out.println("domaines=" + slugs.size() + " empreinte=" + obtenu);
        System.out.println("attendu =" + attendu);
        verifie("concordance v0.7.5 : empreinte attendue", attendu.equals(obtenu));
    }

    private static void verifie(String nom, boolean ok) {
        System.out.println((ok ? "ok    " : "ÉCHEC ") + nom);
        if (!ok) echecs++;
    }

    private static File zip(File dest, String[][] entrées) throws IOException {
        return zip(dest, entrées, -1);
    }

    /** ZIP avec les entrées données ; si extra > 0, une entrée gros.json de cette taille (zéros). */
    private static File zip(File dest, String[][] entrées, long extra) throws IOException {
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(dest))) {
            for (String[] e : entrées) {
                out.putNextEntry(new ZipEntry(e[0]));
                out.write(e[1].getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
            if (extra > 0) {
                out.putNextEntry(new ZipEntry("gros.json"));
                out.write(new byte[(int) extra]);
                out.closeEntry();
            }
        }
        return dest;
    }

    private static String manuel(String[][] fichiers) throws Exception {
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        for (String[] f : fichiers) {
            sha.update(f[0].getBytes(StandardCharsets.UTF_8));
            sha.update((byte) 0);
            sha.update(f[1].getBytes(StandardCharsets.UTF_8));
            sha.update((byte) 0);
        }
        StringBuilder b = new StringBuilder();
        for (byte x : sha.digest()) b.append(String.format("%02x", x & 0xff));
        return b.toString();
    }
}
