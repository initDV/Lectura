package io.github.initdv.lectura;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Contrôles hôte de l’empreinte Atlas (AtlasEmpreinte).
 * Usage : AtlasEmpreinteCheck [racine correspondance attendu]
 *  - sans argument : contrôles synthétiques seulement ;
 *  - racine : dossier holo-atlas (un sous-dossier par slug, un ZIP par dossier) ;
 *  - correspondance : fichier « slug domain_id » par ligne ;
 *  - attendu : empreinte attendue. Code de sortie 1 si elle diffère.
 */
public final class AtlasEmpreinteCheck {
    private static int echecs = 0;

    public static void main(String[] args) throws Exception {
        controles();
        if (args.length == 3) concordance(new File(args[0]), new File(args[1]), args[2]);
        if (echecs > 0) {
            System.out.println("ÉCHECS : " + echecs);
            System.exit(1);
        }
        System.out.println("AtlasEmpreinteCheck : OK");
    }

    private static void controles() throws Exception {
        File tmp = Files.createTempDirectory("empreinte").toFile();
        // 1. Préfixe domaine et règle : sha256("d/a.json" NUL "{}" NUL)
        File zip = zip(new File(tmp, "un.zip"), new String[][] {{"a.json", "{}"}, {"sous/b.json", "[1]"}, {"note.txt", "x"}});
        List<AtlasEmpreinte.Fichier> p = AtlasEmpreinte.paquet("dom", zip);
        verifie("paquet : deux JSON, texte ignoré", p != null && p.size() == 2);
        verifie("paquet : nom préfixé domaine/nom", p != null && p.stream().anyMatch(f -> f.nom.equals("dom/sous/b.json")));
        String attendu = manuel(new String[][] {{"dom/a.json", "{}"}, {"dom/sous/b.json", "[1]"}});
        verifie("empreinte : règle NUL, trié globalement", attendu.equals(AtlasEmpreinte.sha256(p)));
        // 2. Ordre : la liste donnée dans un autre ordre donne la même empreinte
        List<AtlasEmpreinte.Fichier> inverse = new ArrayList<>(p);
        java.util.Collections.reverse(inverse);
        verifie("empreinte : indépendante de l’ordre d’entrée", attendu.equals(AtlasEmpreinte.sha256(inverse)));
        // 3. Doublon de chemin : refus
        List<AtlasEmpreinte.Fichier> doublon = new ArrayList<>(p);
        doublon.add(new AtlasEmpreinte.Fichier("dom/a.json", new byte[0]));
        verifie("doublon : empreinte vide", AtlasEmpreinte.sha256(doublon).isEmpty());
        // 4. Liste vide : vide
        verifie("liste vide : vide", AtlasEmpreinte.sha256(new ArrayList<>()).isEmpty());
        // 5. ZIP illisible : null, et empreinte de l’installé vide
        File faux = new File(tmp, "faux.zip");
        Files.write(faux.toPath(), "pas un zip".getBytes(StandardCharsets.UTF_8));
        verifie("ZIP illisible : null", AtlasEmpreinte.paquet("dom", faux) == null);
        // 6. Entrée de plus de 16 Mio : null
        File grand = zip(new File(tmp, "grand.zip"), new String[][] {{"petit.json", "x"}}, AtlasEmpreinte.MAX_ENTREE + 1);
        verifie("entrée > 16 Mio : null", AtlasEmpreinte.paquet("dom", grand) == null);
        // 7. Installé : un dossier par slug, un ZIP ; deux ZIP : vide ; domaine sans ZIP : ignoré
        File racine = new File(tmp, "holo-atlas");
        File d1 = new File(racine, "001-x");
        d1.mkdirs();
        Files.copy(zip.toPath(), new File(d1, "1.0.zip").toPath());
        Map<String, String> corr = new HashMap<>();
        corr.put("001-x", "dom");
        corr.put("002-vide", "vide");
        verifie("installé : un ZIP, sans domaine vide", AtlasEmpreinte.installee(racine, corr).equals(attendu));
        Files.copy(zip.toPath(), new File(d1, "2.0.zip").toPath());
        verifie("installé : deux ZIP dans un dossier : vide", AtlasEmpreinte.installee(racine, corr).isEmpty());
        System.out.println("contrôles synthétiques terminés");
    }

    private static void concordance(File racine, File correspondance, String attendu) throws IOException {
        Map<String, String> corr = new HashMap<>();
        for (String ligne : Files.readAllLines(correspondance.toPath(), StandardCharsets.UTF_8)) {
            String[] c = ligne.trim().split("\\s+");
            if (c.length == 2) corr.put(c[0], c[1]);
        }
        String obtenu = AtlasEmpreinte.installee(racine, corr);
        System.out.println("domaines=" + corr.size() + " empreinte=" + obtenu);
        System.out.println("attendu =" + attendu);
        // Diagnostic seulement : même fonction, préfixe = slug au lieu du domain_id.
        Map<String, String> parSlug = new HashMap<>();
        for (String slug : corr.keySet()) parSlug.put(slug, slug);
        System.out.println("variante slug/nom (diagnostic) empreinte=" + AtlasEmpreinte.installee(racine, parSlug));
        verifie("concordance v0.7.5 : empreinte attendue", attendu.equals(obtenu));
    }

    private static void verifie(String nom, boolean ok) {
        System.out.println((ok ? "ok    " : "ÉCHEC ") + nom);
        if (!ok) echecs++;
    }

    private static File zip(File dest, String[][] entrées) throws IOException {
        return zip(dest, entrées, -1);
    }

    /** ZIP avec les entrées données ; si extra > 0, une entrée supplémentaire de cette taille (zéros). */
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
