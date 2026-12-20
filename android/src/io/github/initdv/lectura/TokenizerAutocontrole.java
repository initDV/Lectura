package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Autocontrôle du tokenizer E5 : chaque encodage de l’échantillon (entrées préfixées « query: » / « passage: »,
 * cas difficiles compris) doit reproduire exactement les IDs de la référence tokenizers.
 * Un seul ID différent = refus. Échantillon absent ou vide = refus (fermé par défaut).
 */
final class TokenizerAutocontrole {
    private TokenizerAutocontrole() {}

    /** Null si conforme, sinon le motif du refus. */
    static String verify(Tokenizer tokenizer) {
        return verify(tokenizer, TokenizerAutocontroleData.TEXTS, decode(TokenizerAutocontroleData.IDS));
    }

    static String verify(Tokenizer tokenizer, String[] texts, int[][] expected) {
        if (texts == null || expected == null || texts.length == 0 || texts.length != expected.length) {
            return "échantillon d’autocontrôle absent";
        }
        int differing = 0;
        String first = null;
        for (int i = 0; i < texts.length; i++) {
            int[] got = tokenizer.encode(texts[i]).ids;
            if (!Arrays.equals(got, expected[i])) {
                differing++;
                if (first == null) {
                    first = "entrée " + i + " : " + got.length + " IDs au lieu de " + expected[i].length;
                }
            }
        }
        if (differing == 0) return null;
        return differing + " encodage(s) sur " + texts.length + " diffèrent de la référence ; premier : " + first;
    }

    /** « 0,6,2 » → {0, 6, 2}. Une chaîne vide donne un encodage vide. */
    static int[][] decode(String[] rows) {
        int[][] out = new int[rows.length][];
        for (int r = 0; r < rows.length; r++) {
            if (rows[r].isEmpty()) {
                out[r] = new int[0];
                continue;
            }
            String[] parts = rows[r].split(",");
            List<Integer> values = new ArrayList<>(parts.length);
            for (String part : parts) values.add(Integer.parseInt(part));
            out[r] = values.stream().mapToInt(Integer::intValue).toArray();
        }
        return out;
    }
}
