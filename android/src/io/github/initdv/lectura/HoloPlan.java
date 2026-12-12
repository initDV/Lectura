package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fenêtres d’affichage des hologrammes, calées sur la lecture : une fenêtre par segment parlé qui
 * contient un déclencheur. La fenêtre commence au moment où le premier terme est prononcé.
 * Calculé une fois par lecture ; les fenêtres ne se chevauchent pas.
 */
final class HoloPlan {
    /** Durée minimale d’un hologramme, pour qu’une phrase courte laisse le temps de le voir. */
    static final long MIN_SHOW_MS = 2500;
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");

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

    static HoloPlan compile(List<Script.Segment> parts, HoloCatalog catalog, long cooldownMs) {
        HoloTriggers engine = new HoloTriggers(catalog.entries(), cooldownMs);
        List<Window> out = new ArrayList<>();
        for (Script.Segment s : parts) {
            if (s.type != Script.SPOKEN || s.to <= s.from || s.text.trim().isEmpty()) continue;
            HoloTriggers.Pick pick = engine.pick(s.text, s.from);
            if (pick == null) continue;
            HoloCatalog.Item item = catalog.item(pick.id);
            if (item == null) continue;
            double spoken = Math.max(0, Math.min(s.to, s.speechEnd < 0 ? s.to : s.speechEnd) - s.from);
            double start = s.from + spoken * firstTermOffset(s.text, item.entry) / Math.max(1, s.text.length());
            double to = Math.max(s.to, start + MIN_SHOW_MS);
            if (!out.isEmpty()) {
                Window previous = out.get(out.size() - 1);
                if (previous.to > start) previous.to = start;
            }
            out.add(new Window(item.id, item.title, start, to));
        }
        return new HoloPlan(out, catalog);
    }

    /** Position UTF-16 du premier mot du texte qui est un terme de l’hologramme ; 0 si aucun. */
    static int firstTermOffset(String text, HoloTriggers.Entry entry) {
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            for (String w : HoloTriggers.words(m.group())) if (entry.terms.contains(w)) return m.start();
        }
        return 0;
    }
}
