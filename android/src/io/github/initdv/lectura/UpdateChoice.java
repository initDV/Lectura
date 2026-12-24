package io.github.initdv.lectura;

import java.util.List;

/**
 * Choix de la version proposée par la mise à jour. Pur Java, testé sur l’hôte (sans JSON ni Android).
 *
 * Comparaison par versionCode (entier Android), jamais par versionName : une release sans marqueur
 * « versionCode: N » dans son corps n’est jamais proposée (ex. v1.2.12-cerveau, code 9, pour une 1.0.0 de code 11).
 *
 * Canal public (par défaut) : seule la release « latest » est proposée, si son code est plus élevé.
 * Canal de test (option « Recevoir les pré-versions », désactivée par défaut) : le code le plus élevé parmi
 * les releases non brouillon, pré-versions comprises, à condition qu’elle porte Lectura.apk et un code
 * plus élevé que l’installé.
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

    /** Retourne le candidat à proposer, ou null. Ne retourne jamais un code non plus élevé que installed. */
    static Candidate pick(List<Candidate> candidates, long installed, boolean prereleases) {
        Candidate best = null;
        long bestCode = 0;
        for (Candidate c : candidates) {
            if (c == null || c.draft) continue;
            if (c.prerelease && !prereleases) continue;
            if (c.url == null || c.url.isEmpty()) continue;
            long code = code(c.body);
            if (code <= installed) continue;
            if (best == null || code > bestCode) {
                best = c;
                bestCode = code;
            }
        }
        return best;
    }

    /** versionCode annoncé dans le corps de la release (« versionCode: 11 »), ou 0 si absent ou illisible. */
    static long code(String body) {
        if (body == null) return 0;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("versionCode:\\s*(\\d{1,10})").matcher(body);
        if (!m.find()) return 0;
        try {
            long code = Long.parseLong(m.group(1));
            return code <= 2_100_000_000L ? code : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Notes affichées à l’utilisateur : le marqueur de code (commentaire HTML) n’est pas montré. */
    static String visibleNotes(String body) {
        return body == null ? "" : body.replaceAll("(?s)<!--.*?-->", "").trim();
    }

    /** Étiquette sans « v » initial : « v1.2.4-cerveau » → « 1.2.4-cerveau ». */
    static String version(String tag) {
        return tag == null ? "" : tag.replaceFirst("^v", "");
    }

    /** Comparaison numérique des versions « 1.2.3 » (affichage et tests seulement, pas de choix de mise à jour). */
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
