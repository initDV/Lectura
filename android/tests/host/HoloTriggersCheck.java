package io.github.initdv.lectura;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Tests du moteur de déclencheurs (JVM). Données réelles : fixture des 100 hologrammes du processeur ;
 * cas synthétiques pour les pièges (terme partagé, égalité, délai, mots entiers, accents).
 * Usage : HoloTriggersCheck tests/fixtures/holo/processeur-declencheurs.json
 */
public final class HoloTriggersCheck {
    private static int failures = 0;
    private static int passed = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (ok) passed++; else failures++;
    }

    private static HoloTriggers.Entry entry(String id, String... triggers) {
        return new HoloTriggers.Entry(id, id, Arrays.asList(triggers));
    }

    private static List<HoloTriggers.Entry> realEntries(File fixture) throws Exception {
        JSONArray rows = new JSONArray(new String(Files.readAllBytes(fixture.toPath()), "UTF-8"));
        List<HoloTriggers.Entry> out = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);
            List<String> triggers = new ArrayList<>();
            JSONArray t = o.getJSONArray("triggers");
            for (int j = 0; j < t.length(); j++) triggers.add(t.getString(j));
            out.add(new HoloTriggers.Entry(o.getString("id"), o.getString("title"), triggers));
        }
        return out;
    }

    private static String idOf(HoloTriggers.Pick p) { return p == null ? "" : p.id; }

    private static boolean has(HoloTriggers engine, String phrase, String id) {
        for (HoloTriggers.Pick p : engine.scores(phrase)) if (p.id.equals(id)) return true;
        return false;
    }

    public static void main(String[] args) throws Exception {
        File fixture = new File(args.length > 0 ? args[0] : "tests/fixtures/holo/processeur-declencheurs.json");
        List<HoloTriggers.Entry> real = realEntries(fixture);
        check(real.size() == 100, "fixture : 100 hologrammes du processeur (" + real.size() + ")");

        // ---- Données réelles -------------------------------------------------------------
        HoloTriggers cpu = new HoloTriggers(real, HoloTriggers.DEFAULT_COOLDOWN_MS);
        check(!has(cpu, "Le cache L1 accélère les lectures", "cpu-001-system-overview"),
            "« le cache L1 » ne fait pas apparaître le processeur complet (CPU-001)");
        // « cache L1 » seul : CPU-031 (instructions) et CPU-032 (données) sont à égalité, ce qui est juste.
        List<HoloTriggers.Pick> cache = cpu.scores("Le cache L1 accélère les lectures");
        check(!cache.isEmpty() && (cache.get(0).id.equals("cpu-031-cache-l1-instructions") || cache.get(0).id.equals("cpu-032-l1-data-cache")),
            "« le cache L1 » choisit un cache L1 (meilleur : " + idOf(cache.isEmpty() ? null : cache.get(0)) + ")");
        check(cache.size() == 2 && Math.abs(cache.get(0).score - cache.get(1).score) < 1e-9,
            "« le cache L1 » : les deux caches L1 sont à égalité (départage par délai)");
        check(idOf(new HoloTriggers(real, 0).pick("le cache L1 de données", 0)).equals("cpu-032-l1-data-cache"),
            "« cache L1 de données » choisit CPU-032");
        check(idOf(new HoloTriggers(real, 0).pick("le cache L1 d’instruction", 0)).equals("cpu-031-cache-l1-instructions"),
            "« cache L1 d’instruction » choisit CPU-031");

        List<HoloTriggers.Pick> alu = cpu.scores("L'ALU et l'addition des entiers");
        check(!alu.isEmpty() && alu.get(0).id.equals("cpu-013-alu-addition"),
            "« l'ALU et l'addition » choisit CPU-013 (meilleur : " + idOf(alu.isEmpty() ? null : alu.get(0)) + ")");

        check(cpu.scores("Bonjour, comment ça va aujourd’hui ?").isEmpty(), "phrase sans aucun terme : aucun hologramme");
        check(cpu.scores("le la les et du des").isEmpty(), "phrase de mots vides seulement : aucun hologramme");
        check(cpu.weightOf("processeur") < cpu.minScore(),
            "« processeur » (partagé par 26 hologrammes) ne déclenche rien seul : poids " + String.format("%.2f", cpu.weightOf("processeur"))
                + " < seuil " + String.format("%.2f", cpu.minScore()));
        check(cpu.weightOf("emib") > cpu.minScore(), "« emib » (terme rare) déclenche seul");

        HoloTriggers timed = new HoloTriggers(real, HoloTriggers.DEFAULT_COOLDOWN_MS);
        check(idOf(timed.pick("ALU addition", 0)).equals("cpu-013-alu-addition"), "délai : premier affichage de CPU-013");
        check(timed.pick("ALU addition", 5_000) == null, "délai : pas de réaffichage de CPU-013 à 5 s");
        check(idOf(timed.pick("ALU addition", 20_000)).equals("cpu-013-alu-addition"), "délai : réaffichage à 20 s");

        // ---- Cas synthétiques -------------------------------------------------------------
        List<HoloTriggers.Entry> shared = new ArrayList<>();
        for (int i = 0; i < 9; i++) shared.add(entry("commun-" + i, "processeur"));
        shared.add(entry("amd", "processeur amd"));
        HoloTriggers s = new HoloTriggers(shared, 0);
        check(s.scores("processeur").isEmpty(), "terme partagé par 10 hologrammes : seul, il ne déclenche rien");
        check(idOf(s.pick("processeur amd", 0)).equals("amd"), "terme partagé + terme rare : le rare gagne");

        HoloTriggers words = new HoloTriggers(Arrays.asList(entry("cache-rare", "cache", "fitvite"), entry("autre", "xylophone", "fitvite2")), 0);
        check(!has(words, "une cachette secrète", "cache-rare"), "mots entiers : « cache » ne correspond pas à « cachette »");
        check(has(words, "Le CACHE, s’il vous plaît", "cache-rare"), "casse et ponctuation : « CACHE, » correspond à « cache »");

        HoloTriggers accents = new HoloTriggers(Arrays.asList(entry("memoire", "mémoire vive"), entry("autre", "disque dur")), 0);
        check(has(accents, "la MEMOIRE VIVE est rapide", "memoire"), "accents : « MEMOIRE VIVE » correspond à « mémoire vive »");
        check(has(accents, "de la mémoire vive", "memoire"), "accents : « mémoire vive » avec accents correspond aussi");

        HoloTriggers sum = new HoloTriggers(Arrays.asList(entry("deux", "alpha", "beta"), entry("un", "alpha", "gamma"), entry("autre", "delta")), 0);
        check(idOf(sum.pick("alpha beta", 0)).equals("deux"), "score : deux termes présents battent un seul");

        HoloTriggers single = new HoloTriggers(Arrays.asList(entry("seul", "rare")), 0);
        check(idOf(single.pick("un mot rare", 0)).equals("seul"), "un seul hologramme installé : son terme unique déclenche");

        HoloTriggers all = new HoloTriggers(Arrays.asList(entry("a1", "outil"), entry("a2", "outil", "marteau"), entry("a3", "outil", "scie")), 0);
        check(all.scores("outil").isEmpty(), "terme présent dans tous les hologrammes : jamais seul");

        // Égalité : A et B portent chacun un terme unique de même poids.
        HoloTriggers eq = new HoloTriggers(Arrays.asList(entry("a", "turbo", "vitesse"), entry("b", "turbo", "vitesse")), 1_000);
        check(idOf(eq.pick("turbo vitesse", 0)).equals("a"), "égalité : premier choix, le plus ancien identifiant (a)");
        check(idOf(eq.pick("turbo vitesse", 1_000)).equals("b"), "égalité : a est en délai, b est choisi");
        check(idOf(eq.pick("turbo vitesse", 30_000)).equals("a"),
            "égalité : les deux sont libres, le moins récemment affiché (a, à 0 ms) gagne");

        // Un seul affichage à la fois : pick ne renvoie qu’un hologramme, et le meilleur.
        List<HoloTriggers.Entry> ranking = new ArrayList<>(Arrays.asList(entry("fort", "rouge", "bleu"), entry("faible", "rouge", "vert")));
        for (int i = 0; i < 8; i++) ranking.add(entry("remplissage-" + i, "mot" + i));
        HoloTriggers best = new HoloTriggers(ranking, 0);
        List<HoloTriggers.Pick> ranked = best.scores("rouge bleu");
        check(ranked.size() == 2 && ranked.get(0).id.equals("fort") && ranked.get(0).score > ranked.get(1).score,
            "classement : le meilleur score est en tête, « faible » reste au-dessus du seuil");
        check(idOf(best.pick("rouge bleu", 0)).equals("fort"), "un seul hologramme est choisi (le meilleur)");

        System.out.println(failures == 0
            ? "RESULTAT : " + passed + " contrôles réussis."
            : "RESULTAT : " + failures + " contrôle(s) en échec sur " + (passed + failures) + ".");
        System.exit(failures == 0 ? 0 : 1);
    }
}
