package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pré-planificateur des hologrammes : décide, à partir du seul texte, où un hologramme peut apparaître.
 * Pur calcul, sans Android : testable sur la machine de développement. Autonome : il n’est pas encore branché
 * sur la lecture.
 *
 * Règles :
 * - le texte est découpé en paragraphes (ligne vide), puis en phrases ;
 * - un paragraphe narratif ou une phrase émotionnelle n’accueille jamais d’hologramme (règle dure) ;
 * - une fenêtre est une suite de phrases d’un même paragraphe, assez longue pour être vue (MIN_SHOW_MS) ;
 * - le score d’un hologramme dans une fenêtre est la somme des poids (ln((N+1)/df)) de ses termes présents ;
 *   un terme banal ne suffit jamais seul ; une négation proche ou une citation ne compte pas ;
 * - la sélection maximise le score total sans chevauchement, avec une respiration minimale (GAP_MS) ;
 * - la répétition est pénalisée en ordre de lecture : le k-ième emploi d’un hologramme vaut score / k.
 * Pas de plafond fixe : la densité vient du contenu.
 */
final class HoloPreplanner {
    /** Durée minimale d’un hologramme, comme HoloPlan.MIN_SHOW_MS. */
    static final long MIN_SHOW_MS = 2500;
    /** Respiration minimale entre deux hologrammes. */
    static final long GAP_MS = 3000;
    /** Débit de parole pour estimer la durée d’une fenêtre, comme Script.VOICE_CPS. */
    static final double CHARS_PER_SECOND = 14.0;

    /** Détecteur d’émotion : true si la phrase est un passage émotionnel. */
    interface Gate {
        boolean emotional(String sentence);
    }

