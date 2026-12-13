package io.github.initdv.lectura;

/**
 * Cadences de dessin à l’écran et d’export, et décision automatique. Logique pure, sans Android : vérifiée
 * sur la JVM (tests/host).
 *
 * Le temps vient toujours de l’horloge : la cadence ne change que la fréquence d’échantillonnage, jamais la
 * durée ni la position de la lecture. La cadence visée est {@link #LEVELS} ; le décideur {@link Governor}
 * baisse quand l’appareil ne tient pas la cible ou chauffe, et remonte après un palier stable.
 */
final class FrameCadence {
    /** Réglage « fréquence maximale de l’écran ». */
    static final int MAX = 0;
    /** Réglage automatique : la cadence suit ce que l’appareil tient, en visant 60. */
    static final int AUTO = -1;
    /** Défaut : automatique. */
    static final int DISPLAY_DEFAULT = AUTO;
    static final int EXPORT_DEFAULT = AUTO;
    /** Cadences que le mode automatique peut choisir, de la plus haute à la plus basse. */
    static final int[] LEVELS = {60, 45, 30};
    /** Avance sur le battement d’écran, en ms. */
    static final double SLACK_MS = 4;
    /** Repos : 15 i/s suffisent pour les mouvements lents. */
    static final long IDLE_MS = 60;
    /** Écran assombri : 8 i/s. */
    static final long DIMMED_MS = 125;

    static final String QUALITY_AUTO = "auto";
    static final String QUALITY_STANDARD = "standard";
    static final String QUALITY_HIGH = "eleve";
    static final String QUALITY_MAX = "maximal";

    /** Niveaux thermiques (PowerManager.THERMAL_STATUS_*) : à partir de « modéré », on baisse la cadence. */
    static final int THERMAL_NONE = 0;
    static final int THERMAL_WARN = 2;
    static final int THERMAL_SEVERE = 3;

    private FrameCadence() {}

    /** Réglage d’écran enregistré : 30, 60, {@link #MAX}, ou {@link #AUTO} (valeur inconnue comprise). */
    static int displayTarget(int setting) {
        return setting == 30 || setting == 60 || setting == MAX ? setting : AUTO;
    }

    /** Réglage d’export enregistré : 30, 60, ou {@link #AUTO}. */
    static int exportTarget(int setting) {
        return setting == 30 || setting == 60 ? setting : AUTO;
    }

    /** Durée d’une image en ms, pour une cadence (ou la fréquence de l’écran si la cadence vaut 0). */
    static double intervalMs(int fps, double displayHz) {
        return 1000.0 / (fps > 0 ? fps : displayHz);
    }

    /** Délai à passer au planificateur d’écran pour viser l’intervalle donné (repos et écran assombri). */
    static long delayFor(double intervalMs) {
        return Math.max(1, Math.round(intervalMs - SLACK_MS));
    }

    /** Plus grand intervalle de rafraîchissement de l’hologramme à l’export : une image sur trois (10 i/s à 30). */
    static final int HOLO_EVERY_MAX = 3;
    /** Part de la durée d’une image que le dessin peut prendre ; le reste garde une marge. */
    static final double HOLO_BUDGET = 0.8;

    /**
     * Rafraîchissement de l’hologramme à l’export : le plus petit nombre N d’images (1 à 3) entre deux rafraîchissements
     * tel que {@code scène + hologramme / N} tienne dans le budget d’une image. Si même N = 3 ne tient pas, 3 est rendu.
     * Entrées en ms : coût d’un rafraîchissement de l’hologramme, coût de la scène sans lui, durée d’une image.
     */
    static int holoEvery(double holoMs, double sceneMs, double slotMs) {
        if (holoMs <= 0) return 1;
        double room = HOLO_BUDGET * slotMs - Math.max(0, sceneMs);
        if (room <= 0) return HOLO_EVERY_MAX;
        int n = (int) Math.ceil(holoMs / room);
        return Math.max(1, Math.min(HOLO_EVERY_MAX, n));
    }

    /** Vrai si la scène et l’hologramme rafraîchi toutes les {@code every} images tiennent le budget d’une image. */
    static boolean holoFits(double holoMs, double sceneMs, double slotMs, int every) {
        return Math.max(0, sceneMs) + Math.max(0, holoMs) / Math.max(1, every) <= HOLO_BUDGET * slotMs;
    }

