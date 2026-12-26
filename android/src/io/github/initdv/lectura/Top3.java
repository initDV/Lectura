package io.github.initdv.lectura;

import java.util.Arrays;

/**
 * Top-3 des fiches par cosinus (vecteurs E5). Pur Java, testé sur l’hôte.
 * Scores à pleine précision (double). Égalité : l’indice le plus petit passe devant (déterministe).
 */
final class Top3 {
    static final int K = 3;
    /** Une fiche est « proche du premier » si son score est à moins de cet écart du top1 (top1 inclus). */
    static final double NEAR_DELTA = 0.01;

    static final class Result {
        final String[] ids;
        final double[] scores;
        /** top1 − top2 ; NaN s’il y a moins de deux fiches. */
        final double gap;
        final int nearTop1Count;

        Result(String[] ids, double[] scores, double gap, int nearTop1Count) {
            this.ids = ids;
            this.scores = scores;
            this.gap = gap;
            this.nearTop1Count = nearTop1Count;
        }
    }

    /** Cosinus à pleine précision ; refuse les vecteurs vides, nuls ou non finis. */
    static double cosine(float[] a, float[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) {
            throw new IllegalArgumentException("Dimensions de vecteurs différentes");
        }
        double dot = 0;
        double na = 0;
        double nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            na += (double) a[i] * a[i];
            nb += (double) b[i] * b[i];
        }
        if (!(na > 0) || !(nb > 0) || !Double.isFinite(na) || !Double.isFinite(nb)) {
            throw new IllegalArgumentException("Vecteur nul ou non fini");
        }
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    /** Classe index (un vecteur par fiche) par rapport à query ; ids[i] nomme index[i]. */
    static Result rank(float[] query, float[][] index, String[] ids) {
        if (index == null || ids == null || index.length != ids.length) {
            throw new IllegalArgumentException("Index et identifiants de taille différente");
        }
        if (index.length == 0) throw new IllegalArgumentException("Index vide");
        final double[] scores = new double[index.length];
        for (int i = 0; i < index.length; i++) scores[i] = cosine(query, index[i]);
        Integer[] order = new Integer[index.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, (x, y) -> {
            int c = Double.compare(scores[y], scores[x]);
            return c != 0 ? c : Integer.compare(x, y);
        });
        int k = Math.min(K, index.length);
        String[] top = new String[k];
        double[] s = new double[k];
        for (int i = 0; i < k; i++) {
            top[i] = ids[order[i]];
            s[i] = scores[order[i]];
        }
        double gap = k >= 2 ? s[0] - s[1] : Double.NaN;
        int near = 0;
        for (double v : scores) if (v >= s[0] - NEAR_DELTA) near++;
        return new Result(top, s, gap, near);
    }
}
