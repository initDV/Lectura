package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Encodeur E5 (multilingual-e5-small, poids int8 épinglés) via OrtLocal, sans dépendance hors SDK.
 * Même contrat que cerveau/e5_onnx.py : préfixe « query: » ou « passage: », troncature à 256 jetons
 * (spéciaux compris), moyenne masquée, normalisation L2, dimension 384.
 * Rien n’est chargé tant que le Cerveau n’est pas activé et vérifié.
 */
final class E5Encoder implements AutoCloseable {
    static final int DIMENSIONS = 384;
    static final String QUERY_PREFIX = "query: ";
    static final String PASSAGE_PREFIX = "passage: ";

    private final OrtLocal ort;
    private final OrtLocal.Session session;
    private final Tokenizer tokenizer;
    private final boolean tokenTypes;
    private final String output;

    E5Encoder(OrtLocal ort, File model, Tokenizer tokenizer, int threads) throws Exception {
        this.ort = ort;
        this.tokenizer = tokenizer;
        this.session = ort.session(model, threads);
        boolean withTypes;
        try {
            Set<String> inputs = session.inputs().keySet();
            if (!inputs.contains("input_ids") || !inputs.contains("attention_mask")) {
                throw new IOException("Entrées ONNX E5 inattendues : " + inputs);
            }
            // Comme e5_onnx.py : la première sortie du modèle est l’état caché.
            Set<String> outputs = outputNames();
            if (outputs.isEmpty()) throw new IOException("Aucune sortie ONNX E5");
            output = outputs.iterator().next();
            withTypes = inputs.contains("token_type_ids");
        } catch (Exception e) {
            session.close();
            throw e;
        }
        this.tokenTypes = withTypes;
    }

    /** Nom de la première sortie (celle lue par e5_onnx.py), pour la vérification de cohérence. */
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

    /** Vecteur normalisé L2 (384 dimensions) de « query: » ou « passage: » suivi du texte. */
    float[] embed(String text, boolean query) throws Exception {
        Tokenizer.Encoding encoding = tokenizer.encode((query ? QUERY_PREFIX : PASSAGE_PREFIX) + text);
        int n = encoding.ids.length;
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

    /** Moyenne des jetons du masque, puis normalisation L2 (même ordre que e5_onnx.py). */
    static float[] pool(float[] hidden, long[] mask, int n) throws IOException {
        if (hidden.length != n * DIMENSIONS) throw new IOException("Dimension E5 inattendue : " + hidden.length);
        double[] sum = new double[DIMENSIONS];
        double count = 0;
        for (int t = 0; t < n; t++) {
            if (mask[t] == 0) continue;
            count += 1;
            for (int d = 0; d < DIMENSIONS; d++) sum[d] += hidden[t * DIMENSIONS + d];
        }
        if (count <= 0) throw new IOException("Masque E5 vide");
        float[] v = new float[DIMENSIONS];
        double squared = 0;
        for (int d = 0; d < DIMENSIONS; d++) {
            double x = sum[d] / count;
            v[d] = (float) x;
            squared += x * x;
        }
        double norm = Math.sqrt(squared);
        if (!Double.isFinite(norm) || norm <= 1e-12) throw new IOException("Vecteur E5 invalide");
        for (int d = 0; d < DIMENSIONS; d++) v[d] = (float) (v[d] / norm);
        return v;
    }

    @Override
    public void close() {
        session.close();
    }
}
