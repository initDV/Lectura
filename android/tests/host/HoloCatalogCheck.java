package io.github.initdv.lectura;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;

/**
 * Contrôle du catalogue sur le vrai ZIP du domaine processeur (téléchargé depuis la Release en CI) :
 * installation simulée, chargement des hologrammes, SVG lisibles, moteur sur des phrases réelles.
 * Usage : HoloCatalogCheck <zip> <sha256 attendu> <taille attendue>
 */
public final class HoloCatalogCheck {
    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        File zip = new File(args[0]);
        String sha = args[1];
        long size = Long.parseLong(args[2]);
        File base = Files.createTempDirectory("holo-catalog").toFile();
        File dir = new File(base, "holo-atlas/001-processeur");
        dir.mkdirs();
        Files.copy(zip.toPath(), new File(dir, "0.7.0.zip").toPath(), StandardCopyOption.REPLACE_EXISTING);

        HoloAtlas atlas = new HoloAtlas(base);
        HoloAtlas.Pack pack = new HoloAtlas.Pack("processor", "001-processeur", "Processeur", "0.7.0",
            "https://github.com/initDV/atlas/releases/latest/download/001-processeur-latest.zip", sha, size, 100);
        check(atlas.state(pack) == HoloAtlas.State.INSTALLED, "domaine installé et à jour");

        HoloCatalog catalog = HoloCatalog.load(atlas, Arrays.asList(pack));
        check(catalog.size() == 100, "100 hologrammes lus dans le ZIP (" + catalog.size() + ")");

        HoloCatalog.Item alu = catalog.item("cpu-013-alu-addition");
        check(alu != null && alu.title.contains("ALU"), "CPU-013 présent avec son titre");
        byte[] svg = catalog.svg("cpu-013-alu-addition");
        String text = svg == null ? "" : new String(svg, "UTF-8");
        check(svg != null && svg.length > 1000 && text.contains("<svg"), "SVG de CPU-013 lisible depuis le ZIP");
        check(text.contains("viewBox=\"0 0 480 300\""), "SVG : viewBox 480 × 300 conservé");
        check(catalog.svg("inconnu-000") == null, "identifiant inconnu : aucun SVG");

        HoloTriggers engine = new HoloTriggers(catalog.entries(), HoloTriggers.DEFAULT_COOLDOWN_MS);
        HoloTriggers.Pick pick = engine.pick("L’ALU et l’addition", 0);
        check(pick != null && pick.id.equals("cpu-013-alu-addition"), "phrase réelle : « l'ALU et l'addition » → CPU-013");
        HoloTriggers quiet = new HoloTriggers(catalog.entries(), HoloTriggers.DEFAULT_COOLDOWN_MS);
        check(quiet.pick("Bonjour, je m’appelle Moussa.", 0) == null, "phrase sans terme : rien n’est affiché");

        // Un domaine non installé ne doit jamais entrer dans le catalogue.
        HoloCatalog none = HoloCatalog.load(new HoloAtlas(Files.createTempDirectory("vide").toFile()), Arrays.asList(pack));
        check(none.size() == 0, "domaine non installé : aucun hologramme dans le catalogue");

        System.out.println(failures == 0 ? "RESULTAT : catalogue conforme." : "RESULTAT : " + failures + " contrôle(s) en échec.");
        System.exit(failures == 0 ? 0 : 1);
    }
}
