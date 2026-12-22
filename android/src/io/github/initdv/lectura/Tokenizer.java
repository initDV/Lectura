package io.github.initdv.lectura;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tokenizer E5 (XLM-RoBERTa, SentencePiece Unigram) lu depuis tokenizer.json.
 * Pipeline : normaliseur (Precompiled lu à l’exécution, puis espaces multiples {2,} → espace),
 * pré-tokeniseur Metaspace (préfixe ▁, découpage avant chaque ▁), modèle Unigram (Viterbi),
 * post-traitement &lt;s&gt; A &lt;/s&gt;, troncature à droite à 256 jetons spéciaux compris.
 * Tout élément non reconnu lève une exception : rien n’est deviné.
 * La conformité est testée contre la bibliothèque tokenizers (référence générée en CI), jamais contre elle-même.
 */
final class Tokenizer {
    static final int MAX_LENGTH = 256;
    private static final char METASPACE = '\u2581';
    private static final double UNK_PENALTY = 10.0;
    /** Morceaux de mots (WhitespaceSplit, comme la bibliothèque) : lettres, marques, chiffres et _ ; sinon ponctuation. */
    private static final Pattern WORD_PIECE = Pattern.compile("[\\p{L}\\p{M}\\p{N}_]+|[^\\p{L}\\p{M}\\p{N}_\\s]+");

    /** Résultat d’un encodage : IDs, pièces, et longueur avant troncature (comme la référence). */
    static final class Encoding {
        final int[] ids;
        final String[] tokens;
        final int countBeforeTruncation;

        Encoding(int[] ids, String[] tokens, int countBeforeTruncation) {
            this.ids = ids;
            this.tokens = tokens;
            this.countBeforeTruncation = countBeforeTruncation;
        }

        boolean truncated() { return countBeforeTruncation > MAX_LENGTH; }
    }

    private final String[] pieces;
    private final double[] scores;
    private final Map<String, Integer> index;
    private final int maxPieceLength;
    private final double unkScore;
    private final int unkId;
    private final boolean fuseUnk;
    private final int[] prefixIds;
    private final int[] suffixIds;
    private final List<Step> normalizer;
    private final boolean metaspacePrefix;
    private final boolean wordPieces;
    private final int truncation;

    private interface Step { String apply(String s); }

    private Tokenizer(String[] pieces, double[] scores, Map<String, Integer> index, int maxPieceLength,
                      double unkScore, int unkId, boolean fuseUnk, int[] prefixIds, int[] suffixIds,
                      List<Step> normalizer, boolean metaspacePrefix, boolean wordPieces, int truncation) {
        this.pieces = pieces;
        this.scores = scores;
        this.index = index;
        this.maxPieceLength = maxPieceLength;
        this.unkScore = unkScore;
        this.unkId = unkId;
        this.fuseUnk = fuseUnk;
        this.prefixIds = prefixIds;
        this.suffixIds = suffixIds;
        this.normalizer = normalizer;
        this.metaspacePrefix = metaspacePrefix;
        this.wordPieces = wordPieces;
        this.truncation = truncation;
    }

    static Tokenizer load(File file) throws IOException {
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        return parse(text);
    }

    static Tokenizer parse(String text) {
        Map<String, Object> root = obj(MiniJson.parse(text), "racine");
        Map<String, Object> model = obj(root.get("model"), "model");
        String type = str(model.get("type"), "model.type");
        if (!"Unigram".equals(type)) throw new IllegalArgumentException("Modèle non pris en charge : " + type);
        if (Boolean.TRUE.equals(model.get("byte_fallback"))) throw new IllegalArgumentException("byte_fallback non pris en charge");
        boolean fuse = Boolean.TRUE.equals(model.get("fuse_unk")); // absent = faux (défaut de la bibliothèque)

        List<Object> vocab = arr(model.get("vocab"), "model.vocab");
        int n = vocab.size();
        String[] pieces = new String[n];
        double[] scores = new double[n];
        Map<String, Integer> index = new HashMap<>(n * 2);
        double minScore = Double.POSITIVE_INFINITY;
        int maxLength = 0;
        for (int i = 0; i < n; i++) {
            List<Object> entry = arr(vocab.get(i), "vocab[" + i + "]");
            pieces[i] = str(entry.get(0), "piece");
            scores[i] = num(entry.get(1), "score");
            index.putIfAbsent(pieces[i], i);
            maxLength = Math.max(maxLength, pieces[i].codePointCount(0, pieces[i].length()));
            minScore = Math.min(minScore, scores[i]);
        }
        int unkId = (int) num(model.get("unk_id"), "unk_id");
        if (unkId < 0 || unkId >= n) throw new IllegalArgumentException("unk_id hors vocabulaire");

        List<Step> normalizer = new ArrayList<>();
        collectNormalizer(root.get("normalizer"), normalizer);

        Object pre = root.get("pre_tokenizer");
        boolean words = "Sequence".equals(obj(pre, "pre_tokenizer").get("type"));
        Object metaNode = pre;
        if (words) {
            List<Object> items = arr(obj(pre, "pre_tokenizer").get("pretokenizers"), "pretokenizers");
            if (items.size() != 2 || !"WhitespaceSplit".equals(obj(items.get(0), "pretokenizer").get("type"))) {
                throw new IllegalArgumentException("Séquence de pré-tokeniseurs non prise en charge");
            }
            metaNode = items.get(1);
        }
        boolean metaspacePrefix = checkMetaspace(metaNode);
        if (words && !metaspacePrefix) throw new IllegalArgumentException("WhitespaceSplit sans préfixe ▁ non pris en charge");
        // Troncature : seule la longueur est lue (MiniLm : 128). Le chemin E5 garde MAX_LENGTH.
        int truncation = 0;
        if (root.get("truncation") != null) truncation = (int) num(obj(root.get("truncation"), "truncation").get("max_length"), "max_length");
        int[][] template = parseTemplate(root.get("post_processor"));

        return new Tokenizer(pieces, scores, index, maxLength, minScore - UNK_PENALTY, unkId, fuse,
            template[0], template[1], normalizer, metaspacePrefix, words, truncation);
    }

