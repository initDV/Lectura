package io.github.initdv.lectura;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Compare le tokenizer Java à une référence produite par la bibliothèque tokenizers (Python), en CI.
 * Usage : TokenizerReferenceCheck tokenizer.json reference.jsonl attendus rapport.txt
 * attendus = nombre d’encodages attendu (604 pour les phrases publiques, 36 pour les cas difficiles).
 * Sortie non nulle si : écart d’un seul jeton, nombre d’encodages différent, ou référence mal formée.
 */
public final class TokenizerReferenceCheck {
    private TokenizerReferenceCheck() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 4) throw new IllegalArgumentException("usage : tokenizer reference attendus rapport");
        int expected = Integer.parseInt(args[2]);
        Tokenizer tokenizer = Tokenizer.load(new File(args[0]));
        current = tokenizer;
        List<String> lines = Files.readAllLines(Paths.get(args[1]), StandardCharsets.UTF_8);
        List<String> report = new ArrayList<>();
        int headers = 0;
        int encodings = 0;
        int mismatches = 0;
        int truncated = 0;
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            Map<?, ?> record = (Map<?, ?>) MiniJson.parse(line);
            String type = (String) record.get("record_type");
            if ("header".equals(type)) { headers++; continue; }
            if (!"encoding".equals(type)) throw new IllegalArgumentException("record_type inconnu : " + type);
            encodings++;
            String input = record.get("prefix") + (String) record.get("text");
            Tokenizer.Encoding got = tokenizer.encode(input);
            int[] wantIds = ints((List<?>) record.get("ids"));
            String[] wantTokens = strings((List<?>) record.get("tokens"));
            int wantBefore = ((Double) record.get("token_count_before_truncation")).intValue();
            boolean wantTruncated = Boolean.TRUE.equals(record.get("truncated_at_256"));
            if (got.truncated()) truncated++;
            List<String> diffs = new ArrayList<>();
            if (!Arrays.equals(wantIds, got.ids)) diffs.add("ids attendus " + Arrays.toString(wantIds) + " obtenus " + Arrays.toString(got.ids));
            if (!Arrays.equals(wantTokens, got.tokens)) diffs.add("tokens attendus " + Arrays.toString(wantTokens) + " obtenus " + Arrays.toString(got.tokens));
            if (wantBefore != got.countBeforeTruncation) diffs.add("avant troncature " + wantBefore + " obtenu " + got.countBeforeTruncation);
            if (wantTruncated != got.truncated()) diffs.add("truncated_at_256 attendu " + wantTruncated);
            if (!diffs.isEmpty()) {
                mismatches++;
                report.add("ECART " + record.get("id") + " " + escape(record.get("prefix") + "") + " : " + String.join(" ; ", diffs));
                report.add("  diagnostic " + record.get("id") + " " + codepoints(tokenizer.normalize(input)));
            }
        }
        report.add("entetes=" + headers + " encodages=" + encodings + " attendus=" + expected
            + " ecarts=" + mismatches + " tronques=" + truncated);
        Files.write(Paths.get(args[3]), report, StandardCharsets.UTF_8);
        for (String r : report) System.out.println(r);
        if (headers != 1) throw new IllegalStateException("La référence doit contenir exactement un en-tête");
        if (encodings != expected) throw new IllegalStateException("Nombre d’encodages : " + encodings + ", attendu " + expected);
        if (mismatches != 0) throw new IllegalStateException(mismatches + " encodage(s) différent(s) de la référence");
    }

    private static int[] ints(List<?> values) {
        int[] out = new int[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = ((Double) values.get(i)).intValue();
        return out;
    }

    private static String[] strings(List<?> values) {
        String[] out = new String[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = (String) values.get(i);
        return out;
    }

    /** Points de code (hex) de la forme normalisée, avec présence de la pièce exacte dans le vocabulaire. */
    private static String codepoints(String s) {
        StringBuilder out = new StringBuilder("normalise=[");
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            String one = new String(Character.toChars(cp));
            out.append(String.format("%X", cp)).append(one.equals(" ") ? "(sp)" : "");
            out.append("{").append(tokenizerHasPiece(one) ? "v" : "-").append("} ");
            i += Character.charCount(cp);
        }
        return out.toString().trim() + "]";
    }

    private static boolean tokenizerHasPiece(String piece) {
        return current != null && current.hasPiece(piece);
    }

    private static Tokenizer current;

    private static String escape(String s) {
        return s.replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
