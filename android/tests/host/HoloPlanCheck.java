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

    /** Délai de répétition réglé par défaut (holoDelai = 20 s). */
    static final long DELAY_MS = 20_000;

    /** Segment parlé de test : mêmes champs que Script.Segment, sans Android. */
    static final class Seg implements HoloPlan.Timed {
        final int start, end;
        final double from, to, speechEnd;

        Seg(int start, int end, double from, double to) {
            this.start = start;
            this.end = end;
            this.from = from;
            this.to = to;
            this.speechEnd = -1;
        }

        @Override public int textStart() { return start; }
        @Override public int textEnd() { return end; }
        @Override public boolean spoken() { return true; }
        @Override public double fromMs() { return from; }
        @Override public double toMs() { return to; }
        @Override public double speechEndMs() { return speechEnd; }
    }

    /** Une phrase par segment parlé, débit de parole de HoloPreplanner, pause de 250 ms, 600 ms entre paragraphes. */
    static List<HoloPlan.Timed> timeline(String text) {
        List<HoloPlan.Timed> out = new ArrayList<>();
        double t = 0;
        for (int[] b : HoloPreplanner.blocks(text)) {
            for (int[] s : HoloPreplanner.sentences(text, b[0], b[1])) {
                double dur = (s[1] - s[0]) * 1000.0 / HoloPreplanner.CHARS_PER_SECOND;
                out.add(new Seg(s[0], s[1], t, t + dur));
                t += dur + 250;
            }
            t += 600;
        }
        return out;
    }

    private static boolean sameWindow(HoloPlan.Window a, HoloPlan.Window b) {
        if (a == null || b == null) return a == b;
        return a.id.equals(b.id) && a.from == b.from;
    }

    public static void main(String[] args) throws Exception {
        List<HoloTriggers.Entry> entries = loadEntries(new File(args[0]));
        HoloPreplannerCheck.LexiconGate gate =
            new HoloPreplannerCheck.LexiconGate(new JSONObject(read(new File(args[2]))));
        JSONArray corpus = new JSONArray(read(new File(args[1])));
        List<String> pool = new ArrayList<>();
        for (int c = 0; c < corpus.length(); c++) pool.add(corpus.getJSONObject(c).getString("texte"));

        // Lecture progressive : le plan d’une partie synthétisée doit donner, à tout instant déjà atteint,
        // les mêmes fenêtres que le plan complet (même texte, mêmes temps, même délai entre répétitions).
        // Un bloc unique expositif (contexte technique) est le pire cas : il donne le plus de fenêtres.
        List<String> cases = new ArrayList<>(pool);
        List<String> contexts = new ArrayList<>();
        for (int c = 0; c < pool.size(); c++) contexts.add(HoloPreplanner.CONTEXT_AUTO);
        cases.add(longText(pool, 3000, true));
        contexts.add(HoloPreplanner.CONTEXT_AUTO);
        cases.add(longText(pool, 1000, false));
        contexts.add(HoloPreplanner.CONTEXT_TECHNIQUE);
        int cuts = 0, instants = 0, mismatches = 0;
        for (int i = 0; i < cases.size(); i++) {
            String texte = cases.get(i);
            List<HoloPreplanner.Placement> placements = HoloPreplanner.plan(texte, entries, gate, contexts.get(i)).placements;
            List<HoloPlan.Timed> timeline = timeline(texte);
            HoloPlan full = HoloPlan.fromPlacements(placements, timeline, id -> true, null, DELAY_MS);
            int step = Math.max(1, timeline.size() / 12);
            for (int c = step; c < timeline.size(); c += step) {
                HoloPlan part = HoloPlan.fromPlacements(placements, timeline.subList(0, c), id -> true, null, DELAY_MS);
                double cutoff = timeline.get(c).fromMs();
                cuts++;
                for (double t = 0; t < cutoff; t += 50) {
                    instants++;
                    if (!sameWindow(full.at(t), part.at(t))) mismatches++;
                }
            }
        }
        check(mismatches == 0, "cohérence : plan partiel = plan complet à chaque instant atteint ("
            + cuts + " coupures, " + instants + " instants, " + mismatches + " écart(s))");

        System.out.println("== Temps de planification (JVM de la CI, pas un téléphone) ==");
        int[] sizes = {1000, 3000, 10000};
        for (int words : sizes) {
            for (boolean paragraphs : new boolean[] {true, false}) {
                String text = longText(pool, words, paragraphs);
                String context = paragraphs ? HoloPreplanner.CONTEXT_AUTO : HoloPreplanner.CONTEXT_TECHNIQUE;
                HoloPreplanner.Result[] last = new HoloPreplanner.Result[1];
                double ms = medianMillis(() -> last[0] = HoloPreplanner.plan(text, entries, gate, context), 2, 5);
                String shape = paragraphs ? "paragraphes" : "bloc, technique";
                System.out.println(String.format("%6d mots, %-12s : médiane %7.0f ms, %d candidats, %d placements",
                    words, shape, ms, last[0].candidates, last[0].placements.size()));
                check(ms < BUDGET_MS, "planification sous le plafond : " + words + " mots, " + shape);
            }
        }

        System.out.println(failures == 0 ? "Tous les tests de planification sont verts." : failures + " échec(s).");
        System.exit(failures == 0 ? 0 : 1);
    }
}
