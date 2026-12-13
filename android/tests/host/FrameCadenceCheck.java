package io.github.initdv.lectura;

/** Vérifie la logique de cadence sur la JVM : délais, choix de mode, statistiques, simulation des battements d’écran. */
public final class FrameCadenceCheck {
    private static int failures;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    /** Dessins simulés : le planificateur d’écran ne déclenche qu’aux battements (période en ms). */
    static double simulatedFps(double period, long delay, int frames) {
        double t = 0;
        for (int i = 0; i < frames; i++) {
            // Le dessin part après le délai, au premier battement qui arrive ensuite.
            double due = t + delay;
            t = Math.ceil(due / period - 1e-9) * period;
        }
        return frames * 1000.0 / t;
    }

    public static void main(String[] args) {
        // Délais : 60 i/s donne 13 ms (16,7 − 4), 30 i/s donne 29 ms, l’ancien réglage était 26 ms.
        check(FrameCadence.delayFor(FrameCadence.intervalMs(60, 60)) == 13, "délai à 60 i/s = 13 ms");
        check(FrameCadence.delayFor(FrameCadence.intervalMs(30, 60)) == 29, "délai à 30 i/s = 29 ms");
        check(FrameCadence.delayFor(FrameCadence.intervalMs(FrameCadence.MAX, 120)) == 4, "délai à la fréquence maximale 120 Hz = 4 ms");

        // Battements simulés : 60 i/s sur un écran à 60 Hz doit tenir 60 images par seconde.
        check(near(simulatedFps(1000 / 60.0, 13, 600), 60, 0.5), "60 i/s sur écran 60 Hz : 60 i/s simulés");
        check(near(simulatedFps(1000 / 120.0, 13, 600), 60, 0.5), "60 i/s sur écran 120 Hz : 60 i/s simulés (un dessin sur deux)");
        check(near(simulatedFps(1000 / 60.0, 29, 300), 30, 0.5), "30 i/s sur écran 60 Hz : 30 i/s simulés");
        check(near(simulatedFps(1000 / 60.0, 26, 300), 30, 0.5), "ancien réglage 26 ms sur écran 60 Hz : 30 i/s simulés");

        // Réglage d’affichage et préréglages.
        check(FrameCadence.displayTarget(30) == 30 && FrameCadence.displayTarget(60) == 60, "réglages 30 et 60 conservés");
        check(FrameCadence.displayTarget(0) == FrameCadence.MAX && FrameCadence.displayTarget(7) == FrameCadence.MAX, "autre valeur = maximum");
        check(FrameCadence.preset(FrameCadence.QUALITY_STANDARD)[0] == 60 && FrameCadence.preset(FrameCadence.QUALITY_STANDARD)[1] == 30,
            "préréglage standard : écran 60, export 30");
        check(FrameCadence.preset(FrameCadence.QUALITY_HIGH)[1] == 60, "préréglage élevé : export 60");
        check(FrameCadence.preset(FrameCadence.QUALITY_MAX)[0] == FrameCadence.MAX, "préréglage maximal : écran au maximum");
        check(FrameCadence.qualityOf(60, 30).equals(FrameCadence.QUALITY_STANDARD)
            && FrameCadence.qualityOf(60, 60).equals(FrameCadence.QUALITY_HIGH)
            && FrameCadence.qualityOf(0, 60).equals(FrameCadence.QUALITY_MAX), "qualité retrouvée depuis les réglages");

        // Choix de mode : même résolution, fréquence la plus haute sans dépasser la cible.
        int[] w = {1080, 1080, 1080, 720};
        int[] h = {2400, 2400, 2400, 1600};
        float[] r = {60f, 90f, 120f, 120f};
        check(FrameCadence.pickMode(w, h, r, 1080, 2400, 60) == 0, "cible 60 : mode 60 Hz");
        check(FrameCadence.pickMode(w, h, r, 1080, 2400, 0) == 2, "cible maximale : mode 120 Hz");
        check(FrameCadence.pickMode(w, h, r, 1080, 2400, 30) == 0, "cible 30 sans mode 30 : le plus proche au-dessus, 60 Hz");
        float[] rates90 = {90f, 120f};
        check(FrameCadence.pickMode(new int[] {1080, 1080}, new int[] {2400, 2400}, rates90, 1080, 2400, 60) == 0,
            "cible 60 sans mode 60 : 90 Hz, le plus proche");
        check(FrameCadence.pickMode(new int[0], new int[0], new float[0], 1, 1, 60) == -1, "liste vide : aucun mode");

        // Statistiques : 60 dessins à 16,7 ms, puis un trou de 50 ms.
        FrameCadence.Stats stats = new FrameCadence.Stats(200);
        double t = 0;
        for (int i = 0; i < 60; i++) {
            stats.mark(t);
            t += 1000 / 60.0;
        }
        stats.mark(t + 50);
        FrameCadence.Stats.Summary s = stats.summary(t + 50, 5000, 1000 / 60.0);
        check(s.frames == 61, "fenêtre : tous les dessins retenus");
        check(s.holes == 1, "un trou détecté (intervalle de 50 ms)");
        check(near(s.maxFps, 60, 0.5), "cadence instantanée la plus haute : 60 i/s");
        check(s.minFps <= 20, "cadence instantanée la plus basse reflète le trou");
        FrameCadence.Stats.Summary old = stats.summary(t + 50, 0.5, 1000 / 60.0);
        check(old.frames <= 1, "fenêtre courte : les dessins anciens sont exclus");

        // Cadenceur calé sur les battements (vsync 60 Hz, 16,7 ms) : 60 i/s tous les battements, 30 i/s un sur deux.
        FrameCadence.Pacer p60 = new FrameCadence.Pacer(FrameCadence.intervalMs(60, 60));
        int drawn60 = 0;
        for (int b = 0; b < 600; b++) if (p60.due(b * 1000.0 / 60)) drawn60++;
        check(drawn60 == 600, "cadenceur 60 i/s : un dessin à chaque battement (" + drawn60 + "/600)");
        FrameCadence.Pacer p30 = new FrameCadence.Pacer(FrameCadence.intervalMs(30, 60));
        int drawn30 = 0;
        for (int b = 0; b < 600; b++) if (p30.due(b * 1000.0 / 60)) drawn30++;
        check(drawn30 == 300, "cadenceur 30 i/s : un dessin sur deux battements (" + drawn30 + "/300)");
        FrameCadence.Pacer p120 = new FrameCadence.Pacer(FrameCadence.intervalMs(60, 120));
        int drawn120 = 0;
        for (int b = 0; b < 1200; b++) if (p120.due(b * 1000.0 / 120)) drawn120++;
        check(drawn120 == 600, "cadenceur 60 i/s sur écran 120 Hz : un dessin sur deux (" + drawn120 + "/600)");

        if (failures > 0) {
            System.out.println("ECHEC : " + failures + " vérification(s)");
            System.exit(1);
        }
        System.out.println("LECTURA_OK frame-cadence : toutes les vérifications passent");
    }

    private static boolean near(double value, double expected, double tolerance) {
        return Math.abs(value - expected) <= tolerance;
    }
}