    private static void collectNormalizer(Object node, List<Step> out) {
        if (node == null) return;
        Map<String, Object> n = obj(node, "normalizer");
        String type = str(n.get("type"), "normalizer.type");
        switch (type) {
            case "Sequence":
                for (Object item : arr(n.get("normalizers"), "normalizers")) collectNormalizer(item, out);
                break;
            case "Precompiled": {
                Charsmap charsmap = new Charsmap(Base64.getDecoder().decode(str(n.get("precompiled_charsmap"), "charsmap")));
                out.add(charsmap::apply);
                break;
            }
            case "Replace": {
                Map<String, Object> pattern = obj(n.get("pattern"), "pattern");
                if (!" {2,}".equals(pattern.get("Regex")) || !" ".equals(n.get("content"))) {
                    throw new IllegalArgumentException("Replace non pris en charge : " + n);
                }
                out.add(s -> s.replaceAll(" {2,}", " "));
                break;
            }
            default:
                throw new IllegalArgumentException("Normaliseur non pris en charge : " + type);
        }
    }

    /**
     * Vérifie le Metaspace et retourne true si ▁ est ajouté en tête.
     * Format récent : prepend_scheme (always / first / never). Format ancien : add_prefix_space (défaut vrai).
     * « split » absent vaut vrai (défaut de la bibliothèque). Tout autre cas est refusé.
     */
    private static boolean checkMetaspace(Object node) {
        Map<String, Object> m = obj(node, "pre_tokenizer");
        if (!"Metaspace".equals(m.get("type"))) throw new IllegalArgumentException("Pré-tokeniseur non pris en charge : " + m.get("type"));
        Object replacement = m.containsKey("replacement") ? m.get("replacement") : "\u2581";
        if (!(replacement instanceof String) || ((String) replacement).length() != 1 || ((String) replacement).charAt(0) != METASPACE) {
            throw new IllegalArgumentException("replacement non pris en charge : " + replacement);
        }
        Object split = m.containsKey("split") ? m.get("split") : Boolean.TRUE;
        if (!Boolean.TRUE.equals(split)) throw new IllegalArgumentException("split=false non pris en charge");
        boolean prefix;
        if (m.containsKey("prepend_scheme")) {
            String scheme = str(m.get("prepend_scheme"), "prepend_scheme");
            if (!"always".equals(scheme) && !"first".equals(scheme) && !"never".equals(scheme)) {
                throw new IllegalArgumentException("prepend_scheme non pris en charge : " + scheme);
            }
            prefix = !"never".equals(scheme);
        } else {
            prefix = !Boolean.FALSE.equals(m.get("add_prefix_space"));
        }
        return prefix;
    }

