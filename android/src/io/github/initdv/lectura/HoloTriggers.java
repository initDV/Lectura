package io.github.initdv.lectura;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Moteur de déclencheurs de l’Atlas HOLO. Pur calcul, sans Android : testable sur la machine de développement.
 *
 * Règles :
 * - un déclencheur est un terme ; le texte et les termes sont comparés en mots entiers, sans majuscules ni accents ;
 * - le poids d’un terme vient des hologrammes installés : ln((N+1)/df), où N est le nombre d’hologrammes et df le
 *   nombre d’hologrammes qui portent le terme. Un terme rare pèse lourd ; un terme partagé pèse peu ;
 * - le score d’un hologramme est la somme des poids de ses termes présents dans la phrase ;
 * - un seuil relatif à ln(N+1) empêche un terme banal de déclencher seul ;
 * - un seul hologramme est choisi : le meilleur score, puis le moins récemment affiché ; un hologramme affiché
 *   ne réapparaît pas avant le délai réglable.
 */
final class HoloTriggers {
    /** Seuil relatif : un terme seul doit peser au moins cette part de ln(N+1). */
    static final double THRESHOLD_RATIO = 0.55;
    static final long DEFAULT_COOLDOWN_MS = 20_000;

    /** Mots vides : ignorés dans les termes et dans la phrase. */
    static final Set<String> STOPWORDS = new HashSet<>(Arrays.asList(
        "a", "au", "aux", "avec", "ce", "ces", "dans", "de", "des", "du", "elle", "en", "est", "et", "il", "ils",
        "la", "le", "les", "leur", "l", "d", "j", "m", "n", "s", "t", "c", "qu", "qui", "que", "ou", "par", "pour",
        "sa", "se", "ses", "son", "sur", "un", "une", "y", "the", "of", "and", "to", "in", "is", "a"));

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NOT_WORD = Pattern.compile("[^a-z0-9]+");

    /** Un hologramme installé : identifiant, titre et termes (mots normalisés, sans mots vides). */
    static final class Entry {
        final String id, title;
        final Set<String> terms;
        /** Un ensemble de mots par déclencheur (sans doublon) : un déclencheur de plusieurs mots est une liste de mots. */
        final List<Set<String>> phrases;

        Entry(String id, String title, List<String> triggers) {
            this.id = id;
            this.title = title;
            Set<String> set = new LinkedHashSet<>();
            List<Set<String>> ph = new ArrayList<>();
            for (String trigger : triggers) {
                Set<String> one = new LinkedHashSet<>();
                for (String w : words(trigger)) if (!STOPWORDS.contains(w)) one.add(w);
                set.addAll(one);
                if (!one.isEmpty() && !ph.contains(one)) ph.add(one);
            }
            this.terms = Collections.unmodifiableSet(set);
            this.phrases = Collections.unmodifiableList(ph);
        }
    }

    /** Hologramme choisi, avec son score. */
    static final class Pick {
        final String id;
        final double score;

        Pick(String id, double score) {
            this.id = id;
            this.score = score;
        }
    }

    private final List<Entry> entries;
    private final Map<String, Double> weights = new HashMap<>();
    private final Map<String, Long> shownAt = new HashMap<>();
    private final double minScore;
    private final long cooldownMs;

    HoloTriggers(List<Entry> installed, long cooldownMs) {
        this.entries = new ArrayList<>(installed);
        this.cooldownMs = cooldownMs;
        int n = entries.size();
        Map<String, Integer> df = new HashMap<>();
        for (Entry e : entries) for (String t : e.terms) df.merge(t, 1, Integer::sum);
        for (Map.Entry<String, Integer> term : df.entrySet()) weights.put(term.getKey(), weight(n, term.getValue()));
        this.minScore = THRESHOLD_RATIO * Math.log(n + 1.0);
    }

    /** Poids d’un terme présent dans {@code df} hologrammes sur {@code n}. */
    static double weight(int n, int df) {
        return Math.log((n + 1.0) / Math.max(1, df));
    }

    double weightOf(String term) {
        Double w = weights.get(term);
        return w == null ? 0 : w;
    }

    double minScore() { return minScore; }

    /** Tous les hologrammes dont le score atteint le seuil, sans tenir compte du délai, du meilleur au moins bon. */
    List<Pick> scores(String phrase) {
        Set<String> heard = heard(phrase);
        List<Pick> out = new ArrayList<>();
        for (Entry e : entries) {
            double score = 0;
            for (String t : e.terms) if (heard.contains(t)) score += weightOf(t);
            if (score >= minScore && score > 0) out.add(new Pick(e.id, score));
        }
        out.sort(Comparator.comparingDouble((Pick p) -> -p.score).thenComparing(p -> p.id));
        return out;
    }

    /**
     * Choisit l’hologramme à afficher pour cette phrase, à l’instant {@code now} (ms), et l’enregistre comme affiché.
     * Renvoie null si aucun hologramme n’atteint le seuil hors délai.
     */
    Pick pick(String phrase, long now) {
        Pick best = null;
        long bestShown = Long.MAX_VALUE;
        for (Pick candidate : scores(phrase)) {
            Long last = shownAt.get(candidate.id);
            if (last != null && now - last < cooldownMs) continue;
            long lastShown = last == null ? Long.MIN_VALUE : last;
            // Égalité de score : le moins récemment affiché gagne (jamais affiché = le plus ancien).
            if (best == null || candidate.score > best.score + 1e-9
                || (Math.abs(candidate.score - best.score) <= 1e-9 && lastShown < bestShown)) {
                best = candidate;
                bestShown = lastShown;
            }
        }
        if (best != null) shownAt.put(best.id, now);
        return best;
    }

    /** Mots normalisés d’un texte : sans accents, en minuscules, séparés par tout ce qui n’est pas lettre ou chiffre. */
    static List<String> words(String text) {
        String plain = MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String w : NOT_WORD.split(plain)) if (!w.isEmpty()) out.add(w);
        return out;
    }

    private static Set<String> heard(String phrase) {
        Set<String> out = new HashSet<>();
        for (String w : words(phrase)) if (!STOPWORDS.contains(w)) out.add(w);
        return out;
    }
}
