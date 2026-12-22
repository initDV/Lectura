package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Perceptron par paires, local à ce téléphone : port Java de PersonalRanker.kt (dépôt Cerveau-de-lectura, commit 904684c).
 *
 * Le score de départ est exactement le cosinus de l’encodeur (poids nuls = classement d’origine). L’apprentissage
 * ajoute, pour chaque fiche, 384 poids et un biais, et une classe « none » distincte. Rien n’est appris sans une
 * étiquette humaine : {@link #proposer} ne modifie jamais l’état.
 *
 * Déterministe : {@link #rejouer} repart de zéro et rejoue les étiquettes dans l’ordre, donc corriger une étiquette
 * puis rejouer donne exactement le même état qu’un apprentissage qui n’aurait jamais vu l’erreur.
 */
final class PersonalRanker {
    static final int DIMENSION = 384;
    static final float RATE = 0.25f;
    /** Classe interne « aucun hologramme ». Jamais une fiche : un id de fiche ne peut pas valoir « none ». */
    static final String NONE = "none";

    /** Une fiche classée : index dans la liste courante, score de base (cosinus) et score appris. */
    static final class Rang {
        final int index;
        final String id;
        final float base, appris;

        Rang(int index, String id, float base, float appris) {
            this.index = index;
            this.id = id;
            this.base = base;
            this.appris = appris;
        }
    }

    /** Une étiquette humaine rejouée : requête (vecteur 384 de la phrase) et choix (null = none). */
    static final class Exemple {
        final float[] requete;
        final String choisi;

        Exemple(float[] requete, String choisi) {
            this.requete = requete;
            this.choisi = choisi;
        }
    }

    private final Map<String, float[]> poidsFiche = new HashMap<>();
    private final Map<String, Float> biaisFiche = new HashMap<>();
    private final float[] poidsNone = new float[DIMENSION];
    private float biaisNone;

    /** Fiches classées par score appris décroissant (à égalité, id croissant). Ne modifie rien. */
    List<Rang> proposer(float[] requete, float[][] vecteurs, String[] ids, int limite) {
        verifier(requete, vecteurs, ids);
        List<Rang> out = new ArrayList<>(vecteurs.length);
        for (int i = 0; i < vecteurs.length; i++) out.add(score(requete, vecteurs, ids, i));
        Collections.sort(out, (x, y) -> x.appris != y.appris ? Float.compare(y.appris, x.appris) : x.id.compareTo(y.id));
        return new ArrayList<>(out.subList(0, Math.min(Math.max(0, limite), out.size())));
    }

    /** Classe prédite en silence (interne, jamais présentée comme un choix). « none » si elle bat la meilleure fiche. */
    String predit(float[] requete, float[][] vecteurs, String[] ids) {
        verifier(requete, vecteurs, ids);
        Rang meilleur = null;
        for (int i = 0; i < vecteurs.length; i++) {
            Rang r = score(requete, vecteurs, ids, i);
            if (meilleur == null || r.appris > meilleur.appris
                || (r.appris == meilleur.appris && r.id.compareTo(meilleur.id) < 0)) meilleur = r;
        }
        float scoreNone = produit(requete, poidsNone) + biaisNone;
        if (meilleur == null || scoreNone > meilleur.appris) return NONE;
        return meilleur.id;
    }

    /** Apprentissage à partir d’une étiquette humaine. {@code choisi == null} signifie « none ». */
    void apprendre(float[] requete, float[][] vecteurs, String[] ids, String choisi) {
        verifier(requete, vecteurs, ids);
        if (choisi != null && Arrays.asList(ids).indexOf(choisi) < 0) {
            throw new IllegalArgumentException("Choix absent des fiches courantes");
        }
        String predit = predit(requete, vecteurs, ids);
        String cible = choisi == null ? NONE : choisi;
        if (predit.equals(cible)) return;
        if (cible.equals(NONE)) {
            ajouterNone(requete, RATE);
        } else {
            ajouterFiche(cible, requete, RATE);
        }
        if (predit.equals(NONE)) {
            ajouterNone(requete, -RATE);
        } else {
            ajouterFiche(predit, requete, -RATE);
        }
    }

    /** Repart de zéro et rejoue les étiquettes dans l’ordre donné. Déterministe. */
    void rejouer(List<Exemple> exemples, float[][] vecteurs, String[] ids) {
        poidsFiche.clear();
        biaisFiche.clear();
        Arrays.fill(poidsNone, 0f);
        biaisNone = 0f;
        for (Exemple e : exemples) apprendre(e.requete, vecteurs, ids, e.choisi);
    }

    /** État complet (poids puis biais, fiches triées par id, puis « none ») : pour comparer deux états exactement. */
    float[] instantane() {
        List<String> cles = new ArrayList<>(poidsFiche.keySet());
        Collections.sort(cles);
        float[] out = new float[cles.size() * (DIMENSION + 1) + DIMENSION + 1];
        int p = 0;
        for (String k : cles) {
            float[] w = poidsFiche.get(k);
            System.arraycopy(w, 0, out, p, DIMENSION);
            p += DIMENSION;
            out[p++] = biaisFiche.get(k);
        }
        System.arraycopy(poidsNone, 0, out, p, DIMENSION);
        out[p + DIMENSION] = biaisNone;
        return out;
    }

    private Rang score(float[] requete, float[][] vecteurs, String[] ids, int i) {
        float base = produit(requete, vecteurs[i]);
        float[] w = poidsFiche.get(ids[i]);
        Float b = biaisFiche.get(ids[i]);
        float appris = base + (w == null ? 0f : produit(requete, w)) + (b == null ? 0f : b);
        return new Rang(i, ids[i], base, appris);
    }

    private void ajouterFiche(String id, float[] x, float montant) {
        float[] w = poidsFiche.get(id);
        if (w == null) {
            w = new float[DIMENSION];
            poidsFiche.put(id, w);
        }
        for (int i = 0; i < DIMENSION; i++) w[i] += montant * x[i];
        Float b = biaisFiche.get(id);
        biaisFiche.put(id, (b == null ? 0f : b) + montant);
    }

    private void ajouterNone(float[] x, float montant) {
        for (int i = 0; i < DIMENSION; i++) poidsNone[i] += montant * x[i];
        biaisNone += montant;
    }

    private static void verifier(float[] requete, float[][] vecteurs, String[] ids) {
        if (requete == null || requete.length != DIMENSION) throw new IllegalArgumentException("Vecteur de requête invalide");
        for (float v : requete) if (!Float.isFinite(v)) throw new IllegalArgumentException("Vecteur de requête invalide");
        if (vecteurs.length != ids.length) throw new IllegalArgumentException("Fiches et vecteurs désalignés");
        java.util.Set<String> vus = new java.util.HashSet<>(Arrays.asList(ids));
        if (vus.size() != ids.length) throw new IllegalArgumentException("IDs de fiches dupliqués");
        for (float[] v : vecteurs) {
            if (v == null || v.length != DIMENSION) throw new IllegalArgumentException("Vecteur de fiche invalide");
        }
    }

    private static float produit(float[] a, float[] b) {
        float r = 0f;
        for (int i = 0; i < a.length; i++) r += a[i] * b[i];
        return r;
    }
}
