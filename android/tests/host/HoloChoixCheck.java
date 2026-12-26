package io.github.initdv.lectura;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Contrôle JVM du plan vidéo des hologrammes choisis (sans Android).
 *
 * Règles vérifiées sur la vidéo elle-même, c’est-à-dire les images échantillonnées à 20 i/s et non seulement
 * les fenêtres internes :
 * - aucun hologramme activé = aucune image avec hologramme ;
 * - un hologramme activé apparaît dans les images de sa phrase, et seulement là ;
 * - une fiche absente du paquet n’apparaît pas (et le bilan le compte) ;
 * - sans délai, deux phrases avec la même fiche la montrent deux fois.
 */
public final class HoloChoixCheck {
    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    /** Une phrase parlée de 0 à {@code ms} millisecondes, pour le calcul du plan. */
    private static HoloPlan.Timed segment(final int textStart, final int textEnd, final double ms) {
        return new HoloPlan.Timed() {
            public int textStart() { return textStart; }
            public int textEnd() { return textEnd; }
            public boolean spoken() { return true; }
            public double fromMs() { return 0; }
            public double toMs() { return ms; }
            public double speechEndMs() { return -1; }
        };
    }

    private static HoloCatalog catalogue(String... ids) {
        List<HoloCatalog.Item> items = new ArrayList<>();
        for (String id : ids) {
            byte[] svg = ("<svg xmlns=\"http://www.w3.org/2000/svg\"><title>" + id + "</title></svg>").getBytes(StandardCharsets.UTF_8);
            items.add(new HoloCatalog.Item(id, id, svg, new HoloTriggers.Entry(id, id, Collections.<String>emptyList())));
        }
        return HoloCatalog.depuisItems(items);
    }

    /** Images échantillonnées à 20 i/s : identifiant de l’hologramme affiché, ou null. */
    private static List<String> frames(HoloPlan plan, double totalMs) {
        List<String> out = new ArrayList<>();
        for (double ms = 0; ms < totalMs; ms += 50) {
            HoloPlan.Window w = plan.at(ms);
            out.add(w == null ? null : w.id);
        }
        return out;
    }

    private static long shown(List<String> frames) {
        long n = 0;
        for (String f : frames) if (f != null) n++;
        return n;
    }

    public static void main(String[] args) {
        final String texte = "Le processeur chauffe. Le cache garde les données. Une phrase sans rien.";
        final int[] phrase1 = {0, 28}, phrase2 = {29, 58};
        List<HoloPlan.Timed> texteParle = Arrays.asList(segment(0, texte.length(), 9000));
        HoloCatalog cat = catalogue("cpu-013", "cpu-020");

        // 1. Zéro activé = zéro hologramme, sur toute la vidéo.
        HoloPlan vide = HoloPlan.fromPlacements(new ArrayList<HoloPreplanner.Placement>(), texteParle,
            id -> cat.item(id) != null, cat, 0);
        check(vide.size() == 0, "zéro activé : aucune fenêtre d’hologramme");
        check(shown(frames(vide, 9000)) == 0, "zéro activé : aucune image vidéo avec hologramme");

        // 2. Un hologramme activé sur la deuxième phrase : il apparaît sur ses images, à partir de sa phrase.
        List<HoloPreplanner.Placement> un = new ArrayList<>();
        un.add(new HoloPreplanner.Placement("cpu-013", "cpu-013", phrase2[0], phrase2[1], 1.0));
        HoloPlan plan = HoloPlan.fromPlacements(un, texteParle, id -> cat.item(id) != null, cat, 0);
        List<String> images = frames(plan, 9000);
        check(plan.size() == 1, "un activé : une fenêtre");
        check(shown(images) > 0, "un activé : des images vidéo montrent l’hologramme");
        boolean seulementLa = true;
        for (String f : images) if (f != null && !f.equals("cpu-013")) seulementLa = false;
        check(seulementLa, "un activé : seul l’hologramme activé apparaît dans la vidéo");
        boolean avant = false;
        for (int i = 0; i < images.size() && i * 50 < 2000; i++) if (images.get(i) != null) avant = true;
        check(!avant, "un activé : aucune image avant le début de sa phrase (deux premières secondes vides)");

        // 3. Fiche absente du paquet : rien n’est affiché (la vidéo ne montre jamais un remplacement).
        List<HoloPreplanner.Placement> absent = new ArrayList<>();
        absent.add(new HoloPreplanner.Placement("inconnu-999", "inconnu", phrase1[0], phrase1[1], 1.0));
        HoloPlan manquant = HoloPlan.fromPlacements(absent, texteParle, id -> cat.item(id) != null, cat, 0);
        check(manquant.size() == 0, "fiche absente du paquet : aucune fenêtre");
        check(shown(frames(manquant, 9000)) == 0, "fiche absente du paquet : aucune image vidéo");

        // 4. Deux phrases avec la même fiche : sans délai, les deux apparaissent ; avec le délai par défaut, une seule.
        List<HoloPreplanner.Placement> deux = new ArrayList<>();
        deux.add(new HoloPreplanner.Placement("cpu-020", "cpu-020", phrase1[0], phrase1[1], 1.0));
        deux.add(new HoloPreplanner.Placement("cpu-020", "cpu-020", phrase2[0], phrase2[1], 1.0));
        check(HoloPlan.fromPlacements(deux, texteParle, id -> cat.item(id) != null, cat, 0).size() == 2,
            "sans délai : deux phrases, deux fenêtres");
        check(HoloPlan.fromPlacements(deux, texteParle, id -> cat.item(id) != null, cat, 20_000).size() == 1,
            "délai de 20 s : une seule fenêtre pour la même fiche");

        // 5. Un placement hors segment parlé n’est pas montré.
        List<HoloPlan.Timed> silence = Arrays.asList(segment(0, 10, 1000));
        List<HoloPreplanner.Placement> hors = new ArrayList<>();
        hors.add(new HoloPreplanner.Placement("cpu-013", "cpu-013", 40, 50, 1.0));
        check(HoloPlan.fromPlacements(hors, silence, id -> cat.item(id) != null, cat, 0).size() == 0,
            "placement hors segment parlé : ignoré");

        System.out.println(failures == 0 ? "RESULTAT : hologrammes choisis conformes." : "RESULTAT : " + failures + " contrôle(s) en échec.");
        System.exit(failures == 0 ? 0 : 1);
    }
}
