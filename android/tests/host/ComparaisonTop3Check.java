package io.github.initdv.lectura;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Comparaison en CI : classement du téléphone (IndexFiches + Top3, code de l’application) sur les vecteurs de requête
 * produits par le PC (top3_pc.py). Même index, mêmes phrases. N’encode rien : l’encodage du téléphone (tokenizer Java,
 * ONNX Runtime Android) n’est pas exécuté sur l’hôte.
 *
 * Usage : ComparaisonTop3Check <cerveau-atlas-index.json> <pc.json> <sortie-java.json>
 */
public final class ComparaisonTop3Check {
    public static void main(String[] args) throws Exception {
        String indexJson = new String(Files.readAllBytes(Paths.get(args[0])), StandardCharsets.UTF_8);
        String pcJson = new String(Files.readAllBytes(Paths.get(args[1])), StandardCharsets.UTF_8);
        IndexFiches index = IndexFiches.lire(indexJson, Cerveau.MODEL_SHA256, Cerveau.TOKENIZER_SHA256);
        Map<?, ?> pc = (Map<?, ?>) MiniJson.parse(pcJson);
        if (!Cerveau.MODEL_SHA256.equals(pc.get("model_sha256"))) {
            throw new IllegalStateException("vecteurs PC produits avec un autre modèle");
        }
        List<?> phrases = (List<?>) pc.get("phrases");
        if (phrases.isEmpty()) throw new IllegalStateException("aucune phrase PC");

        StringBuilder out = new StringBuilder("[");
        for (int q = 0; q < phrases.size(); q++) {
            Map<?, ?> p = (Map<?, ?>) phrases.get(q);
            List<?> valeurs = (List<?>) p.get("query");
            float[] requete = new float[valeurs.size()];
            for (int k = 0; k < requete.length; k++) requete[k] = ((Number) valeurs.get(k)).floatValue();
            Top3.Result r = index.rang(requete);
            if (q > 0) out.append(',');
            out.append("{\"id\":\"").append(p.get("id")).append("\",\"top3\":[");
            for (int i = 0; i < r.ids.length; i++) {
                if (i > 0) out.append(',');
                out.append("{\"id\":\"").append(r.ids[i]).append("\",\"score\":")
                    .append(String.format(Locale.ROOT, "%.17g", r.scores[i])).append('}');
            }
            out.append("],\"gap\":").append(Double.isNaN(r.gap) ? "null" : String.format(Locale.ROOT, "%.17g", r.gap))
                .append(",\"near\":").append(r.nearTop1Count).append('}');
            System.out.println(p.get("id") + " : " + String.join(" > ", r.ids));
        }
        out.append(']');
        try (PrintStream s = new PrintStream(args[2], "UTF-8")) {
            s.print(out);
        }
        System.out.println("OK    " + phrases.size() + " phrases classées par le code Android");
    }
}
