package io.github.initdv.lectura;

import java.util.List;

/**
 * Choix de la version proposée par la mise à jour. Pur Java, testé sur l’hôte (sans JSON ni Android).
 *
 * Canal public (par défaut) : seule la release « latest » est proposée, comme avant.
 * Canal de test (option « Recevoir les pré-versions », désactivée par défaut) : la version la plus récente parmi
 * les releases non brouillon, pré-versions comprises, à condition qu’elle porte Lectura.apk et soit plus récente
 * que la version installée.
 */
final class UpdateChoice {
    private UpdateChoice() {}

    /** Une release telle que lue sur GitHub ; url et size valent celles de Lectura.apk (ou null / 0 si absent). */
    static final class Candidate {
        final String tag, body, url;
        final boolean draft, prerelease;
        final long size;

        Candidate(String tag, String body, boolean draft, boolean prerelease, String url, long size) {
            this.tag = tag;
            this.body = body;
            this.draft = draft;
            this.prerelease = prerelease;
            this.url = url;
            this.size = size;
        }
    }

    /** Retourne le candidat à proposer, ou null. Ne retourne jamais une version non plus récente que installed. */
    static Candidate pick(List<Candidate> candidates, String installed, boolean prereleases) {
        Candidate best = null;
        String bestVersion = null;
        for (Candidate c : candidates) {
            if (c == null || c.draft) continue;
            if (c.prerelease && !prereleases) continue;
            if (c.url == null || c.url.isEmpty()) continue;
            String version = version(c.tag);
            if (version.isEmpty() || compare(version, installed) <= 0) continue;
            if (best == null || compare(version, bestVersion) > 0) {
                best = c;
                bestVersion = version;
            }
        }
        return best;
    }

    /** Étiquette sans « v » initial : « v1.2.4-cerveau » → « 1.2.4-cerveau ». */
    static String version(String tag) {
        return tag == null ? "" : tag.replaceFirst("^v", "");
    }

    /** Comparaison numérique des versions « 1.2.3 ». Retourne > 0 si a est plus récente que b. */
    static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? number(x[i]) : 0, q = i < y.length ? number(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    private static int number(String s) {
        try {
            return Integer.parseInt(s.replaceAll("\\D.*$", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
