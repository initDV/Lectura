package io.github.initdv.lectura;

import java.io.File;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import org.json.JSONObject;

/**
 * Contrôle de tous les domaines publiés, avec le code réel de l’application (HoloAtlas), en CI.
 * Usage : HoloIndexCheck <dossier>
 * Le dossier contient packs-index.json et, pour chaque domaine de l’index : <slug>-latest.zip, <slug>-catalog.json,
 * icon-<slug>.svg, miniatures-<slug>.zip (noms de la Release). Vérifie, pour chaque domaine :
 * l’index est lu par HoloAtlas.parseIndex ; icône, catalogue et miniatures sont acceptés par HoloAtlas.asset ;
 * tailles et SHA-256 des fichiers téléchargés correspondent à l’index ; le catalogue est lu par HoloAtlas.parseCatalog
 * avec le nombre d’hologrammes annoncé ; le ZIP du pack contient un JSON par identifiant du catalogue ; le ZIP de
 * miniatures contient exactement les fichiers `thumb` du catalogue.
 */
public final class HoloIndexCheck {
    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        byte[] indexBytes = Files.readAllBytes(new File(dir, "packs-index.json").toPath());
        List<HoloAtlas.Pack> packs = HoloAtlas.parseIndex(indexBytes);
        check(packs.size() == 5, "index : " + packs.size() + " domaines lus par le code de l’application (attendu 5)");

        int total = 0;
        for (HoloAtlas.Pack p : packs) {
            System.out.println("--- " + p.slug + " " + p.version + " (" + p.count + " hologrammes)");
            check(p.icon != null, p.slug + " : icône acceptée par le code de l’application");
            check(p.catalog != null, p.slug + " : catalogue accepté par le code de l’application");
            check(p.miniatures != null, p.slug + " : miniatures acceptées par le code de l’application");
            if (p.icon == null || p.catalog == null || p.miniatures == null) {
                failures++;
                continue;
            }

            File icon = new File(dir, "icon-" + p.slug + ".svg");
            check(icon.length() == p.icon.size && HoloAtlas.digest(icon).equals(p.icon.sha256),
                p.slug + " : icône, taille et SHA-256 conformes à l’index");

            File catFile = new File(dir, p.slug + "-catalog.json");
            byte[] catBytes = Files.readAllBytes(catFile.toPath());
            check(catBytes.length == p.catalog.size && HoloAtlas.digest(catBytes).equals(p.catalog.sha256),
                p.slug + " : catalogue, taille et SHA-256 conformes à l’index");
            List<HoloAtlas.Hologram> items = HoloAtlas.parseCatalog(catBytes, p.domainId);
            check(items.size() == p.count, p.slug + " : " + items.size() + " hologrammes lus (index " + p.count + ")");
            total += items.size();

            File zip = new File(dir, p.slug + "-latest.zip");
            check(zip.length() == p.size && HoloAtlas.digest(zip).equals(p.sha256),
                p.slug + " : pack ZIP, taille et SHA-256 conformes à l’index");
            Set<String> ids = new HashSet<>();
            try (ZipFile archive = new ZipFile(zip)) {
                for (java.util.Enumeration<? extends java.util.zip.ZipEntry> e = archive.entries(); e.hasMoreElements(); ) {
                    java.util.zip.ZipEntry entry = e.nextElement();
                    String name = entry.getName();
                    if (entry.isDirectory() || !name.endsWith(".json") || name.endsWith("manifest.json")) continue;
                    byte[] bytes = archive.getInputStream(entry).readAllBytes();
                    ids.add(new JSONObject(new String(bytes, "UTF-8")).getString("id"));
                }
            }
            Set<String> catalogIds = new HashSet<>();
            for (HoloAtlas.Hologram h : items) catalogIds.add(h.id);
            check(ids.equals(catalogIds), p.slug + " : identifiants du ZIP = identifiants du catalogue (" + ids.size() + ")");

            File thumbs = new File(dir, "miniatures-" + p.slug + ".zip");
            check(thumbs.length() == p.miniatures.size && HoloAtlas.digest(thumbs).equals(p.miniatures.sha256),
                p.slug + " : miniatures, taille et SHA-256 conformes à l’index");
            Set<String> expectedThumbs = new HashSet<>();
            for (HoloAtlas.Hologram h : items) expectedThumbs.add(h.thumb);
            try (ZipFile archive = new ZipFile(thumbs)) {
                Map<String, String> names = HoloAtlas.thumbEntries(archive);
                check(names.keySet().equals(expectedThumbs) && names.size() == items.size(),
                    p.slug + " : miniatures du ZIP = fichiers `thumb` du catalogue (" + names.size() + ")");
            }
        }
        check(total == 400, "total : " + total + " hologrammes dans les cinq domaines (attendu 400)");

        if (failures > 0) {
            System.out.println(failures + " échec(s).");
            System.exit(1);
        }
        System.out.println("Tous les contrôles passent.");
    }
}
