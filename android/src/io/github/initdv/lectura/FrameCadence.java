package io.github.initdv.lectura;

/**
 * Cadences de dessin à l’écran et d’export. Logique pure, sans Android : vérifiée sur la JVM (tests/host).
 *
 * Un dessin est demandé {@link #SLACK_MS} avant le battement d’écran visé, pour tomber juste dessus.
 * Le temps vient toujours de l’horloge : la cadence ne change que la fréquence d’échantillonnage.
 */
final class FrameCadence {
    /** Réglage « fréquence maximale de l’écran ». */
    static final int MAX = 0;
    /** Défaut : 60 i/s, même sur un écran plus rapide. */
    static final int DISPLAY_DEFAULT = 60;
    /** Avance sur le battement d’écran, en ms. */
    static final double SLACK_MS = 4;
    /** Repos : 15 i/s suffisent pour les mouvements lents. */
    static final long IDLE_MS = 60;
    /** Écran assombri : 8 i/s. */
    static final long DIMMED_MS = 125;

    static final String QUALITY_STANDARD = "standard";
    static final String QUALITY_HIGH = "eleve";
    static final String QUALITY_MAX = "maximal";

    private FrameCadence() {}

    /** Cible d’affichage à partir du réglage enregistré : 30, 60, ou {@link #MAX}. */
    static int displayTarget(int setting) {
        return setting == 30 || setting == 60 ? setting : MAX;
    }

    /** Durée d’une image en ms, pour une cible (ou la fréquence de l’écran si la cible est {@link #MAX}). */
    static double intervalMs(int fps, double displayHz) {
        return 1000.0 / (fps > 0 ? fps : displayHz);
    }

    /** Délai à passer au planificateur d’écran pour viser l’intervalle donné. */
    static long delayFor(double intervalMs) {
        return Math.max(1, Math.round(intervalMs - SLACK_MS));
    }

    /** Préréglage de qualité : {fréquence d’affichage, cadence d’export}. */
    static int[] preset(String quality) {
        if (QUALITY_HIGH.equals(quality)) return new int[] {60, 60};
        if (QUALITY_MAX.equals(quality)) return new int[] {MAX, 60};
        return new int[] {60, 30};
    }

    /** Qualité correspondant à deux réglages ; sans correspondance exacte, « standard ». */
    static String qualityOf(int display, int export) {
        if (display == MAX) return QUALITY_MAX;
        if (display == 60 && export == 60) return QUALITY_HIGH;
        return QUALITY_STANDARD;
    }

    /**
     * Indice du mode d’écran à demander : même résolution que le mode actif, fréquence la plus haute
     * sans dépasser la cible (0 = sans limite). Sans mode à la cible, le plus proche au-dessus.
     * Retourne -1 si la liste est vide.
     */
    static int pickMode(int[] widths, int[] heights, float[] rates, int width, int height, int target) {
        int best = pick(widths, heights, rates, width, height, target, true);
        return best >= 0 ? best : pick(widths, heights, rates, width, height, target, false);
    }

    private static int pick(int[] widths, int[] heights, float[] rates, int width, int height, int target, boolean sameSize) {
        int best = -1;
        int above = -1;
        for (int i = 0; i < rates.length; i++) {
            if (sameSize && (widths[i] != width || heights[i] != height)) continue;
            if (target <= 0 || rates[i] <= target + 0.5f) {
                if (best < 0 || rates[i] > rates[best]) best = i;
            } else if (above < 0 || rates[i] < rates[above]) {
                above = i;
            }
        }
        return best >= 0 ? best : above;
    }

    /** Cadence réellement obtenue : instants de dessin conservés dans un anneau, lus dans l’ordre. */
    /**
     * Cadenceur calé sur les battements d’écran : appelé à chaque battement, il dit si l’intervalle
     * visé est écoulé depuis le dernier dessin. Évite le décalage d’un délai fixe qui tombe entre deux battements.
     */
    static final class Pacer {
        private double intervalMs;
        private double last = Double.NEGATIVE_INFINITY;

        Pacer(double intervalMs) {
            this.intervalMs = intervalMs;
        }

        /** Change la cible sans effacer l’instant du dernier dessin. */
        void setIntervalMs(double intervalMs) {
            this.intervalMs = intervalMs;
        }

        /** Vrai si un dessin doit avoir lieu à {@code nowMs} ; le marque alors comme fait. */
        boolean due(double nowMs) {
            if (nowMs - last >= intervalMs - SLACK_MS) {
                last = nowMs;
                return true;
            }
            return false;
        }
    }

    static final class Stats {
        private final double[] times;
        private int count;
        private int next;

        Stats(int capacity) {
            times = new double[capacity];
        }

        synchronized void mark(double ms) {
            times[next] = ms;
            next = (next + 1) % times.length;
            if (count < times.length) count++;
        }

        /** Résumé des dessins survenus dans les {@code windowMs} dernières ms, à l’instant {@code now}. */
        synchronized Summary summary(double now, double windowMs, double expectedMs) {
            int first = (next - count + times.length) % times.length;
            double[] kept = new double[count];
            int n = 0;
            for (int i = 0; i < count; i++) {
                double t = times[(first + i) % times.length];
                if (now - t <= windowMs) kept[n++] = t;
            }
            if (n < 2) return new Summary(n, 0, 0, 0, 0);
            double minInterval = Double.MAX_VALUE, maxInterval = 0;
            int holes = 0;
            for (int i = 1; i < n; i++) {
                double gap = kept[i] - kept[i - 1];
                minInterval = Math.min(minInterval, gap);
                maxInterval = Math.max(maxInterval, gap);
                if (gap > 1.5 * expectedMs) holes++;
            }
            double span = kept[n - 1] - kept[0];
            return new Summary(n, (n - 1) * 1000.0 / span, 1000.0 / maxInterval, 1000.0 / minInterval, holes);
        }

        static final class Summary {
            final int frames;
            /** Moyenne des images par seconde sur la fenêtre. */
            final double fps;
            /** Cadence instantanée la plus basse (intervalle le plus long). */
            final double minFps;
            /** Cadence instantanée la plus haute (intervalle le plus court). */
            final double maxFps;
            /** Intervalles dépassant 1,5 fois l’attendu : images manquées. */
            final int holes;

            Summary(int frames, double fps, double minFps, double maxFps, int holes) {
                this.frames = frames;
                this.fps = fps;
                this.minFps = minFps;
                this.maxFps = maxFps;
                this.holes = holes;
            }
        }
    }
}
