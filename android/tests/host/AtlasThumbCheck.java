package io.github.initdv.lectura;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.json.JSONObject;

/**
 * Contrôle du ZIP de miniatures publié, avec le code de l’application (HoloAtlas), en CI.
 * Usage : AtlasThumbCheck <packs-index.json> <catalogue.json> <miniatures.zip> <dossier de sortie>
 * Vérifie : taille et SHA-256 d’après l’index ; 100 entrées à plat, une par champ thumb du catalogue ; chaque PNG
 * 240 × 150 avec transparence (lu par HoloAtlas puis décodé par ImageIO) ; la miniature de CPU-013 est extraite.
 */
public final class AtlasThumbCheck {
    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        File indexFile = new File(args[0]);
        File catalogFile = new File(args[1]);
        File zipFile = new File(args[2]);
        File outDir = new File(args[3]);
        outDir.mkdirs();

        JSONObject index = new JSONObject(new String(Files.readAllBytes(indexFile.toPath()), "UTF-8"));
        JSONObject pack = null;
        for (int i = 0; i < index.getJSONArray("packs").length(); i++) {
            JSONObject p = index.getJSONArray("packs").getJSONObject(i);
            if ("001-processeur".equals(p.optString("slug"))) pack = p;
        }
        check(pack != null, "index : domaine 001-processeur présent");
        JSONObject mini = pack.getJSONObject("miniatures");
        JSONObject cat = pack.getJSONObject("catalog");
        System.out.println("index : miniatures url=" + mini.getString("url") + " size=" + mini.getLong("size_bytes")
            + " sha256=" + mini.getString("sha256"));
        check(HoloAtlas.asset(mini) != null, "index : entrée miniatures acceptée par le code de l’application");

        byte[] catalogBytes = Files.readAllBytes(catalogFile.toPath());
        check(catalogBytes.length == cat.getLong("size_bytes") && HoloAtlas.digest(catalogBytes).equals(cat.getString("sha256")),
            "catalogue : taille et SHA-256 conformes à l’index");
        List<HoloAtlas.Hologram> items = HoloAtlas.parseCatalog(catalogBytes, "processor");
        check(items.size() == 100, "catalogue : 100 hologrammes (" + items.size() + ")");
        long size = zipFile.length();
        String sha = HoloAtlas.digest(zipFile);
        check(size == mini.getLong("size_bytes"), "ZIP : taille " + size + " = index " + mini.getLong("size_bytes"));
        check(sha.equals(mini.getString("sha256")), "ZIP : SHA-256 " + sha + " = index");

        Set<String> names = new HashSet<>();
        boolean flat = true;
        try (ZipFile zip = new ZipFile(zipFile)) {
            for (java.util.Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                if (e.getName().contains("/")) flat = false;
                names.add(e.getName());
            }
        }
        Set<String> expected = new HashSet<>();
        for (HoloAtlas.Hologram h : items) expected.add(h.thumb);
        check(flat, "ZIP : entrées à la racine, sans dossier");
        check(names.size() == 100, "ZIP : 100 entrées (" + names.size() + ")");
        check(names.equals(expected), "ZIP : noms identiques aux champs thumb du catalogue");

        Map<String, byte[]> thumbs = HoloAtlas.thumbnails(zipFile, items);
        check(thumbs.size() == 100, "code de l’application : 100 miniatures conformes (" + thumbs.size() + ")");

        int transparentOnly = 0;
        for (HoloAtlas.Hologram h : items) {
            byte[] png = thumbs.get(h.id);
            if (png == null) continue;
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
            if (image == null || image.getWidth() != 240 || image.getHeight() != 150) {
                check(false, "PNG décodé en 240 × 150 : " + h.thumb);
                continue;
            }
            int transparent = 0;
            for (int y = 0; y < 150; y++) for (int x = 0; x < 240; x++) if ((image.getRGB(x, y) >>> 24) == 0) transparent++;
            if (transparent == 0 || transparent == 240 * 150) transparentOnly++;
        }
        check(transparentOnly == 0, "PNG : transparence réelle dans chaque miniature (anomalies : " + transparentOnly + ")");

        int cache = 0;
        for (HoloAtlas.Hologram h : items) if (HoloAtlas.fold(h.title).contains("cache")) cache++;
        System.out.println("recherche « cache » : " + cache + " hologramme(s) attendus dans la liste filtrée");

        HoloAtlas.Hologram cpu13 = null;
        for (HoloAtlas.Hologram h : items) if (h.id.startsWith("cpu-013")) cpu13 = h;
        check(cpu13 != null && thumbs.containsKey(cpu13.id), "CPU-013 présente et conforme");
        if (cpu13 != null && thumbs.containsKey(cpu13.id)) {
            byte[] png = thumbs.get(cpu13.id);
            int[] head = HoloAtlas.pngHeader(png);
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
            int transparent = 0;
            for (int y = 0; y < 150; y++) for (int x = 0; x < 240; x++) if ((image.getRGB(x, y) >>> 24) == 0) transparent++;
            Files.write(new File(outDir, cpu13.thumb).toPath(), png);
            System.out.println("LECTURA_OK miniature " + cpu13.id + " (« " + cpu13.title + " ») : " + head[0] + " × " + head[1]
                + " PNG type couleur " + head[2] + (head[3] == 1 ? " avec tRNS" : "") + " ; "
                + (transparent * 100 / (240 * 150)) + " % de pixels transparents ; " + png.length + " octets");
        }
        System.out.println(failures == 0 ? "RESULTAT : miniatures conformes." : "RESULTAT : " + failures + " contrôle(s) en échec.");
        System.exit(failures == 0 ? 0 : 1);
    }
}