    /** Gabarit single : retourne {jetons avant A, jetons après A}. */
    private static int[][] parseTemplate(Object node) {
        Map<String, Object> pp = obj(node, "post_processor");
        if (!"TemplateProcessing".equals(pp.get("type"))) throw new IllegalArgumentException("Post-traitement non pris en charge");
        Map<String, Object> specials = obj(pp.get("special_tokens"), "special_tokens");
        List<Integer> before = new ArrayList<>();
        List<Integer> after = new ArrayList<>();
        boolean seenSequence = false;
        for (Object raw : arr(pp.get("single"), "single")) {
            Map<String, Object> item = obj(raw, "single[]");
            if (item.containsKey("SpecialToken")) {
                String name = str(obj(item.get("SpecialToken"), "SpecialToken").get("id"), "id");
                List<Object> ids = arr(obj(specials.get(name), "special " + name).get("ids"), "ids");
                (seenSequence ? after : before).add((int) num(ids.get(0), "id"));
            } else if (item.containsKey("Sequence")
                && "A".equals(obj(item.get("Sequence"), "Sequence").get("id"))) {
                seenSequence = true;
            } else {
                throw new IllegalArgumentException("Gabarit non pris en charge : " + item);
            }
        }
        if (!seenSequence) throw new IllegalArgumentException("Gabarit sans séquence A");
        return new int[][] {toArray(before), toArray(after)};
    }

    private static int[] toArray(List<Integer> values) {
        int[] out = new int[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = values.get(i);
        return out;
    }

    /** Forme normalisée (pour diagnostic des écarts). */
    String normalize(String text) {
        String s = text;
        for (Step step : normalizer) s = step.apply(s);
        return s;
    }

    /** Vrai si la pièce exacte existe dans le vocabulaire (pour diagnostic). */
    boolean hasPiece(String piece) {
        return index.containsKey(piece);
    }

    /** Longueur de troncature de tokenizer.json (0 si absente). Utilisée seulement par le chemin MiniLm. */
    int truncationLength() {
        return truncation;
    }

    Encoding encode(String text) {
        return encode(text, MAX_LENGTH);
    }

    /** Encodage tronqué à maxLength jetons spéciaux compris (troncature à droite, comme la bibliothèque). */
    Encoding encode(String text, int maxLength) {
        String s = text;
        for (Step step : normalizer) s = step.apply(s);
        List<Integer> bodyIds = new ArrayList<>();
        List<String> bodyTexts = new ArrayList<>();
        if (wordPieces) {
            // WhitespaceSplit puis Metaspace (préfixe ▁ à chaque morceau) : ponctuation et mots sont séparés.
            Matcher m = WORD_PIECE.matcher(s);
            while (m.find()) unigram(METASPACE + m.group(), bodyIds, bodyTexts);
        } else {
            String replaced = s.replace(' ', METASPACE);
            // Metaspace : ▁ ajouté en tête (schéma « always » ou « first ») sauf si le texte commence déjà par ▁.
            String prepared = metaspacePrefix && (replaced.isEmpty() || replaced.charAt(0) != METASPACE) ? METASPACE + replaced : replaced;
            for (String chunk : splitBeforeMetaspace(prepared)) unigram(chunk, bodyIds, bodyTexts);
        }

        int special = prefixIds.length + suffixIds.length;
        int before = bodyIds.size() + special;
        int keep = Math.min(bodyIds.size(), maxLength - special);
        int[] ids = new int[keep + special];
        String[] tokens = new String[keep + special];
        int k = 0;
        for (int id : prefixIds) { ids[k] = id; tokens[k] = pieces[id]; k++; }
        for (int i = 0; i < keep; i++) { ids[k] = bodyIds.get(i); tokens[k] = bodyTexts.get(i); k++; }
        for (int id : suffixIds) { ids[k] = id; tokens[k] = pieces[id]; k++; }
        return new Encoding(ids, tokens, before);
    }

    private static List<String> splitBeforeMetaspace(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (cp == METASPACE && current.length() > 0) {
                out.add(current.toString());
                current.setLength(0);
            }
            current.appendCodePoint(cp);
            i += Character.charCount(cp);
        }
        if (current.length() > 0) out.add(current.toString());
        return out;
    }