    /** Régime de la mesure de dessin : export, lecture, ou repos (la scène ne se redessine qu’au besoin). */
    static String regime(boolean recording, boolean playing) {
        return recording ? "export" : playing ? "lecture" : "repos";
    }

    /** Préréglage de qualité : {réglage d’écran, réglage d’export}, comme enregistrés. */
    static int[] preset(String quality) {
        if (QUALITY_STANDARD.equals(quality)) return new int[] {AUTO, 30};
        if (QUALITY_HIGH.equals(quality)) return new int[] {AUTO, 60};
        if (QUALITY_MAX.equals(quality)) return new int[] {MAX, 60};
        return new int[] {AUTO, AUTO};
    }

    /** Préréglage correspondant à deux réglages ; sans correspondance exacte, « automatique ». */
    static String qualityOf(int display, int export) {
        if (display == MAX) return QUALITY_MAX;
        if (display == AUTO && export == 30) return QUALITY_STANDARD;
        if (display == AUTO && export == 60) return QUALITY_HIGH;
        return QUALITY_AUTO;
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

    /**
     * Cadenceur calé sur les battements d’écran. Chaque créneau dure {@code intervalMs} ; un dessin a lieu au
     * premier battement à moins de {@link #SLACK_MS} du créneau. Les créneaux s’enchaînent sans dérive, donc
     * 45 i/s sur un écran à 60 Hz donne bien 45 dessins par seconde en moyenne (un délai fixe ne le peut pas).
     */
    static final class Pacer {
        private double intervalMs;
        private double next = Double.NaN;

        Pacer(double intervalMs) {
            this.intervalMs = intervalMs;
        }

        /** Change la cible sans effacer le créneau en cours. */
        void setIntervalMs(double intervalMs) {
            this.intervalMs = intervalMs;
        }

        /** Vrai si un dessin doit avoir lieu au battement {@code nowMs} ; le créneau suivant est alors réservé. */
        boolean due(double nowMs) {
            if (Double.isNaN(next) || nowMs - next >= -SLACK_MS) {
                // En retard d’un créneau entier : on repart de maintenant au lieu de rattraper par rafales.
                next = Double.isNaN(next) || nowMs - next > intervalMs ? nowMs + intervalMs : next + intervalMs;
                return true;
            }
            return false;
        }
    }

    /**
     * Décideur de cadence. Appelé une fois par seconde avec la cadence obtenue sur 2 s (NaN si pas assez de
     * dessins) et le niveau thermique. Baisse après deux mesures sous 90 % de la cible, ou tout de suite
     * (une étape par deux secondes) si l’appareil chauffe. Remonte seulement si la cadence tient 96 % de la
     * cible et que l’attente est écoulée. Une chute dans les 30 s qui suivent une remontée est un essai raté :
     * l’attente double (plafond 2 min). L’attente ne revient au minimum qu’après 2 min sans remontée.
     */
    static final class Governor {
        static final double DROP_RATIO = 0.90;
        static final double KEEP_RATIO = 0.96;
        static final long WARMUP_MS = 2000;
        static final long HOLD_MIN_MS = 10000;
        static final long HOLD_MAX_MS = 120000;
        /** Chute dans ce délai après une remontée : la remontée n’a pas tenu. */
        static final long FAILED_WITHIN_MS = 30000;
        /** Délai sans remontée au bout duquel l’attente revient au minimum. */
        static final long RESET_MS = 120000;
        private static final long NEVER = Long.MIN_VALUE / 4;

        /** Paliers de ce décideur : écran {@link #LEVELS} ; export {60, 30} (voir {@link #forExport}). */
        private final int[] ladder;
        /** Remontée possible après une baisse. Non pour l’export : un essai à 60 y ferait des trous. */
        private final boolean lifts;
        private final int ceiling;
        private int level;
        private long changedAt = NEVER;
        private long liftedAt = NEVER;
        private long hold = HOLD_MIN_MS;
        private int low;
        private int changes;
        private String reason = "départ";

        /** Décideur d’écran, plafonné à {@code ceilingHz} (60, 45 ou 30), démarrant à {@code startHz}. */
        Governor(int ceilingHz, int startHz) {
            this(ceilingHz, startHz, LEVELS, true);
        }

        /**
         * Décideur d’export : seulement 60 et 30 i/s, sans remontée. Un export qui ne tient pas 60 passe à 30 et
         * y reste jusqu’à la fin : pas de segment à 60 avec des trous, pas de palier 45.
         */
        static Governor forExport(int startHz) {
            return new Governor(60, startHz, new int[] {60, 30}, false);
        }

        private Governor(int ceilingHz, int startHz, int[] ladder, boolean lifts) {
            this.ladder = ladder;
            this.lifts = lifts;
            ceiling = indexOf(ceilingHz);
            level = Math.max(ceiling, indexOf(startHz));
        }

        /** Index du plus haut palier que {@code hz} tient : hz ≥ palier. */
        private int indexOf(int hz) {
            if (hz <= 0 || hz >= ladder[0]) return 0;
            for (int i = 1; i < ladder.length; i++) if (hz >= ladder[i]) return i;
            return ladder.length - 1;
        }

        int target() {
            return ladder[level];
        }

        String reason() {
            return reason;
        }

        /** Nombre de changements de cadence depuis le départ. */
        int changes() {
            return changes;
        }

        /**
         * Une évaluation. {@code achieved} : cadence obtenue sur la fenêtre (NaN si inconnue) ;
         * {@code thermal} : niveau thermique. Retourne la cible à appliquer.
         */
        int update(long nowMs, double achieved, int thermal) {
            if (Double.isNaN(achieved)) return target();
            if (thermal >= THERMAL_WARN) {
                if (nowMs - changedAt >= WARMUP_MS && level < ladder.length - 1) step(nowMs, 1, "chaleur");
                else if (level >= ladder.length - 1) reason = "chaleur, cadence la plus basse";
                return target();
            }
            if (nowMs - changedAt < WARMUP_MS) return target();
            int target = ladder[level];
            if (achieved < target * DROP_RATIO) {
                low++;
                if (low >= 2 && level < ladder.length - 1) {
                    // Chute peu après une remontée : la remontée n’a pas tenu, l’attente double.
                    if (nowMs - liftedAt < FAILED_WITHIN_MS) hold = Math.min(HOLD_MAX_MS, hold * 2);
                    step(nowMs, 1, "ne tient pas " + target + " i/s");
                }
                return target();
            }
            low = 0;
            if (nowMs - liftedAt >= RESET_MS) hold = HOLD_MIN_MS;
            if (lifts && achieved >= target * KEEP_RATIO && level > ceiling && nowMs - changedAt >= hold) {
                step(nowMs, -1, "remonte à " + ladder[level - 1] + " i/s");
                liftedAt = nowMs;
            }
            return target();
        }

        private void step(long nowMs, int direction, String why) {
            level += direction;
            changedAt = nowMs;
            low = 0;
            changes++;
            reason = why;
        }
    }

    /**
     * Grille de cadence de l’export. Chaque segment a sa cadence ; une bascule commence sur la case suivante,
     * de sorte que les horodatages restent croissants et réguliers dans chaque segment. Une case non prise
     * (rendu en retard) apparaît comme une case manquée.
     */
    static final class Grid {
        private long origin;
        private long index0;
        private int fps;
        private long lastUs = -1;
        private int changes;

        Grid(int fps) {
            this.fps = fps;
        }

        int fps() {
            return fps;
        }

        /** Nombre de bascules de cadence pendant l’export. */
        int changes() {
            return changes;
        }

        private long indexAt(long nowUs) {
            return index0 + (nowUs - origin) * fps / 1_000_000L;
        }

        private long timeOf(long index) {
            return origin + (index - index0) * 1_000_000L / fps;
        }

        /** Horodatage (µs) de la dernière case due à {@code nowUs}, ou -1 si aucune nouvelle case n’est due. */
        long due(long nowUs) {
            if (nowUs < origin) return -1;
            long us = timeOf(indexAt(nowUs));
            return us > lastUs ? us : -1;
        }

        /** Nombre de cases manquées entre la dernière image prise et {@code us}. */
        int missed(long us) {
            if (lastUs < 0) return 0;
            long slots = Math.round((us - lastUs) * (double) fps / 1_000_000.0);
            return (int) Math.max(0, slots - 1);
        }

        void commit(long us) {
            lastUs = us;
        }

        /** Bascule vers {@code newFps} ; le nouveau segment commence sur la case suivant {@code nowUs}. */
        void switchTo(int newFps, long nowUs) {
            if (newFps == fps) return;
            long index = indexAt(nowUs) + 1;
            origin = timeOf(index);
            index0 = index;
            fps = newFps;
            changes++;
        }
    }

    /** Cadence réellement obtenue : instants de dessin conservés dans un anneau, lus dans l’ordre. */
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
