package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Encodeur MiniLM (paraphrase-multilingual-MiniLM-L12-v2, ONNX ARM64 qint8, révision épinglée) via OrtLocal.
 * Port de OnnxMiniLmTextEmbedder (Cerveau, commit 2f34172) : sans préfixe, jetons spéciaux inclus, au plus 256 jetons,
 * moyenne masquée, normalisation L2, dimension 384. Rien n’est chargé avant l’action explicite de l’utilisateur.
 */
final class MiniLmEncoder implements AutoCloseable {
    static final int DIMENSIONS = 384;
    /** Troncature de tokenizer.json (128 jetons spéciaux compris) : vérifiée à l’initialisation. */
    static final int MAX_TOKENS = 128;

    private final OrtLocal ort;
    private final OrtLocal.Session session;
    private final Tokenizer tokenizer;
    private final boolean tokenTypes;
    private final String output;

    MiniLmEncoder(OrtLocal ort, File model, Tokenizer tokenizer, int threads) throws Exception {
        this.ort = ort;
        this.tokenizer = tokenizer;
        if (tokenizer.truncationLength() != MAX_TOKENS) throw new IOException("Troncature MiniLM inattendue : " + tokenizer.truncationLength());
        this.session = ort.session(model, threads);
        String name;
        boolean withTypes;
        try {
            Set<String> inputs = session.inputs().keySet();
            if (!inputs.contains("input_ids") || !inputs.contains("attention_mask")) {
                throw new IOException("Entrées ONNX MiniLM inattendues : " + inputs);
            }
            Set<String> outputs = outputNames();
            if (outputs.isEmpty()) throw new IOException("Aucune sortie ONNX MiniLM");
            name = outputs.iterator().next();
            withTypes = inputs.contains("token_type_ids");
        } catch (Exception e) {
            session.close();
            throw e;
        }
        this.output = name;
        this.tokenTypes = withTypes;
    }

    /** Nom de la première sortie, celle que lit le Cerveau (même convention que l’embedder Kotlin). */
    String outputName() {
        return output;
    }

    private Set<String> outputNames() throws Exception {
        Object onnx = session.session;
        Method names = Class.forName("ai.onnxruntime.OrtSession").getMethod("getOutputNames");
        Set<String> out = new LinkedHashSet<>();
        for (Object name : (Iterable<?>) OrtLocal.call(names, onnx)) out.add((String) name);
        return out;
    }

    /** Vecteur normalisé L2 (384 dimensions) du texte, sans préfixe. */
    float[] embed(String text) throws Exception {
        if (text == null || text.trim().isEmpty()) throw new IllegalArgumentException("Texte vide");
        Tokenizer.Encoding encoding = tokenizer.encode(text, MAX_TOKENS);
        int n = encoding.ids.length;
        if (n <= 0) throw new IOException("Aucun jeton MiniLM");
        long[] ids = new long[n];
        long[] mask = new long[n];
        long[] types = new long[n];
        for (int i = 0; i < n; i++) {
            ids[i] = encoding.ids[i];
            mask[i] = 1;
        }
        Map<String, Object> feed = new HashMap<>();
        try (AutoCloseable a = ort.ints(ids, 1L, n);
             AutoCloseable b = ort.ints(mask, 1L, n);
             AutoCloseable c = tokenTypes ? ort.ints(types, 1L, n) : null) {
            feed.put("input_ids", a);
            feed.put("attention_mask", b);
            if (tokenTypes) feed.put("token_type_ids", c);
            try (OrtLocal.Result result = session.run(feed)) {
                return pool(result.floats(output), mask, n);
            }
        }
    }

    /**
     * Sortie [1, n, 384] : moyenne des jetons du masque. Sortie [1, 384] : déjà poolée. Puis normalisation L2.
     */
    static float[] pool(float[] hidden, long[] mask, int n) throws IOException {
        float[] v = new float[DIMENSIONS];
        if (hidden.length == DIMENSIONS) {
            System.arraycopy(hidden, 0, v, 0, DIMENSIONS);
        } else if (hidden.length == n * DIMENSIONS) {
            double[] sum = new double[DIMENSIONS];
            double count = 0;
            for (int t = 0; t < n; t++) {
                if (mask[t] == 0) continue;
                count += 1;
                for (int d = 0; d < DIMENSIONS; d++) sum[d] += hidden[t * DIMENSIONS + d];
            }
            if (count <= 0) throw new IOException("Masque MiniLM vide");
            for (int d = 0; d < DIMENSIONS; d++) v[d] = (float) (sum[d] / count);
        } else {
            throw new IOException("Sortie MiniLM inattendue : " + hidden.length + " valeurs pour " + n + " jetons");
        }
        double squared = 0;
        for (float x : v) squared += (double) x * x;
        double norm = Math.sqrt(squared);
        if (!Double.isFinite(norm) || norm <= 1e-12) throw new IOException("Vecteur MiniLM invalide");
        for (int d = 0; d < DIMENSIONS; d++) v[d] = (float) (v[d] / norm);
        return v;
    }

    @Override
    public void close() {
        session.close();
    }
}
