package io.github.initdv.lectura;

/**
 * Autocontrôle des vecteurs E5 : les textes de référence passent dans l’encodeur Android, chaque vecteur est
 * comparé à celui produit sur PC. Un cosinus sous le seuil, une dimension fausse ou aucun vecteur de référence = refus.
 * Pur Java, testé sur l’hôte.
 */
final class VecteursAutocontrole {
    /**
     * Seuil de cosinus minimal. Parité mesurée entre PC et Java sur 604 vecteurs : cosinus minimal 0,9999999, soit
     * 1 − cos ≈ 10⁻⁷. 0,999 tolère un écart 10⁴ fois plus grand (ordre de sommation, noyaux ARM) mais refuse un
     * encodeur qui diffère réellement (mauvais préfixe, troncature, pooling, poids). Choix à valider sur les vecteurs.
     */
    static final double SEUIL_COSINUS = 0.999;
    static final int DIMENSIONS = 384;

    static final class Verdict {
        final boolean ok;
        final String motif;
        /** Cosinus minimal observé ; NaN si la comparaison n’a pas eu lieu. */
        final double cosinusMin;

        Verdict(boolean ok, String motif, double cosinusMin) {
            this.ok = ok;
            this.motif = motif;
            this.cosinusMin = cosinusMin;
        }
    }

    /**
     * reference : vecteurs PC, un par texte de VecteursAutocontroleData.TEXTES ; produits : vecteurs Android, même ordre.
     */
    static Verdict verifier(float[][] reference, float[][] produits) {
        int n = VecteursAutocontroleData.TEXTES.length;
        if (reference == null || reference.length == 0) {
            return new Verdict(false, "vecteurs de référence non fournis", Double.NaN);
        }
        if (reference.length != n || produits == null || produits.length != n) {
            return new Verdict(false, "nombre de vecteurs différent du nombre de textes", Double.NaN);
        }
        double min = 1;
        for (int i = 0; i < n; i++) {
            if (reference[i] == null || reference[i].length != DIMENSIONS
                || produits[i] == null || produits[i].length != DIMENSIONS) {
                return new Verdict(false, "dimension inattendue au texte " + (i + 1), Double.NaN);
            }
            double c;
            try {
                c = Top3.cosine(reference[i], produits[i]);
            } catch (IllegalArgumentException e) {
                return new Verdict(false, "vecteur invalide au texte " + (i + 1), Double.NaN);
            }
            min = Math.min(min, c);
            if (!(c >= SEUIL_COSINUS)) {
                return new Verdict(false, "cosinus " + (i + 1) + " sous le seuil", c);
            }
        }
        return new Verdict(true, "", min);
    }
}
