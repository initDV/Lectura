package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fenêtres d’affichage des hologrammes, calées sur la lecture. Les placements viennent du pré-planificateur
 * (HoloPreplanner) : chacun est un intervalle de caractères du texte, converti en temps de lecture à partir des
 * segments parlés. Les fenêtres ne se chevauchent pas. Calculé une fois par texte, donc identique à la lecture
 * et à l’export.
 */
final class HoloPlan {
    /** Durée minimale d’un hologramme, pour qu’une phrase courte laisse le temps de le voir. */
    static final long MIN_SHOW_MS = 2500;

    static final class Window {
        final String id, title;
        final double from;
        double to;

        Window(String id, String title, double from, double to) {
            this.id = id;
            this.title = title;
            this.from = from;
            this.to = to;
        }
    }

    private final List<Window> windows;
    final HoloCatalog catalog;

    private HoloPlan(List<Window> windows, HoloCatalog catalog) {
        this.windows = Collections.unmodifiableList(windows);
        this.catalog = catalog;
    }

    /** Fenêtre active à {@code ms}, ou null. */
    Window at(double ms) {
        int a = -1, b = windows.size() - 1;
        while (a < b) {
            int m = (a + b + 1) >>> 1;
            if (windows.get(m).from <= ms) a = m; else b = m - 1;
        }
        if (a < 0) return null;
        Window w = windows.get(a);
        return ms < w.to ? w : null;
    }

    int size() { return windows.size(); }

    /**
     * Fenêtres des placements dont le début tombe dans un segment parlé de {@code timeline}. Passer le script
     * entier, ou une partie : un placement n’est compté que dans le segment qui contient son début.
     * Un même hologramme ne réapparaît pas avant {@code minDelayMs}.
     */
    static HoloPlan fromPlacements(List<HoloPreplanner.Placement> placements, List<Script.Segment> timeline,
                                   HoloCatalog catalog, long minDelayMs) {
        List<Window> out = new ArrayList<>();
        Map<String, Double> lastShown = new HashMap<>();
        for (HoloPreplanner.Placement p : placements) {
            Script.Segment owner = containing(timeline, p.from);
            if (owner == null || catalog.item(p.id) == null) continue;
            double start = timeAt(owner, p.from);
            Double last = lastShown.get(p.id);
            if (last != null && start - last < minDelayMs) continue;
            double end = timeAt(owner, Math.min(p.to, owner.end));
            double to = Math.max(end, start + MIN_SHOW_MS);
            if (!out.isEmpty()) {
                Window previous = out.get(out.size() - 1);
                if (previous.to > start) previous.to = start;
            }
            out.add(new Window(p.id, p.title, start, to));
            lastShown.put(p.id, start);
        }
        return new HoloPlan(out, catalog);
    }

    /** Segment parlé qui contient la position {@code pos} (caractères du texte), ou null. */
    static Script.Segment containing(List<Script.Segment> timeline, int pos) {
        for (Script.Segment s : timeline) {
            if (s.type == Script.SPOKEN && s.start <= pos && pos < s.end) return s;
        }
        return null;
    }

    /** Temps (ms) de la position {@code pos} dans le segment parlé {@code s}, réparti sur la parole. */
    static double timeAt(Script.Segment s, int pos) {
        double spoken = Math.max(0, Math.min(s.to, s.speechEnd < 0 ? s.to : s.speechEnd) - s.from);
        double fraction = Math.max(0, Math.min(1, (pos - s.start) / (double) Math.max(1, s.end - s.start)));
        return s.from + spoken * fraction;
    }
}
