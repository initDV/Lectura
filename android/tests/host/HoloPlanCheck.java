package io.github.initdv.lectura;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Tests de performance du plan d’hologrammes (JVM). Données réelles : les 400 hologrammes des 5 domaines,
 * le corpus de textes et le lexique émotionnel. Les durées sont celles d’une machine de CI, pas d’un téléphone.
 * Usage : HoloPlanCheck <atlas-400.json> <corpus.json> <sentiments_fr.json>
 */
public final class HoloPlanCheck {
    /** Plafond de sécurité : au-delà, la planification est pathologique (non une simple lenteur de machine). */
    static final double BUDGET_MS = 10_000;

    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    static List<HoloTriggers.Entry> loadEntries(File f) throws Exception {
        JSONArray rows = new JSONArray(read(f));
        List<HoloTriggers.Entry> entries = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);
            List<String> triggers = new ArrayList<>();
            JSONArray t = o.getJSONArray("declencheurs");
            for (int j = 0; j < t.length(); j++) triggers.add(t.getString(j));
            entries.add(new HoloTriggers.Entry(o.getString("id"), o.getString("titre"), triggers));
        }
        return entries;
    }

    /** Texte d’environ {@code words} mots, en répétant les passages du corpus (paragraphes ou un seul bloc). */
    static String longText(List<String> pool, int words, boolean paragraphs) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (int i = 0; n < words; i++) {
            String t = pool.get(i % pool.size()).trim();
            sb.append(t).append(paragraphs ? "\n\n" : " ");
            n += t.split("\\s+").length;
        }
        return sb.toString();
    }

    /** Médiane de {@code runs} exécutions chronométrées, après {@code warmups} exécutions d’échauffement. */
    static double medianMillis(Runnable task, int warmups, int runs) {
        for (int i = 0; i < warmups; i++) task.run();
        double[] t = new double[runs];
        for (int i = 0; i < runs; i++) {
            long t0 = System.nanoTime();
            task.run();
            t[i] = (System.nanoTime() - t0) / 1e6;
        }
        Arrays.sort(t);
        return t[runs / 2];
    }

    public static void main(String[] args) throws Exception {
        List<HoloTriggers.Entry> entries = loadEntries(new File(args[0]));
        HoloPreplannerCheck.LexiconGate gate =
            new HoloPreplannerCheck.LexiconGate(new JSONObject(read(new File(args[2]))));
        JSONArray corpus = new JSONArray(read(new File(args[1])));
        List<String> pool = new ArrayList<>();
        for (int c = 0; c < corpus.length(); c++) pool.add(corpus.getJSONObject(c).getString("texte"));

        System.out.println("== Temps de planification (JVM de la CI, pas un téléphone) ==");
        int[] sizes = {1000, 3000, 10000};
        for (int words : sizes) {
            for (boolean paragraphs : new boolean[] {true, false}) {
                String text = longText(pool, words, paragraphs);
                HoloPreplanner.Result[] last = new HoloPreplanner.Result[1];
                double ms = medianMillis(() -> last[0] = HoloPreplanner.plan(text, entries, gate), 2, 5);
                String shape = paragraphs ? "paragraphes" : "bloc unique";
                System.out.println(String.format("%6d mots, %-12s : médiane %7.0f ms, %d candidats, %d placements",
                    words, shape, ms, last[0].candidates, last[0].placements.size()));
                check(ms < BUDGET_MS, "planification sous le plafond : " + words + " mots, " + shape);
            }
        }

        System.out.println(failures == 0 ? "Tous les tests de planification sont verts." : failures + " échec(s).");
        System.exit(failures == 0 ? 0 : 1);
    }
}
