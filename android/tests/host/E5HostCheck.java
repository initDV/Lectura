package io.github.initdv.lectura;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Compare l’encodeur Java (E5Encoder via OrtLocal, JVM + ONNX Runtime Java) aux vecteurs PC (Python, E5OnnxEncoder).
 * Usage : E5HostCheck modele.onnx tokenizer.json vecteurs.json rapport.txt seuil_cosinus
 * Échec si le cosinus minimal est sous le seuil. Ce n’est PAS un test sur téléphone.
 */
public final class E5HostCheck {
    private E5HostCheck() {}

    public static void main(String[] args) throws Exception {
        double threshold = Double.parseDouble(args[4]);
        Map<?, ?> root = (Map<?, ?>) MiniJson.parse(new String(Files.readAllBytes(Paths.get(args[2])), StandardCharsets.UTF_8));
        List<?> records = (List<?>) root.get("records");
        Tokenizer tokenizer = Tokenizer.load(new File(args[1]));
        List<String> report = new ArrayList<>();
        report.add("modele_sha256_python=" + root.get("model_sha256") + " seuil_cosinus=" + threshold + " vecteurs=" + records.size());
        double minCos = 1;
        double maxDiff = 0;
        List<float[]> javaVectors = new ArrayList<>();
        List<float[]> pythonVectors = new ArrayList<>();
        List<String> roles = new ArrayList<>();
        try (E5Encoder encoder = new E5Encoder(new OrtLocal(), new File(args[0]), tokenizer, 2)) {
            for (Object o : records) {
                Map<?, ?> r = (Map<?, ?>) o;
                boolean query = "query".equals(r.get("role"));
                float[] java = encoder.embed((String) r.get("text"), query);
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
                report.add(r.get("id") + " " + r.get("role") + " cos=" + String.format("%.7f", cos) + " maxdiff=" + String.format("%.2e", diff));
                javaVectors.add(java);
                pythonVectors.add(reference);
                roles.add((String) r.get("role"));
            }
        }
        // Scores requête × passage : même matrice côté Java et côté Python.
        double maxScoreDiff = 0;
        for (int q = 0; q < javaVectors.size(); q++) {
            if (!"query".equals(roles.get(q))) continue;
            for (int p = 0; p < javaVectors.size(); p++) {
                if (!"passage".equals(roles.get(p))) continue;
                double sj = dot(javaVectors.get(q), javaVectors.get(p));
                double sp = dot(pythonVectors.get(q), pythonVectors.get(p));
                maxScoreDiff = Math.max(maxScoreDiff, Math.abs(sj - sp));
            }
        }
        report.add("cosinus_min=" + String.format("%.7f", minCos) + " ecart_max_composantes=" + String.format("%.2e", maxDiff)
            + " ecart_max_scores=" + String.format("%.2e", maxScoreDiff));
        Files.write(Paths.get(args[3]), report, StandardCharsets.UTF_8);
        for (String line : report) System.out.println(line);
        if (minCos < threshold) throw new IllegalStateException("Cosinus minimal " + minCos + " sous le seuil " + threshold);
    }

    private static double dot(float[] a, float[] b) {
        double s = 0;
        for (int i = 0; i < a.length; i++) s += (double) a[i] * b[i];
        return s;
    }
}
