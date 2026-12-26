package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Mesures d’une passe du Cerveau (diagnostic ou activation) : latences, mémoire, température, autocontrôle.
 * Pur Java : les lectures Android (batterie, /proc, Debug) sont faites par CerveauPanel. Testé sur l’hôte.
 */
final class CerveauMesure {
    /** Fils de calcul d’ONNX Runtime, inscrits dans chaque mesure pour pouvoir comparer. */
    static final int THREADS = 4;

    Double temperatureDebutC;
    Double temperatureFinC;
    /** Kilo-octets. VmHWM : pic de mémoire résidente depuis le lancement de l’app. -1 si illisible. */
    long memoireDebutKo = -1;
    long memoireChargementKo = -1;
    long memoirePicKo = -1;
    /** Tas natif alloué (Debug), en kilo-octets. -1 si indisponible. */
    long tasNatifKo = -1;
    Double chargementMs;
    final List<Double> encodageMs = new ArrayList<>();
    final List<Double> top3Ms = new ArrayList<>();
    final List<String> lignesTop3 = new ArrayList<>();
    /** Index des fiches : statut (« non chargé », « chargé », « invalidé : … »), nombre de fiches, latences. */
    String indexStatut = "non chargé";
    int indexCartes = -1;
    Double indexChargementMs;
    final List<Double> indexTop3Ms = new ArrayList<>();
    boolean vecteursOk;
    String vecteursMotif = "non exécuté";
    Double cosinusMin;
    String erreur;

    static double ms(long nanoDebut) {
        return (System.nanoTime() - nanoDebut) / 1e6;
    }

    /** Nombre en notation complète ; null pour l’absence ou une valeur non finie. */
    static String num(Double v) {
        return v == null || !Double.isFinite(v) ? "null" : Double.toString(v);
    }

    /** Médiane d’une liste non vide ; NaN sinon. */
    static double mediane(List<Double> values) {
        if (values.isEmpty()) return Double.NaN;
        double[] v = new double[values.size()];
        for (int i = 0; i < v.length; i++) v[i] = values.get(i);
        Arrays.sort(v);
        return v.length % 2 == 1 ? v[v.length / 2] : (v[v.length / 2 - 1] + v[v.length / 2]) / 2;
    }

    static String stats(List<Double> values) {
        if (values.isEmpty()) return "{\"n\":0}";
        double[] v = values.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        return "{\"n\":" + v.length + ",\"min_ms\":" + num(v[0]) + ",\"mediane_ms\":" + num(mediane(values))
            + ",\"max_ms\":" + num(v[v.length - 1]) + "}";
    }

    String lignesJson() {
        return "[" + String.join(",", lignesTop3) + "]";
    }

    /** Objet JSON d’une passe, sans texte analysé (les textes de référence sont dans lignesJson). */
    String json() {
        return "{\"threads\":" + THREADS
            + ",\"chargement_ms\":" + num(chargementMs)
            + ",\"encodage\":" + stats(encodageMs)
            + ",\"top3\":" + stats(top3Ms)
            + ",\"index\":{\"statut\":" + CerveauJournal.quote(indexStatut) + ",\"cartes\":" + indexCartes
            + ",\"chargement_ms\":" + num(indexChargementMs) + ",\"top3\":" + stats(indexTop3Ms) + "}"
            + ",\"memoire_ko\":{\"debut\":" + memoireDebutKo + ",\"apres_chargement\":" + memoireChargementKo
            + ",\"pic\":" + memoirePicKo + ",\"tas_natif\":" + tasNatifKo + "}"
            + ",\"temperature_c\":{\"debut\":" + num(temperatureDebutC) + ",\"fin\":" + num(temperatureFinC) + "}"
            + ",\"vecteurs\":{\"ok\":" + vecteursOk + ",\"motif\":" + CerveauJournal.quote(vecteursMotif)
            + ",\"cos_min\":" + num(cosinusMin) + ",\"seuil\":" + VecteursAutocontrole.SEUIL_COSINUS + "}"
            + ",\"erreur\":" + (erreur == null ? "null" : CerveauJournal.quote(erreur)) + "}";
    }

    /** Résumé lisible à l’écran. */
    String resume() {
        StringBuilder b = new StringBuilder();
        b.append(String.format(Locale.FRANCE, "Premier chargement : %s ms%n", num(chargementMs)));
        b.append(String.format(Locale.FRANCE, "Encodage : %d textes, médiane %s ms%n", encodageMs.size(), num(mediane(encodageMs))));
        b.append(String.format(Locale.FRANCE, "Top-3 (textes de référence) : médiane %s ms%n", num(mediane(top3Ms))));
        b.append(String.format(Locale.FRANCE, "Index des fiches : %s, %d fiches, top-3 médiane %s ms%n", indexStatut, indexCartes, num(mediane(indexTop3Ms))));
        b.append(String.format(Locale.FRANCE, "Mémoire pic : %s Mo%n", memoirePicKo < 0 ? "–" : String.valueOf(memoirePicKo / 1024)));
        b.append(String.format(Locale.FRANCE, "Température batterie : %s °C%n", num(temperatureFinC)));
        b.append("Vecteurs : ").append(vecteursOk ? "OK (cosinus minimal " + num(cosinusMin) + ")" : vecteursMotif);
        if (erreur != null) b.append("\nErreur : ").append(erreur);
        return b.toString();
    }
}