    /**
     * Viterbi sur points de code : somme maximale des scores. Un caractère sans jeton exact devient inconnu
     * (ID unk, texte = caractère brut, comme la bibliothèque tokenizers). fuse_unk fusionne les inconnus consécutifs.
     */
    private void unigram(String chunk, List<Integer> outIds, List<String> outTexts) {
        int[] cps = chunk.codePoints().toArray();
        int n = cps.length;
        double[] best = new double[n + 1];
        Arrays.fill(best, Double.NEGATIVE_INFINITY);
        best[0] = 0;
        int[] from = new int[n + 1];
        int[] via = new int[n + 1];
        for (int i = 0; i < n; i++) {
            if (best[i] == Double.NEGATIVE_INFINITY) continue;
            boolean single = false;
            StringBuilder candidate = new StringBuilder();
            for (int j = i; j < n && j - i < maxPieceLength; j++) {
                candidate.appendCodePoint(cps[j]);
                Integer id = index.get(candidate.toString());
                if (id == null) continue;
                if (j == i) single = true;
                double score = best[i] + scores[id];
                if (score > best[j + 1]) { best[j + 1] = score; from[j + 1] = i; via[j + 1] = id; }
            }
            if (!single) {
                double score = best[i] + unkScore;
                if (score > best[i + 1]) { best[i + 1] = score; from[i + 1] = i; via[i + 1] = unkId; }
            }
        }
        List<Integer> reversedIds = new ArrayList<>();
        List<String> reversedTexts = new ArrayList<>();
        for (int p = n; p > 0; p = from[p]) {
            int id = via[p];
            reversedIds.add(id);
            reversedTexts.add(id == unkId ? new String(cps, from[p], p - from[p]) : pieces[id]);
        }
        for (int i = reversedIds.size() - 1; i >= 0; i--) {
            int id = reversedIds.get(i);
            String text = reversedTexts.get(i);
            int last = outIds.size() - 1;
            if (fuseUnk && id == unkId && last >= 0 && outIds.get(last) == unkId) {
                outTexts.set(last, outTexts.get(last) + text);
                continue;
            }
            outIds.add(id);
            outTexts.add(text);
        }
    }

    private static Map<String, Object> obj(Object o, String what) {
        if (!(o instanceof Map)) throw new IllegalArgumentException("Objet attendu : " + what);
        @SuppressWarnings("unchecked") Map<String, Object> m = (Map<String, Object>) o;
        return m;
    }

    private static List<Object> arr(Object o, String what) {
        if (!(o instanceof List)) throw new IllegalArgumentException("Tableau attendu : " + what);
        @SuppressWarnings("unchecked") List<Object> l = (List<Object>) o;
        return l;
    }

    private static String str(Object o, String what) {
        if (!(o instanceof String)) throw new IllegalArgumentException("Chaîne attendue : " + what);
        return (String) o;
    }

    private static double num(Object o, String what) {
        if (!(o instanceof Double)) throw new IllegalArgumentException("Nombre attendu : " + what);
        return (Double) o;
    }

    /** Charsmap SentencePiece : trie à double tableau (4 octets de taille, puis unités, puis chaînes NUL-terminées). */
    private static final class Charsmap {
        private final int[] units;
        private final byte[] strings;

        Charsmap(byte[] blob) {
            if (blob.length < 4) throw new IllegalArgumentException("charsmap tronqué");
            ByteBuffer buffer = ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN);
            long trieBytes = buffer.getInt(0) & 0xffffffffL;
            if (trieBytes % 4 != 0 || 4 + trieBytes > blob.length) throw new IllegalArgumentException("charsmap incohérent");
            units = new int[(int) (trieBytes / 4)];
            for (int i = 0; i < units.length; i++) units[i] = buffer.getInt(4 + 4 * i);
            strings = Arrays.copyOfRange(blob, (int) (4 + trieBytes), blob.length);
        }

        private static int offset(long unit) {
            return (int) ((unit >>> 10) << (((unit >>> 9) & 1) << 3));
        }

        /** Correspondance la plus longue depuis pos : (longueur << 32) | position du remplacement, ou -1. */
        long longest(byte[] text, int pos) {
            long best = -1;
            int node = offset(units[0] & 0xffffffffL);
            for (int i = pos; i < text.length; i++) {
                int c = text[i] & 0xff;
                if (c == 0) break;
                node ^= c;
                if (node < 0 || node >= units.length) break;
                long unit = units[node] & 0xffffffffL;
                if ((unit & 0x800000ffL) != c) break;
                node ^= offset(unit);
                if (node < 0 || node >= units.length) break;
                if (((unit >>> 8) & 1) == 1) {
                    best = ((long) (i - pos + 1) << 32) | (units[node] & 0x7fffffffL);
                }
            }
            return best;
        }

        String apply(String input) {
            byte[] in = input.getBytes(StandardCharsets.UTF_8);
            ByteArrayOutputStream out = new ByteArrayOutputStream(in.length + 16);
            int pos = 0;
            while (pos < in.length) {
                long match = longest(in, pos);
                if (match >= 0) {
                    int length = (int) (match >>> 32);
                    for (int p = (int) (match & 0x7fffffffL); p < strings.length && strings[p] != 0; p++) out.write(strings[p]);
                    pos += length;
                } else {
                    int length = Math.min(utf8Length(in[pos]), in.length - pos);
                    out.write(in, pos, length);
                    pos += length;
                }
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }

        private static int utf8Length(byte b) {
            int u = b & 0xff;
            if (u >= 0xf0) return 4;
            if (u >= 0xe0) return 3;
            if (u >= 0xc0) return 2;
            return 1;
        }
    }
}
