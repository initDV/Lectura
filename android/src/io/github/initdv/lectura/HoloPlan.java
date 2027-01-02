package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Fenêtres d’affichage des hologrammes, calées sur la lecture. Les placements viennent du pré-planificateur
 * (HoloPreplanner) : chacun est un intervalle de caractères du texte, converti en temps de lecture à partir des
 * segments parlés. Les fenêtres ne se chevauchent pas. Calculé une fois par texte, donc identique à la lecture
 * et à l’export.
 *
 * Lecture progressive : le plan est recalculé sur la partie déjà synthétisée, qui est toujours un préfixe du
 * script complet (mêmes temps, même ordre, même délai). Une fenêtre ne change donc qu’après le dernier instant
 * joué ; {@link #at} donne le même résultat que le plan complet pour tout instant déjà atteint.
 */
final class HoloPlan {
    /** Durée minimale d’un hologramme, pour qu’une phrase courte laisse le temps de le voir. */
    static final long MIN_SHOW_MS = 2500;

    /**
     * Vue minimale d’un segment de texte parlé, pour le calcul des fenêtres sans dépendre d’Android.
     * Script.Segment l’implémente ; les temps sont en millisecondes de lecture.
     */
    interface Timed {
        int textStart();

        int textEnd();

        boolean spoken();

        double fromMs();

        double toMs();

        /** Fin de la parole, ou négatif si le segment n’en a pas (on prend alors toMs). */
        double speechEndMs();
    }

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

    /** Hologrammes de la lecture, en ordre de texte (lecture seule). */
    List<Window> windows() {
        return windows;
    }

    /** Charge tous les SVG des hologrammes validés avant un export. Faux si l’un manque. */
    boolean preload() {
        for (Window w : windows) {
            if (catalog.svg(w.id) == null) return false;
        }
        return true;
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
     * entier, ou une partie cumulée : un placement n’est compté que dans le segment qui contient son début.
     * {@code installed} dit si un hologramme est installé. Un même hologramme ne réapparaît pas avant
     * {@code minDelayMs}.
     */
    static HoloPlan fromPlacements(List<HoloPreplanner.Placement> placements, List<? extends Timed> timeline,
                                   Predicate<String> installed, HoloCatalog catalog, long minDelayMs) {
        List<Window> out = new ArrayList<>();
        Map<String, Double> lastShown = new HashMap<>();
        for (HoloPreplanner.Placement p : placements) {
            Timed owner = containing(timeline, p.from);
            if (owner == null || !installed.test(p.id)) continue;
            double start = timeAt(owner, p.from);
            Double last = lastShown.get(p.id);
            if (last != null && start - last < minDelayMs) continue;
            double end = timeAt(owner, Math.min(p.to, owner.textEnd()));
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
    static Timed containing(List<? extends Timed> timeline, int pos) {
        for (Timed s : timeline) {
            if (s.spoken() && s.textStart() <= pos && pos < s.textEnd()) return s;
        }
        return null;
    }

    /** Temps (ms) de la position {@code pos} dans le segment parlé {@code s}, réparti sur la parole. */
    static double timeAt(Timed s, int pos) {
        double to = s.toMs();
        double speechEnd = s.speechEndMs();
        double spoken = Math.max(0, Math.min(to, speechEnd < 0 ? to : speechEnd) - s.fromMs());
        double fraction = Math.max(0, Math.min(1, (pos - s.textStart()) / (double) Math.max(1, s.textEnd() - s.textStart())));
        return s.fromMs() + spoken * fraction;
    }
}
