package io.github.initdv.lectura;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Test d’intégrité du téléchargement d’un pack Atlas, exécuté en CI (JVM, sans émulateur).
 * Utilise le vrai HoloAtlas.java : index publié, téléchargement depuis la Release, SHA-256 lu dans l’index
 * (aucune empreinte en dur), reprise d’un .part, et refus d’une empreinte fausse.
 *
 * Usage : AtlasPackCheck [slug]   (défaut : 001-processeur)
 */
public final class AtlasPackCheck {
    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    private static String sha256(byte[] bytes) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        StringBuilder hex = new StringBuilder();
        for (byte b : md.digest(bytes)) hex.append(String.format(Locale.ROOT, "%02x", b));
        return hex.toString();
    }

    private static byte[] readAll(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) != -1; ) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    private static int countHolograms(File zip) throws IOException {
        int count = 0;
        try (ZipFile z = new ZipFile(zip)) {
            for (java.util.Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                String name = e.nextElement().getName();
                if (name.startsWith("holograms/") && name.endsWith(".svg")) count++;
            }
        }
        return count;
    }

    public static void main(String[] args) throws Exception {
        String slug = args.length > 0 ? args[0] : "001-processeur";
        File base = Files.createTempDirectory("atlas-pack").toFile();
        HoloAtlas.Progress none = (done, total) -> { };

        // 1. Index publié, lu par le code de l’application.
        HoloAtlas atlas = new HoloAtlas(new File(base, "main"));
        List<HoloAtlas.Pack> packs = atlas.fetchIndex();
        HoloAtlas.Pack pack = null;
        for (HoloAtlas.Pack p : packs) if (p.slug.equals(slug)) pack = p;
        check(pack != null, "l’index publie le domaine " + slug);
        if (pack == null) { System.out.println("RESULTAT : échec (domaine absent de l’index)."); System.exit(1); }

        File indexFile = new File(base, "main/holo-atlas/index.json");
        System.out.println("INFO  index sha256 = " + sha256(readAll(indexFile)) + " (" + indexFile.length() + " o)");
        System.out.println("INFO  pack " + pack.slug + " version=" + pack.version + " taille=" + pack.size
            + " sha256=" + pack.sha256 + " holograms=" + pack.count);
        System.out.println("INFO  url = " + pack.url);

        // 2. Téléchargement complet puis vérification.
        long[] lastDone = {0};
        atlas.download(pack, (done, total) -> lastDone[0] = done);
        File zip = new File(base, "main/holo-atlas/" + slug + "/" + pack.version + ".zip");
        check(zip.isFile() && zip.length() == pack.size, "pack téléchargé à la taille indiquée par l’index");
        String computed = HoloAtlas.digest(zip);
        check(computed.equals(pack.sha256), "SHA-256 du pack = SHA-256 de l’index (" + computed + ")");
        check(countHolograms(zip) == pack.count, "le ZIP contient " + pack.count + " hologrammes SVG");
        check(atlas.state(pack) == HoloAtlas.State.INSTALLED, "état : installé");

        // 3. Reprise : un .part de moitié, la suite doit être demandée par Range et l’ensemble doit être valide.
        HoloAtlas resume = new HoloAtlas(new File(base, "resume"));
        File partDir = new File(base, "resume/holo-atlas/" + slug);
        partDir.mkdirs();
        File part = new File(partDir, pack.version + ".zip.part");
        long half = pack.size / 2;
        try (InputStream in = new FileInputStream(zip); OutputStream out = new FileOutputStream(part)) {
            byte[] buf = new byte[65536];
            long left = half;
            for (int n; left > 0 && (n = in.read(buf, 0, (int) Math.min(buf.length, left))) != -1; ) {
                out.write(buf, 0, n);
                left -= n;
            }
        }
        long[] firstDone = {-1};
        resume.download(pack, (done, total) -> { if (firstDone[0] < 0) firstDone[0] = done; });
        File resumed = new File(partDir, pack.version + ".zip");
        check(firstDone[0] >= half, "reprise : le téléchargement repart de l’octet " + half + " (premier point : " + firstDone[0] + ")");
        check(resumed.isFile() && HoloAtlas.digest(resumed).equals(pack.sha256), "reprise : pack complet et SHA-256 conforme");

        // 4. Empreinte fausse : le pack doit être refusé puis supprimé.
        char last = pack.sha256.charAt(pack.sha256.length() - 1);
        String wrong = pack.sha256.substring(0, pack.sha256.length() - 1) + (last == '0' ? '1' : '0');
        HoloAtlas.Pack bad = new HoloAtlas.Pack(pack.domainId, pack.slug, pack.title, pack.version, pack.url,
            wrong, pack.size, pack.count);
        HoloAtlas refusing = new HoloAtlas(new File(base, "wrong"));
        boolean refused = false;
        String message = "";
        try {
            refusing.download(bad, none);
        } catch (IOException e) {
            message = String.valueOf(e.getMessage());
            refused = message.contains("Empreinte incorrecte");
        }
        check(refused, "empreinte fausse : téléchargement refusé (« " + message + " »)");
        File badDir = new File(base, "wrong/holo-atlas/" + slug);
        String[] left = badDir.list();
        check(left == null || left.length == 0, "empreinte fausse : aucun fichier conservé (ni ZIP ni .part)");
        check(!refusing.state(pack).equals(HoloAtlas.State.INSTALLED), "empreinte fausse : le domaine n’est pas marqué installé");

        System.out.println(failures == 0 ? "RESULTAT : tous les contrôles réussissent." : "RESULTAT : " + failures + " contrôle(s) en échec.");
        System.exit(failures == 0 ? 0 : 1);
    }
}
