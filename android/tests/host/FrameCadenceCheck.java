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
        check(FrameCadence.displayTarget(0) == FrameCadence.MAX, "réglage 0 = maximum de l’écran");
        check(FrameCadence.displayTarget(7) == FrameCadence.AUTO && FrameCadence.displayTarget(-1) == FrameCadence.AUTO,
            "valeur absente ou inconnue = automatique (défaut)");
        check(FrameCadence.exportTarget(45) == FrameCadence.AUTO && FrameCadence.exportTarget(30) == 30, "export : 30 ou 60, sinon automatique");
        check(FrameCadence.preset(FrameCadence.QUALITY_STANDARD)[0] == FrameCadence.AUTO && FrameCadence.preset(FrameCadence.QUALITY_STANDARD)[1] == 30,
            "préréglage standard : écran automatique, export 30");
        check(FrameCadence.preset(FrameCadence.QUALITY_HIGH)[1] == 60, "préréglage élevé : export 60");
        check(FrameCadence.preset(FrameCadence.QUALITY_MAX)[0] == FrameCadence.MAX, "préréglage maximal : écran au maximum");
        check(FrameCadence.preset(FrameCadence.QUALITY_AUTO)[0] == FrameCadence.AUTO && FrameCadence.preset(FrameCadence.QUALITY_AUTO)[1] == FrameCadence.AUTO,
            "préréglage automatique : tout automatique");
        check(FrameCadence.qualityOf(FrameCadence.AUTO, 30).equals(FrameCadence.QUALITY_STANDARD)
            && FrameCadence.qualityOf(FrameCadence.AUTO, 60).equals(FrameCadence.QUALITY_HIGH)
            && FrameCadence.qualityOf(FrameCadence.MAX, 60).equals(FrameCadence.QUALITY_MAX)
            && FrameCadence.qualityOf(FrameCadence.AUTO, FrameCadence.AUTO).equals(FrameCadence.QUALITY_AUTO),
            "qualité retrouvée depuis les réglages");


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

        // Cadenceur à 45 i/s sur écran 60 Hz : sans dérive, 450 dessins en 10 s (un délai fixe ne le peut pas).
        FrameCadence.Pacer p45 = new FrameCadence.Pacer(FrameCadence.intervalMs(45, 60));
        int d45 = 0;
        for (int b = 0; b < 600; b++) if (p45.due(b * 1000.0 / 60)) d45++;
        check(Math.abs(d45 - 450) <= 3, "cadenceur 45 i/s sur écran 60 Hz : ~450 dessins en 10 s (" + d45 + ")");

        // Grille d’export : 30 i/s régulier ; une bascule 60 → 30 garde des horodatages croissants.
        FrameCadence.Grid g30 = new FrameCadence.Grid(30);
        long last = -1;
        int taken = 0;
        boolean regular = true;
        for (long tm = 0; tm <= 3_000_000; tm += 1000) {
            long us = g30.due(tm);
            if (us >= 0) {
                if (last >= 0 && us - last != 33333 && us - last != 33334) regular = false;
                g30.commit(us);
                last = us;
                taken++;
            }
        }
        check(taken == 90 || taken == 91, "grille 30 i/s : 90 images en 3 s (" + taken + ")");
        check(regular, "grille 30 i/s : intervalles réguliers de 33 ms");

        FrameCadence.Grid sw = new FrameCadence.Grid(60);
        last = -1;
        boolean increasing = true;
        boolean afterRegular = true;
        for (long tm = 0; tm <= 3_000_000; tm += 1000) {
            if (tm == 1_000_000) sw.switchTo(30, tm);
            long us = sw.due(tm);
            if (us >= 0) {
                if (last >= 0) {
                    long d = us - last;
                    if (d <= 0) increasing = false;
                    if (tm >= 1_040_000 && d != 33333 && d != 33334) afterRegular = false;
                }
                sw.commit(us);
                last = us;
            }
        }
        check(increasing, "bascule 60 → 30 : horodatages croissants");
        check(afterRegular && sw.changes() == 1, "bascule 60 → 30 : régulier à 30 après la bascule");

        FrameCadence.Grid miss = new FrameCadence.Grid(30);
        miss.commit(miss.due(0));
        long later = miss.due(100_000);
        check(miss.missed(later) == 2, "100 ms sans image à 30 i/s : 2 cases manquées (" + miss.missed(later) + ")");

        // Décideur, sur des appareils simulés : cadence obtenue = min(cible, capacité), une évaluation par seconde.
        check(allEqual(govern(new FrameCadence.Governor(60, 60), 120, 100, 0, 0, 0), 60),
            "appareil qui tient 60 : reste à 60 pendant 2 min");
        int[] t45 = govern(new FrameCadence.Governor(60, 60), 120, 45, 0, 0, 0);
        check(t45[119] == 45 && min(t45) >= 45 && changes(t45) <= 8,
            "appareil qui tient 45 : finit à 45, jamais sous 45, ≤ 8 changements (" + changes(t45) + ")");
        int[] collapse = govern(new FrameCadence.Governor(60, 60), 60, 20, 0, 0, 0);
        check(collapse[59] == 30 && min(collapse) == 30, "appareil qui s’effondre à 20 : 60 → 45 → 30 et le plancher");
        int[] hot = govern(new FrameCadence.Governor(60, 60), 180, 100, 10, 60, 0);
        boolean cooling = true;
        for (int k = 11; k < 60; k++) if (hot[k] > hot[k - 1]) cooling = false;
        check(hot[12] == 30 && cooling, "appareil qui chauffe : baisse à 30 et ne remonte pas pendant la chauffe");
        check(hot[179] == 60, "chauffe terminée : remonte à 60 après les paliers");
        check(changes(govern(new FrameCadence.Governor(60, 45), 120, 42, 0, 0, 0)) == 0,
            "42 i/s pour une cible de 45 (zone entre 90 et 96 %) : aucun changement");
        check(max(govern(new FrameCadence.Governor(45, 60), 120, 100, 0, 0, 0)) == 45,
            "plafond 45 : la cadence ne dépasse jamais 45");
        check(changes(govern(new FrameCadence.Governor(60, 60), 60, 20, 0, 0, 60)) == 0,
            "mesure inconnue pendant 60 s : aucun changement");

        // Export : paliers 60 et 30 seulement. Jamais 45, même si la capacité le tient.
        check(allEqual(govern(FrameCadence.Governor.forExport(60), 120, 100, 0, 0, 0), 60),
            "export qui tient 60 : reste à 60 pendant 2 min");
        int[] exp45 = govern(FrameCadence.Governor.forExport(60), 120, 45, 0, 0, 0);
        check(!contains(exp45, 45) && exp45[119] == 30 && changes(exp45) == 1,
            "export qui tient 45 : passe à 30 et reste à 30, jamais 45 (" + changes(exp45) + " changement)");
        int[] exp20 = govern(FrameCadence.Governor.forExport(60), 60, 20, 0, 0, 0);
        check(allEqual(exp20, 30) || (exp20[59] == 30 && min(exp20) == 30 && !contains(exp20, 45)),
            "export qui s’effondre à 20 : 30, sans palier 45");
        int[] exp30 = govern(FrameCadence.Governor.forExport(30), 120, 30, 0, 0, 0);
        check(allEqual(exp30, 30), "export à 30 qui tient 30 : reste à 30");
        // Export qui a baissé à 30, puis retrouve 70 i/s : reste à 30 jusqu’à la fin (aucun essai à 60).
        int[] exp70 = governVarying(FrameCadence.Governor.forExport(60), 300, sec -> sec < 20 ? 30 : 70);
        boolean stayed = true;
        for (int q = 2; q < 300; q++) if (exp70[q] != 30) stayed = false;
        check(stayed && !contains(exp70, 45), "export baissé à 30 puis capacité 70 : reste à 30, aucun essai à 60");
        int[] hotExp = govern(FrameCadence.Governor.forExport(60), 120, 100, 5, 120, 0);
        check(!contains(hotExp, 45) && hotExp[10] == 30, "export qui chauffe : 30 sans palier 45");

        // Capacité qui oscille (46 i/s pendant 9 s, 38 i/s pendant 3 s) : les remontées ratées espacent les essais.
        int[] flap = governVarying(new FrameCadence.Governor(60, 60), 300, sec -> sec % 12 < 9 ? 46 : 38);
        check(changes(flap) <= 14, "capacité qui oscille 46/38 : au plus 14 bascules en 5 min (" + changes(flap) + ")");
        // Reprise : 30 i/s pendant 60 s, puis 70 i/s ; la cadence 60 revient avant 150 s.
        int[] recover = governVarying(new FrameCadence.Governor(60, 60), 300, sec -> sec < 60 ? 30 : 70);
        int back = -1;
        for (int q = 60; q < 300 && back < 0; q++) if (recover[q] == 60) back = q;
        check(back > 0 && back <= 150, "reprise après 60 s à 70 i/s : revient à 60 i/s avant 150 s (" + back + " s)");

        // Hologramme à l’export : rafraîchissement toutes les N images, selon le coût mesuré.
        check(FrameCadence.holoEvery(10, 6, 1000.0 / 30) == 1, "hologramme léger (10 ms) : chaque image");
        check(FrameCadence.holoEvery(40, 6, 1000.0 / 30) == 2, "hologramme de 40 ms : une image sur deux (15 i/s)");
        check(FrameCadence.holoEvery(70, 6, 1000.0 / 30) == 3 && !FrameCadence.holoFits(70, 6, 1000.0 / 30, 3),
            "hologramme de 70 ms : une image sur trois, et le budget n’est pas tenu (signalé)");
        check(FrameCadence.holoEvery(40, 6, 1000.0 / 30) == 2 && FrameCadence.holoFits(40, 6, 1000.0 / 30, 2),
            "hologramme de 40 ms à 30 i/s : tient avec N = 2");
        check(FrameCadence.holoEvery(40, 6, 1000.0 / 60) == 3 && !FrameCadence.holoFits(40, 6, 1000.0 / 60, 3),
            "même hologramme à 60 i/s : ne tient pas, le décideur baisse l’export");
        check(FrameCadence.holoEvery(40, 30, 1000.0 / 30) == 3, "scène qui prend tout le budget : N = 3, non tenu");
        check(FrameCadence.regime(true, false).equals("export") && FrameCadence.regime(false, true).equals("lecture")
            && FrameCadence.regime(false, false).equals("repos"), "régime de la mesure : export, lecture, repos");

        if (failures > 0) {
            System.out.println("ECHEC : " + failures + " vérification(s)");
            System.exit(1);
        }
        System.out.println("LECTURA_OK frame-cadence : toutes les vérifications passent");
    }

    /** Décideur soumis à un appareil qui tient au plus {@code cap} i/s, avec une chauffe entre {@code hotFrom} et {@code hotTo}. */
    static int[] govern(FrameCadence.Governor g, int seconds, double cap, int hotFrom, int hotTo, int unknownUntil) {
        int[] targets = new int[seconds];
        for (int s = 0; s < seconds; s++) {
            double achieved = s < unknownUntil ? Double.NaN : Math.min(g.target(), cap);
            int thermal = s >= hotFrom && s < hotTo ? FrameCadence.THERMAL_WARN : FrameCadence.THERMAL_NONE;
            targets[s] = g.update(s * 1000L, achieved, thermal);
        }
        return targets;
    }

    /** Décideur soumis à une capacité qui varie d’une seconde à l’autre ({@code cap} donne i/s pour la seconde donnée). */
    static int[] governVarying(FrameCadence.Governor g, int seconds, java.util.function.IntToDoubleFunction cap) {
        int[] targets = new int[seconds];
        for (int sec = 0; sec < seconds; sec++) {
            double achieved = Math.min(g.target(), cap.applyAsDouble(sec));
            targets[sec] = g.update(sec * 1000L, achieved, FrameCadence.THERMAL_NONE);
        }
        return targets;
    }

    static boolean contains(int[] values, int value) {
        for (int v : values) if (v == value) return true;
        return false;
    }

    static boolean allEqual(int[] values, int expected) {
        for (int v : values) if (v != expected) return false;
        return true;
    }

    static int min(int[] values) {
        int m = Integer.MAX_VALUE;
        for (int v : values) m = Math.min(m, v);
        return m;
    }

    static int max(int[] values) {
        int m = Integer.MIN_VALUE;
        for (int v : values) m = Math.max(m, v);
        return m;
    }

    /** Nombre de changements de cible d’une suite de cibles. */
    static int changes(int[] values) {
        int n = 0;
        for (int i = 1; i < values.length; i++) if (values[i] != values[i - 1]) n++;
        return n;
    }

    private static boolean near(double value, double expected, double tolerance) {
        return Math.abs(value - expected) <= tolerance;
    }
}
