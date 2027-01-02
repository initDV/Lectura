package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Règles des choix par phrase, sans Android (testables sur l’hôte).
 *
 * - Le carnet (CarnetHolo) est un journal append-only : chaque geste ajoute une ligne, rien n’est réécrit.
 * - L’état d’une phrase est sa dernière ligne. Une ligne sans fiche et sans « aucune » est une désactivation.
 * - Les étiquettes d’apprentissage sont ces états finaux : une activation (fiche), « none » (aucune), rien pour une
 *   désactivation ou une phrase sans choix. Les phrases du jeu de test (SHA-256) ne servent jamais à entraîner.
 * - Une proposition affichée sans geste ne produit aucune ligne : elle n’apprend rien.
 */
final class ApprentissageChoix {
    private ApprentissageChoix() {
    }

    /** Une phrase du texte : positions [from, to) dans le texte. */
    static List<int[]> phrases(String texte) {
        List<int[]> out = new ArrayList<>();
        int debut = 0;
        int n = texte.length();
        for (int i = 0; i <= n; i++) {
            boolean fin = i == n;
            char c = fin ? '\0' : texte.charAt(i);
            boolean coupe = fin || c == '\n'
                || ((c == '.' || c == '!' || c == '?' || c == '…')
                    && (i + 1 == n || Character.isWhitespace(texte.charAt(i + 1))));
            if (!coupe) continue;
            int a = debut;
            int b = fin ? n : (c == '\n' ? i : i + 1);
            while (a < b && Character.isWhitespace(texte.charAt(a))) a++;
            while (b > a && Character.isWhitespace(texte.charAt(b - 1))) b--;
            if (b > a) out.add(new int[] {a, b});
            debut = i + 1;
        }
        return out;
    }

    /** Clé d’une phrase dans le carnet (sans voisines : le choix suit la phrase, pas son contexte). */
    static String cle(String phrase) {
        return CarnetHolo.cle(phrase, Collections.<String>emptyList());
    }

    /** Dernière ligne par phrase (le dernier geste gagne). */
    static Map<String, CarnetHolo.Choix> derniers(List<CarnetHolo.Choix> lignes) {
        Map<String, CarnetHolo.Choix> out = new HashMap<>();
        for (CarnetHolo.Choix c : lignes) out.put(c.cle, c);
        return out;
    }

    /** Fiche activée pour cette phrase, ou null (aucune activation, « aucune », ou désactivée). */
    static String fichePour(Map<String, CarnetHolo.Choix> derniers, String phrase) {
        CarnetHolo.Choix c = derniers.get(cle(phrase));
        return c == null || c.aucune ? null : c.fiche;
    }

    /** Vrai si la phrase a un état « aucune » enregistré. */
    static boolean aucunePour(Map<String, CarnetHolo.Choix> derniers, String phrase) {
        CarnetHolo.Choix c = derniers.get(cle(phrase));
        return c != null && c.aucune;
    }

    /** Une étiquette d’apprentissage : phrase et fiche (null = none). */
    static final class Etiquette {
        final String phrase;
        final String fiche;

        Etiquette(String phrase, String fiche) {
            this.phrase = phrase;
            this.fiche = fiche;
        }
    }

    /**
     * Étiquettes courantes, dans l’ordre du dernier geste de chaque phrase. Exclut le jeu de test, les désactivations
     * et les phrases sans choix. Une correction ou une désactivation remplace donc l’ancienne étiquette.
     */
    static List<Etiquette> etiquettes(List<CarnetHolo.Choix> lignes) {
        Map<String, Integer> rang = new HashMap<>();
        Map<String, CarnetHolo.Choix> finaux = new HashMap<>();
        for (int i = 0; i < lignes.size(); i++) {
            CarnetHolo.Choix c = lignes.get(i);
            finaux.put(c.cle, c);
            rang.put(c.cle, i);
        }
        List<String> cles = new ArrayList<>(finaux.keySet());
        Collections.sort(cles, (x, y) -> Integer.compare(rang.get(x), rang.get(y)));
        List<Etiquette> out = new ArrayList<>();
        for (String k : cles) {
            CarnetHolo.Choix c = finaux.get(k);
            if (c.test) continue;
            if (c.aucune) out.add(new Etiquette(c.phrase, null));
            else if (c.fiche != null) out.add(new Etiquette(c.phrase, c.fiche));
        }
        return out;
    }
}
