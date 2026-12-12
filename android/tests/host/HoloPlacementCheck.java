package io.github.initdv.lectura;

/** Contrôle JVM de la géométrie du placement d’hologramme (sans Android). */
public final class HoloPlacementCheck {
    private static int failures = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (!ok) failures++;
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.01; }

    public static void main(String[] args) {
        // Zone libre : 600 × 400 px, en (100, 50)–(700, 450).
        float l = 100, t = 50, r = 700, b = 450;

        float[] d = HoloPlacement.rect(l, t, r, b, 100, 0, 0);
        check(near(d[2] / d[3], 480.0 / 300.0), "100 % : proportions 480 × 300 conservées");
        check(near(d[0] + d[2] / 2, (l + r) / 2) && near(d[1] + d[3] / 2, (t + b) / 2), "100 % : centré dans la zone");
        check(d[0] >= l && d[1] >= t && d[0] + d[2] <= r && d[1] + d[3] <= b, "100 % : entièrement dans la zone");
        check(d[2] <= 600 * 0.96 + 0.01 && d[3] <= 400 * 0.96 + 0.01, "100 % : marge de 4 % respectée");

        float[] half = HoloPlacement.rect(l, t, r, b, 50, 0, 0);
        check(near(half[2], d[2] / 2) && near(half[3], d[3] / 2), "50 % : moitié de la taille à 100 %");
        float[] big = HoloPlacement.rect(l, t, r, b, 200, 0, 0);
        check(near(big[2], d[2] * 2), "200 % : double de la taille à 100 %");

        check(near(HoloPlacement.rect(l, t, r, b, 10, 0, 0)[2], half[2]), "taille en dessous de 50 % : bornée à 50 %");
        check(near(HoloPlacement.rect(l, t, r, b, 999, 0, 0)[2], big[2]), "taille au-dessus de 200 % : bornée à 200 %");

        float[] right = HoloPlacement.rect(l, t, r, b, 50, 50, 0);
        check(near(right[0] + right[2], r), "décalage +50 % : bord droit collé à la zone");
        float[] left = HoloPlacement.rect(l, t, r, b, 50, -50, 0);
        check(near(left[0], l), "décalage -50 % : bord gauche collé à la zone");
        float[] down = HoloPlacement.rect(l, t, r, b, 50, 0, 50);
        check(near(down[1] + down[3], b), "décalage vertical +50 % : bord bas collé à la zone");

        float[] over = HoloPlacement.rect(l, t, r, b, 200, 50, 50);
        check(near(over[0] + over[2] / 2, (l + r) / 2) && near(over[1] + over[3] / 2, (t + b) / 2),
            "200 % avec décalage : centré quand il déborde (pas de décalage hors zone)");

        float[] tall = HoloPlacement.rect(0, 0, 100, 400, 100, 0, 0);
        check(near(tall[2], 100 * 0.96) && near(tall[3], tall[2] * 300 / 480), "zone haute : largeur limitante, proportions conservées");

        float[] empty = HoloPlacement.rect(0, 0, 0, 0, 100, 0, 0);
        check(near(empty[2], 0) && near(empty[3], 0), "zone vide : rectangle nul, sans erreur");

        System.out.println(failures == 0 ? "RESULTAT : placement conforme." : "RESULTAT : " + failures + " contrôle(s) en échec.");
        System.exit(failures == 0 ? 0 : 1);
    }
}
