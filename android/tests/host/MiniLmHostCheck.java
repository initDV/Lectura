package io.github.initdv.lectura;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Parité MiniLM : Tokenizer Java + MiniLmEncoder (OrtLocal, JVM) contre la référence Python (tokenizers + ONNX Runtime).
 * Usage : MiniLmHostCheck modele.onnx tokenizer.json reference.json rapport.txt seuil_cosinus
 * Échec si un découpage diffère (ids), ou si le cosinus minimal est sous le seuil. Ce n’est PAS un test sur téléphone.
 */
public final class MiniLmHostCheck {
    private MiniLmHostCheck() {}

    public static void main(String[] args) throws Exception {
        double threshold = Double.parseDouble(args[4]);
        Map<?, ?> root = (Map<?, ?>) MiniJson.parse(new String(Files.readAllBytes(Paths.get(args[2])), StandardCharsets.UTF_8));
        List<?> records = (List<?>) root.get("records");
        Tokenizer tokenizer = Tokenizer.load(new File(args[1]));
        List<String> report = new ArrayList<>();
        report.add("modele_sha256=" + root.get("model_sha256") + " tokenizer_sha256=" + root.get("tokenizer_sha256")
            + " seuil_cosinus=" + threshold + " phrases=" + records.size());
        double minCos = 1;
        double maxDiff = 0;
        int idMismatch = 0;
        try (MiniLmEncoder encoder = new MiniLmEncoder(new OrtLocal(), new File(args[0]), tokenizer, 2)) {
            for (Object o : records) {
                Map<?, ?> r = (Map<?, ?>) o;
                String id = (String) r.get("id");
                String text = (String) r.get("text");
                List<?> pyIds = (List<?>) r.get("ids");
                Tokenizer.Encoding javaEncoding = tokenizer.encode(text, MiniLmEncoder.MAX_TOKENS);
                int javaCount = javaEncoding.ids.length;
                int firstDiff = -1;
                for (int i = 0; i < Math.min(javaCount, pyIds.size()); i++) {
                    if (firstDiff < 0 && javaEncoding.ids[i] != ((Number) pyIds.get(i)).intValue()) firstDiff = i;
                }
                boolean same = javaCount == pyIds.size() && firstDiff < 0;
                if (!same) idMismatch++;
                if (id.equals("P01") || id.equals("P07")) {
                    List<?> pyTok = (List<?>) r.get("tokens");
                    report.add("diag " + id + " normalise_py=" + r.get("normalized") + " pre_py=" + r.get("pre"));
                    report.add("diag " + id + " tokens_java=" + String.join("|", javaEncoding.tokens));
                    report.add("diag " + id + " tokens_py=" + String.join("|", pyTok.stream().map(Object::toString).toArray(String[]::new)));
                }
                float[] java = encoder.embed(text);
                List<?> py = (List<?>) r.get("vector");
                float[] reference = new float[py.size()];
                for (int i = 0; i < reference.length; i++) reference[i] = (float) ((Number) py.get(i)).doubleValue();
                double cos = 0;
                double diff = 0;
                for (int i = 0; i < java.length; i++) {
                    cos += (double) java[i] * reference[i];
                    diff = Math.max(diff, Math.abs(java[i] - reference[i]));
                }
                minCos = Math.min(minCos, cos);
                maxDiff = Math.max(maxDiff, diff);
                report.add(id + " jetons_java=" + javaCount + " jetons_py=" + pyIds.size()
                    + " ids=" + (same ? "identiques" : "DIFFERENTS(premier_ecart=" + firstDiff + ")")
                    + " cos=" + String.format("%.7f", cos) + " maxdiff=" + String.format("%.2e", diff));
            }
        }
        report.add("phrases_ids_differentes=" + idMismatch + " cosinus_min=" + String.format("%.7f", minCos)
            + " ecart_max_composantes=" + String.format("%.2e", maxDiff));
        Files.write(Paths.get(args[3]), report, StandardCharsets.UTF_8);
        for (String line : report) System.out.println(line);
        if (idMismatch > 0) throw new IllegalStateException(idMismatch + " phrase(s) avec découpage différent");
        if (minCos < threshold) throw new IllegalStateException("Cosinus minimal " + minCos + " sous le seuil " + threshold);
    }
}
