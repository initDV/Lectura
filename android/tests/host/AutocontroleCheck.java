package io.github.initdv.lectura;

import java.io.File;

/**
 * Autocontrôle du tokenizer téléchargé contre l’échantillon généré (CI), plus deux cas négatifs :
 * un seul ID modifié doit être refusé, un échantillon vide doit être refusé.
 * Usage : AutocontroleCheck tokenizer.json
 */
public final class AutocontroleCheck {
    private AutocontroleCheck() {}

    public static void main(String[] args) throws Exception {
        Tokenizer tokenizer = Tokenizer.load(new File(args[0]));
        String refus = TokenizerAutocontrole.verify(tokenizer);
        if (refus != null) throw new IllegalStateException("Autocontrôle refusé : " + refus);
        System.out.println("autocontrôle : " + TokenizerAutocontroleData.TEXTS.length + " encodages conformes ("
            + TokenizerAutocontroleData.SOURCE + ")");

        int[][] altered = TokenizerAutocontrole.decode(TokenizerAutocontroleData.IDS);
        altered[altered.length - 1][1] += 1;
        String negative = TokenizerAutocontrole.verify(tokenizer, TokenizerAutocontroleData.TEXTS, altered);
        if (negative == null) throw new IllegalStateException("Un ID modifié n’a pas été refusé");
        System.out.println("négatif (un ID modifié) : refusé");

        String empty = TokenizerAutocontrole.verify(tokenizer, new String[0], new int[0][]);
        if (empty == null) throw new IllegalStateException("Un échantillon vide n’a pas été refusé");
        System.out.println("négatif (échantillon vide) : refusé");
    }
}
