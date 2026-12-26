package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Autocontrôle des vecteurs E5 : les textes de référence passent dans l’encodeur Android, chaque vecteur est
 * comparé à celui produit en CI par ONNX Runtime Python (même modèle). Un cosinus sous le seuil, une dimension
 * fausse, un modèle différent ou aucun vecteur de référence = refus. Pur Java, testé sur l’hôte.
 *
 * Le fichier de référence (cerveau/autocontrole-e5.json) est généré dans le même job CI que l’APK, embarqué dans
 * l’APK signée, et porte le SHA-256 du modèle qu’il décrit.
 */
final class VecteursAutocontrole {
    /**
     * Seuil de cosinus minimal, PROVISOIRE. Il doit être validé sur les vecteurs réellement produits sur téléphone
     * (ARM, noyaux différents) ; l’écran affiche le cosinus réel de chaque vecteur en cas d’échec.
     */
    static final double SEUIL_COSINUS = 0.999;
    static final int DIMENSIONS = 384;

    static final class Verdict {
        final boolean ok;
        final String motif;
        /** Cosinus minimal observé ; NaN si la comparaison n’a pas eu lieu. */
        final double cosinusMin;
        /** Cosinus réel de chaque vecteur, dans l’ordre du fichier ; vide si la comparaison n’a pas eu lieu. */
        final double[] cosinus;

        Verdict(boolean ok, String motif, double cosinusMin, double[] cosinus) {
            this.ok = ok;
            this.motif = motif;
            this.cosinusMin = cosinusMin;
            this.cosinus = cosinus;
        }
    }

    /** Référence lue depuis le fichier embarqué : un élément par (texte, rôle). */
    static final class Reference {
        final String modeleSha256;
        final String[] ids;
        final String[] textes;
        final boolean[] requete;
        final float[][] vecteurs;

        Reference(String modeleSha256, String[] ids, String[] textes, boolean[] requete, float[][] vecteurs) {
            this.modeleSha256 = modeleSha256;
            this.ids = ids;
            this.textes = textes;
            this.requete = requete;
            this.vecteurs = vecteurs;
        }

        int taille() { return textes.length; }
    }

    /**
     * Lit le fichier de référence : {"model_sha256": "...", "records": [{"id","role","text","vector"}, ...]}.
     * Lève IllegalArgumentException si la forme ne correspond pas (fichier absent ou altéré).
     */
    static Reference lire(String json) {
        Object racine = MiniJson.parse(json);
        if (!(racine instanceof Map)) throw new IllegalArgumentException("référence : objet attendu");
        Map<?, ?> objet = (Map<?, ?>) racine;
        Object sha = objet.get("model_sha256");
        Object records = objet.get("records");
        if (!(sha instanceof String) || !(records instanceof List)) throw new IllegalArgumentException("référence : champs absents");
        List<?> liste = (List<?>) records;
        if (liste.isEmpty()) throw new IllegalArgumentException("référence : aucun vecteur");
        int n = liste.size();
        String[] ids = new String[n], textes = new String[n];
        boolean[] requete = new boolean[n];
        float[][] vecteurs = new float[n][];
        for (int i = 0; i < n; i++) {
            if (!(liste.get(i) instanceof Map)) throw new IllegalArgumentException("référence : élément " + (i + 1) + " invalide");
            Map<?, ?> r = (Map<?, ?>) liste.get(i);
            Object id = r.get("id"), role = r.get("role"), texte = r.get("text"), vecteur = r.get("vector");
            if (!(id instanceof String) || !(texte instanceof String) || !(role instanceof String) || !(vecteur instanceof List)) {
                throw new IllegalArgumentException("référence : champs de l’élément " + (i + 1));
            }
            if (!"query".equals(role) && !"passage".equals(role)) throw new IllegalArgumentException("référence : rôle inconnu");
            List<?> valeurs = (List<?>) vecteur;
            if (valeurs.size() != DIMENSIONS) throw new IllegalArgumentException("référence : dimension " + valeurs.size() + " au lieu de " + DIMENSIONS);
            float[] v = new float[DIMENSIONS];
            for (int k = 0; k < DIMENSIONS; k++) {
                if (!(valeurs.get(k) instanceof Double)) throw new IllegalArgumentException("référence : nombre attendu");
                v[k] = ((Double) valeurs.get(k)).floatValue();
            }
            ids[i] = (String) id;
            textes[i] = (String) texte;
            requete[i] = "query".equals(role);
            vecteurs[i] = v;
        }
        return new Reference((String) sha, ids, textes, requete, vecteurs);
    }

    /**
     * reference : vecteurs PC (ordre du fichier) ; produits : vecteurs Android, même ordre.
     * Refus si la référence est absente, si le nombre diffère, si une dimension est fausse, ou si un cosinus est sous le seuil.
     */
    static Verdict verifier(float[][] reference, float[][] produits) {
        if (reference == null || reference.length == 0) {
            return new Verdict(false, "vecteurs de référence non fournis", Double.NaN, new double[0]);
        }
        int n = reference.length;
        if (produits == null || produits.length != n) {
            return new Verdict(false, "nombre de vecteurs différent du nombre de textes", Double.NaN, new double[0]);
        }
        double[] cos = new double[n];
        double min = 1;
        boolean refus = false;
        String motif = "";
        for (int i = 0; i < n; i++) {
            if (reference[i] == null || reference[i].length != DIMENSIONS
                || produits[i] == null || produits[i].length != DIMENSIONS) {
                return new Verdict(false, "dimension inattendue au texte " + (i + 1), Double.NaN, cos);
            }
            try {
                cos[i] = Top3.cosine(reference[i], produits[i]);
            } catch (IllegalArgumentException e) {
                return new Verdict(false, "vecteur invalide au texte " + (i + 1), Double.NaN, cos);
            }
            min = Math.min(min, cos[i]);
            if (!(cos[i] >= SEUIL_COSINUS) && !refus) {
                refus = true;
                motif = "cosinus " + (i + 1) + " sous le seuil";
            }
        }
        // Tous les cosinus sont calculés même après un refus : le diagnostic les affiche.
        return refus ? new Verdict(false, motif, min, cos) : new Verdict(true, "", min, cos);
    }

    /** Liste lisible des cosinus, pour le diagnostic en cas d’échec. */
    static String diagnostic(Reference ref, Verdict v) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < v.cosinus.length && i < ref.taille(); i++) {
            if (i > 0) s.append(" · ");
            s.append(ref.ids[i]).append(ref.requete[i] ? " q " : " p ").append(String.format(java.util.Locale.ROOT, "%.6f", v.cosinus[i]));
        }
        return s.toString();
    }

    static List<String> textes(Reference ref) {
        List<String> out = new ArrayList<>();
        for (String t : ref.textes) out.add(t);
        return out;
    }
}
