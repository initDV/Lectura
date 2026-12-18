package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import org.json.JSONObject;

/**
 * Contrôle du catalogue sur le vrai ZIP du domaine processeur (téléchargé depuis la Release en CI) :
 * installation simulée, chargement des hologrammes, SVG lisibles, moteur sur des phrases réelles.
 * Usage : HoloCatalogCheck <zip> <sha256 attendu> <taille attendue>
 */
public final class HoloCatalogCheck {
    private static int failures = 0;

    private static boolean refused(String json, String domain) {
        try {
            HoloAtlas.parseCatalog(json.getBytes("UTF-8"), domain);
            return false;
        } catch (IOException e) {
            return true;
        }
    }

    /** Logique pure du catalogue, de la recherche et des fichiers publiés (sans réseau). */
    private static void logicChecks() throws Exception {
        String good = "{\"schema_version\":1,\"domain_id\":\"processor\",\"holograms\":["
            + "{\"id\":\"cpu-001-system-overview\",\"title_fr\":\"Processeur dans un ordinateur\",\"thumb\":\"cpu-001.png\"},"
            + "{\"id\":\"cpu-058\",\"title_fr\":\"Apple Silicon et SoC\",\"thumb\":\"cpu-058.png\"}]}";
        List<HoloAtlas.Hologram> items = HoloAtlas.parseCatalog(good.getBytes("UTF-8"), "processor");
        check(items.size() == 2 && items.get(1).id.equals("cpu-058"), "catalogue : deux entrées lues dans l’ordre");
        check(refused(good.replace("\"processor\"", "\"autre\""), "processor"), "catalogue : domaine inattendu refusé");
        check(refused(good.replace("\"schema_version\":1", "\"schema_version\":2"), "processor"), "catalogue : schéma 2 refusé");
        check(refused(good.replace("\"cpu-058\"", "\"CPU 058\""), "processor"), "catalogue : identifiant invalide refusé");
        check(refused(good.replace("cpu-058.png", "../cpu-058.png"), "processor"), "catalogue : miniature hors du ZIP refusée");
        check(refused(good.replace("\"cpu-058\"", "\"cpu-001-system-overview\""), "processor"), "catalogue : identifiant en double refusé");
        check(refused("{\"schema_version\":1,\"domain_id\":\"processor\",\"holograms\":[]}", "processor"), "catalogue : liste vide refusée");

        check(HoloAtlas.filter(items, "  ").size() == 2, "recherche vide : tous les hologrammes");
        check(HoloAtlas.filter(items, "APPLE").size() == 1, "recherche : casse ignorée");
        check(HoloAtlas.filter(items, "ordinateur").size() == 1, "recherche : texte du titre");
        check(HoloAtlas.filter(items, "cpu-058").size() == 1, "recherche : identifiant");
        check(HoloAtlas.filter(items, "zzz").isEmpty(), "recherche sans résultat");
        check(HoloAtlas.fold("Élément").equals("element"), "recherche : accents retirés");

        String sha = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        String url = "https://github.com/initDV/atlas/releases/latest/download/icon-001-processeur.svg";
        check(HoloAtlas.asset(asset(url, sha, 525)) != null, "fichier publié : valide accepté");
        check(HoloAtlas.asset(asset("https://example.com/icon.svg", sha, 525)) == null, "fichier publié : hors Release refusé");
        check(HoloAtlas.asset(asset(url, "xyz", 525)) == null, "fichier publié : empreinte invalide refusée");
        check(HoloAtlas.asset(asset(url, sha, 0)) == null, "fichier publié : taille nulle refusée");
        check(HoloAtlas.asset(asset(url, sha, 5L * 1024 * 1024)) == null, "fichier publié : trop gros refusé");
    }

    private static JSONObject asset(String url, String sha, long size) throws Exception {
        return new JSONObject().put("url", url).put("sha256", sha).put("size_bytes", size);
    }

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        logicChecks();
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