    /** Mots banals : ne déclenchent jamais seuls, même rares dans les déclencheurs. */
    static final Set<String> BANAL = set("ainsi air aller alors apres assez aussi autre autres avant avoir beau beaucoup bien bon "
        + "chaque comme deja dire donc donner encore entre etre eux faire fait femme grand guere histoire homme ici jamais jour "
        + "local long lui mais meme mettre moins ne ni non nous pas passer petit peu plus prendre quelque quelques rien sans sous "
        + "tant temps tous tout toute toutes tres trop venir voir vous vrai vraie");
    /** Postures d’enseignement : ne comptent pas comme émotion. */
    static final Set<String> NON_GATING = set("concentre curieux sceptique neutre");
    private static final Set<String> NEG_WORDS = set("ne pas jamais aucun aucune sans ni guere plus rien");
    private static final Set<String> NEG_AFTER_PARTICLE = set("ne n");
    private static final Set<String> NEG_AFTER_WORD = set("pas jamais plus rien aucun");
    private static final Set<String> PRONOUNS = set("il elle ils elles");
    private static final Set<String> PAST = set("avait etait etaient avaient lisait monta sourit ressentit vint soupira leva regarda dit");
    private static final String[] PAST_SUFFIX = {"ait", "aient", "erent", "irent", "urent"};
    private static final String DASH_EM = "\u2014", DASH_EN = "\u2013";
    private static final Pattern BLOCK_SPLIT = Pattern.compile("\\n\\s*\\n");
    private static final Pattern SENTENCE = Pattern.compile("[^.!?\\u2026\\n]+[.!?\\u2026]*[\\u00bb\"\\u201d)]*");
    private static final Pattern QUOTE = Pattern.compile("\\u00ab[^\\u00bb]*\\u00bb");
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}_]+");

    /** Un hologramme placé : identifiant, titre et intervalle de caractères du texte. */
    static final class Placement {
        final String id, title;
        final int from, to;
        final double score;

        Placement(String id, String title, int from, int to, double score) {
            this.id = id;
            this.title = title;
            this.from = from;
            this.to = to;
            this.score = score;
        }
    }

    /** Contextes : auto (détection par passage), technique (passages traités comme expositifs), recit (passages traités comme narratifs). */
    static final String CONTEXT_AUTO = "auto", CONTEXT_TECHNIQUE = "technique", CONTEXT_RECIT = "recit";

    /** Un passage (paragraphe) et ce que le planificateur y a vu : type, phrases émotionnelles, placements. */
    static final class Block {
        final int from, to;
        /** Codes : narratif, expositif (suffixe -contexte si le contexte est imposé). */
        final String kind;
        int emotional, candidates;
        final List<Pick> picks = new ArrayList<>();

        Block(int from, int to, String kind) {
            this.from = from;
            this.to = to;
            this.kind = kind;
        }
    }

    /** Une décision du planificateur : hologramme retenu ou rejeté (avec le motif), et son score. */
    static final class Pick {
        final int from, to;
        /** Statut : retenu, repetition (pénalité), chevauchement (sélection ou respiration). */
        final String id, title, status;
        final double score;

        Pick(int from, int to, String id, String title, double score, String status) {
            this.from = from;
            this.to = to;
            this.id = id;
            this.title = title;
            this.score = score;
            this.status = status;
        }
    }

    /** Résultat : placements et diagnostics (passages, décisions, motifs de rejet). */
    static final class Result {
        final List<Placement> placements = new ArrayList<>();
        final List<Block> detail = new ArrayList<>();
        int blocks, narrativeBlocks, emotionalSentences, candidates, droppedByRepeat;
    }

    private static final class Option {
        final String id;
        final double score;

        Option(String id, double score) {
            this.id = id;
            this.score = score;
        }
    }

    private static final class Candidate {
        final int from, to;
        final List<Option> options;
        final double value;
        final Block owner;

        Candidate(int from, int to, List<Option> options, Block owner) {
            this.from = from;
            this.to = to;
            this.options = options;
            this.value = options.get(0).score;
            this.owner = owner;
        }
    }

    /** Index inversé : pour un ensemble de termes entendus, les hologrammes concernés, en ordre croissant. */
    private static final class Index {
        private final Map<String, List<Integer>> postings = new HashMap<>();
        private final int[] stamp;
        private int token;

        Index(List<HoloTriggers.Entry> entries) {
            stamp = new int[entries.size()];
            for (int k = 0; k < entries.size(); k++) {
                for (String t : entries.get(k).terms) postings.computeIfAbsent(t, x -> new ArrayList<>()).add(k);
            }
        }

        List<Integer> hits(Set<String> heard) {
            token++;
            List<Integer> out = new ArrayList<>();
            for (String t : heard) {
                List<Integer> list = postings.get(t);
                if (list == null) continue;
                for (int k : list) {
                    if (stamp[k] != token) {
                        stamp[k] = token;
                        out.add(k);
                    }
                }
            }
            Collections.sort(out);
            return out;
        }
    }

    private HoloPreplanner() {
    }

    static Result plan(String text, List<HoloTriggers.Entry> entries, Gate gate) {
        return plan(text, entries, gate, CONTEXT_AUTO);
    }

    /** Planifie les hologrammes d’un texte dans un contexte (auto, technique ou recit). Déterministe. */
    static Result plan(String text, List<HoloTriggers.Entry> entries, Gate gate, String context) {
        Result r = new Result();
        int n = entries.size();
        Map<String, Integer> df = new HashMap<>();
        Map<String, String> titles = new HashMap<>();
        for (HoloTriggers.Entry e : entries) {
            titles.put(e.id, e.title);
            for (String t : e.terms) df.merge(t, 1, Integer::sum);
        }
        Map<String, Double> weight = new HashMap<>();
        for (Map.Entry<String, Integer> d : df.entrySet()) weight.put(d.getKey(), HoloTriggers.weight(n, d.getValue()));
        List<List<String>> sortedTerms = new ArrayList<>();
        for (HoloTriggers.Entry e : entries) sortedTerms.add(new ArrayList<>(new TreeSet<>(e.terms)));
        double minScore = HoloTriggers.THRESHOLD_RATIO * Math.log(n + 1.0);
        int minChars = (int) Math.ceil(MIN_SHOW_MS / 1000.0 * CHARS_PER_SECOND);
        int gapChars = (int) Math.ceil(GAP_MS / 1000.0 * CHARS_PER_SECOND);
        List<int[]> quotes = quotes(text);
        String mode = CONTEXT_RECIT.equals(context) || CONTEXT_TECHNIQUE.equals(context) ? context : CONTEXT_AUTO;

        Index index = new Index(entries);
        List<Candidate> cands = new ArrayList<>();
        for (int[] block : blocks(text)) {
            r.blocks++;
            boolean narr = CONTEXT_RECIT.equals(mode) || (!CONTEXT_TECHNIQUE.equals(mode) && narrative(text.substring(block[0], block[1])));
            String kind = narr ? "narratif" : "expositif";
            if (!CONTEXT_AUTO.equals(mode)) kind += "-contexte";
            Block info = new Block(block[0], block[1], kind);
            r.detail.add(info);
            if (narr) {
                r.narrativeBlocks++;
                continue;
            }
            List<int[]> sents = sentences(text, block[0], block[1]);
            // Termes de chaque phrase, calculés une seule fois (les fenêtres les réutilisent).
            List<Set<String>> hitsOf = new ArrayList<>(sents.size());
            for (int[] sent : sents) hitsOf.add(termsIn(text, sent[0], sent[1], quotes, df.keySet()));
            boolean[] emo = new boolean[sents.size()];
            for (int i = 0; i < sents.size(); i++) {
                emo[i] = gate.emotional(text.substring(sents.get(i)[0], sents.get(i)[1]));
                if (emo[i]) {
                    r.emotionalSentences++;
                    info.emotional++;
                }
            }
            for (int i = 0; i < sents.size(); i++) {
                if (emo[i]) continue;
                Set<String> tset = new HashSet<>();
                List<Set<String>> sentSets = new ArrayList<>();
                for (int j = i; j < sents.size(); j++) {
                    if (emo[j]) break;
                    int s0 = sents.get(i)[0], s1 = sents.get(j)[1];
                    Set<String> hits = hitsOf.get(j);
                    tset.addAll(hits);
                    sentSets.add(hits);
                    if (s1 - s0 < minChars) continue;
                    List<Option> options = new ArrayList<>();
                    for (int k : index.hits(tset)) {
                        Map<String, Double> factors = termFactors(entries.get(k).phrases, tset, sentSets);
                        double sc = 0;
                        boolean strong = false;
                        for (String t : sortedTerms.get(k)) {
                            Double f = factors.get(t);
                            if (f == null) continue;
                            sc += weight.get(t) * f;
                            if (!BANAL.contains(t)) strong = true;
                        }
                        if (strong && sc > 0 && sc >= minScore) options.add(new Option(entries.get(k).id, sc));
                    }
                    if (options.isEmpty()) continue;
                    options.sort(Comparator.comparingDouble((Option o) -> -o.score).thenComparing(o -> o.id));
                    cands.add(new Candidate(s0, s1, options, info));
                    info.candidates++;
                }
            }
        }
        r.candidates = cands.size();

        // Sélection optimale sans chevauchement, avec respiration : programmation pondérée.
        cands.sort(Comparator.comparingInt((Candidate c) -> c.to).thenComparingInt(c -> c.from));
        int m = cands.size();
        int[] ends = new int[m];
        for (int k = 0; k < m; k++) ends[k] = cands.get(k).to;
        double[] dp = new double[m + 1];
        boolean[] take = new boolean[m + 1];
        int[] prev = new int[m + 1];
        for (int k = 1; k <= m; k++) {
            Candidate c = cands.get(k - 1);
            int p = countAtMost(ends, k - 1, c.from - gapChars);
            prev[k] = p;
            double withK = c.value + dp[p];
            if (withK > dp[k - 1] + 1e-12) {
                dp[k] = withK;
                take[k] = true;
            } else {
                dp[k] = dp[k - 1];
            }
        }
        List<Candidate> chosen = new ArrayList<>();
        for (int k = m; k > 0; ) {
            if (take[k]) {
                chosen.add(cands.get(k - 1));
                k = prev[k];
            } else {
                k--;
            }
        }
        Collections.reverse(chosen);
        Set<Candidate> kept = Collections.newSetFromMap(new IdentityHashMap<>());
        kept.addAll(chosen);

        // Pénalité progressive de répétition, en ordre de lecture : le k-ième emploi vaut score / k.
        Map<String, Integer> counts = new HashMap<>();
        for (Candidate c : chosen) {
            Option best = null;
            double bestAdj = 0;
            for (Option o : c.options) {
                double adj = o.score / (counts.getOrDefault(o.id, 0) + 1);
                if (adj >= minScore && (best == null || adj > bestAdj + 1e-12
                    || (Math.abs(adj - bestAdj) <= 1e-12 && o.id.compareTo(best.id) < 0))) {
                    best = o;
                    bestAdj = adj;
                }
            }
            if (best == null) {
                r.droppedByRepeat++;
                Option top = c.options.get(0);
                c.owner.picks.add(new Pick(c.from, c.to, top.id, titles.get(top.id), top.score, "repetition"));
                continue;
            }
            counts.merge(best.id, 1, Integer::sum);
            r.placements.add(new Placement(best.id, titles.get(best.id), c.from, c.to, bestAdj));
            c.owner.picks.add(new Pick(c.from, c.to, best.id, titles.get(best.id), bestAdj, "retenu"));
        }
        // Candidats non retenus par la sélection : les deux meilleurs de chaque passage, avec le motif.
        Map<Block, List<Candidate>> rejectedBy = new IdentityHashMap<>();
        for (Candidate c : cands) if (!kept.contains(c)) rejectedBy.computeIfAbsent(c.owner, x -> new ArrayList<>()).add(c);
        for (Block b : r.detail) {
            List<Candidate> rejected = new ArrayList<>(rejectedBy.getOrDefault(b, Collections.<Candidate>emptyList()));
            rejected.sort(Comparator.comparingDouble((Candidate c) -> -c.value).thenComparingInt(c -> c.from));
            for (int k = 0; k < rejected.size() && k < 2; k++) {
                Candidate c = rejected.get(k);
                Option top = c.options.get(0);
                b.picks.add(new Pick(c.from, c.to, top.id, titles.get(top.id), top.score, "chevauchement"));
            }
        }
        return r;
    }

    /**
     * Facteur de poids des termes d’un hologramme entendus dans la fenêtre (règle de ref.py, term_factors).
     * Facteur 1 : déclencheur d’un seul mot, ou deux mots d’un même déclencheur dans une même phrase.
     * Facteur 0,5 : mot isolé d’un déclencheur de plusieurs mots (« ip » dans « suite tcp ip »).
     */
    static Map<String, Double> termFactors(List<Set<String>> phrases, Set<String> heard, List<Set<String>> sentences) {
        Map<String, Double> out = new HashMap<>();
        for (Set<String> ph : phrases) {
            Set<String> hit = new HashSet<>(ph);
            hit.retainAll(heard);
            if (hit.isEmpty()) continue;
            boolean full = ph.size() == 1;
            for (int s = 0; s < sentences.size() && !full; s++) {
                int c = 0;
                for (String w : ph) if (sentences.get(s).contains(w)) c++;
                if (c >= 2) full = true;
            }
            double f = full ? 1.0 : 0.5;
            for (String t : hit) out.merge(t, f, Math::max);
        }
        return out;
    }

    /** Nombre d’éléments de a[0..hi) inférieurs ou égaux à key (a trié). */
    static int countAtMost(int[] a, int hi, int key) {
        int lo = 0, h = hi;
        while (lo < h) {
            int mid = (lo + h) >>> 1;
            if (a[mid] <= key) lo = mid + 1;
            else h = mid;
        }
        return lo;
    }

    /** Paragraphes non vides, en positions de caractères. */
    static List<int[]> blocks(String text) {
        List<int[]> out = new ArrayList<>();
        Matcher m = BLOCK_SPLIT.matcher(text);
        int pos = 0;
        while (m.find()) {
            out.add(new int[] {pos, m.start()});
            pos = m.end();
        }
        out.add(new int[] {pos, text.length()});
        List<int[]> keep = new ArrayList<>();
        for (int[] b : out) if (!blank(text, b[0], b[1])) keep.add(b);
        return keep;
    }

    /** Phrases non vides d’un paragraphe, en positions absolues. */
    static List<int[]> sentences(String text, int a, int b) {
        List<int[]> out = new ArrayList<>();
        Matcher m = SENTENCE.matcher(text.substring(a, b));
        while (m.find()) {
            String seg = m.group();
            int lead = 0;
            while (lead < seg.length() && Character.isWhitespace(seg.charAt(lead))) lead++;
            int end = seg.length();
            while (end > lead && Character.isWhitespace(seg.charAt(end - 1))) end--;
            if (end > lead) {
                int s0 = a + m.start() + lead;
                out.add(new int[] {s0, s0 + (end - lead)});
            }
        }
        return out;
    }

    /** Un paragraphe est narratif s’il porte au moins deux indices (pronoms, passé) ou s’il ouvre un dialogue. */
    static boolean narrative(String block) {
        int cues = 0;
        for (String w : HoloTriggers.words(block)) {
            if (PRONOUNS.contains(w) || PAST.contains(w) || endsWithAny(w)) cues++;
        }
        String lead = block.replaceFirst("^\\s+", "");
        return cues >= 2 || lead.startsWith(DASH_EM) || lead.startsWith(DASH_EN);
    }

    private static boolean endsWithAny(String w) {
        for (String s : PAST_SUFFIX) if (w.endsWith(s)) return true;
        return false;
    }

    private static List<int[]> quotes(String text) {
        List<int[]> out = new ArrayList<>();
        Matcher m = QUOTE.matcher(text);
        while (m.find()) out.add(new int[] {m.start(), m.end()});
        return out;
    }

    /** Termes du lexique présents dans text[s0, s1), hors négations proches et hors citations. */
    static Set<String> termsIn(String text, int s0, int s1, List<int[]> quotes, Set<String> lexicon) {
        Set<String> found = new HashSet<>();
        List<String> raws = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        Matcher m = WORD.matcher(text.substring(s0, s1));
        while (m.find()) {
            raws.add(m.group());
            starts.add(s0 + m.start());
        }
        for (int idx = 0; idx < raws.size(); idx++) {
            int ws = starts.get(idx);
            boolean quoted = false;
            for (int[] q : quotes) if (q[0] <= ws && ws < q[1]) quoted = true;
            if (quoted) continue;
            boolean negatedBefore = false;
            for (int q = Math.max(0, idx - 3); q < idx && !negatedBefore; q++) {
                for (String t : HoloTriggers.words(raws.get(q))) if (NEG_WORDS.contains(t)) negatedBefore = true;
            }
            if (negatedBefore) continue;
            boolean particle = false, word = false;
            for (int q = idx + 1; q <= idx + 4 && q < raws.size(); q++) {
                for (String t : HoloTriggers.words(raws.get(q))) {
                    if (NEG_AFTER_PARTICLE.contains(t)) particle = true;
                    if (NEG_AFTER_WORD.contains(t)) word = true;
                }
            }
            if (particle && word) continue;
            for (String w : HoloTriggers.words(raws.get(idx))) if (lexicon.contains(w)) found.add(w);
        }
        return found;
    }

    static Set<String> set(String words) {
        return new HashSet<>(Arrays.asList(words.trim().split("\\s+")));
    }

    private static boolean blank(String text, int a, int b) {
        for (int i = a; i < b; i++) if (!Character.isWhitespace(text.charAt(i))) return false;
        return true;
    }
}
