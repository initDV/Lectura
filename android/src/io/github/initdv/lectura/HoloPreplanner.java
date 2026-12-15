package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Pré-planificateur des hologrammes : décide, à partir du seul texte, où un hologramme peut apparaître.
 * Pur calcul, sans Android : testable sur la machine de développement.
 *
 * Règles (référence : tools/preplanificateur/ref.py, mêmes valeurs) :
 * - le texte est découpé en paragraphes (ligne vide), puis en phrases ;
 * - un paragraphe narratif n’accueille aucun hologramme ; une phrase émotionnelle non plus (deux indices
 *   lexicaux, ou un terme fort : une seule occurrence faible ne suffit plus à protéger une phrase explicative) ;
 * - les mots sont ramenés au singulier (« algorithmes » = « algorithme ») ;
 * - une fenêtre est une suite de phrases d’un même paragraphe, assez longue pour être vue (MIN_SHOW_MS) ;
 * - le score d’un hologramme dans une fenêtre est la somme des poids (ln((N+1)/df)) de ses termes présents ;
 *   un terme banal ne suffit jamais seul ; une négation proche ou une citation ne compte pas ;
 * - un candidat est retenu s’il atteint le seuil, ou, « bénéfice du doute », s’il atteint NEAR_RATIO × seuil avec
 *   deux termes non banals au moins ; un terme isolé sous le seuil reste un candidat faible, proposé seulement
 *   à la décision manuelle ;
 * - la sélection maximise le score total sans chevauchement, avec une respiration minimale (GAP_MS) ;
 * - la répétition est pénalisée en ordre de lecture : le k-ième emploi d’un hologramme vaut score / k ;
 * - décisions manuelles : bloquer une zone (rien n’y apparaît) ou forcer un hologramme sur une fenêtre.
 * Pas de plafond fixe : la densité vient du contenu.
 */
final class HoloPreplanner {
    /** Durée minimale d’un hologramme, comme HoloPlan.MIN_SHOW_MS. */
    static final long MIN_SHOW_MS = 2500;
    /** Respiration minimale entre deux hologrammes. */
    static final long GAP_MS = 3000;
    /** Débit de parole pour estimer la durée d’une fenêtre, comme Script.VOICE_CPS. */
    static final double CHARS_PER_SECOND = 14.0;
    /** Plancher des candidats « bénéfice du doute » : NEAR_RATIO × seuil (deux termes non banals au moins). */
    static final double NEAR_RATIO = 0.8;
    /** Décisions manuelles : bloquer une zone, ou forcer un hologramme sur une fenêtre. */
    static final String ACTION_BLOCK = "bloquer", ACTION_FORCE = "forcer";

    /** Détecteur d’émotion : true si la phrase est un passage émotionnel. */
    interface Gate {
        boolean emotional(String sentence);
    }

    /** Mots banals : ne déclenchent jamais seuls, même rares dans les déclencheurs. */
    static final Set<String> BANAL = set("ne pas non plus sous entre long air histoire jour temps homme femme "
        + "tout tous toute toutes tres bien mais donc alors aussi comme encore deja ici lui nous vous eux moins "
        + "avant apres ainsi meme autre autres chaque quelque quelques rien tant peu beaucoup assez trop beau bon "
        + "grand petit vrai vraie fait faire etre avoir dire voir aller venir prendre donner mettre passer jamais "
        + "sans ni guere local table page dynamique programmation");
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
        /** Vrai si la décision manuelle a fixé cet hologramme (« forcer »). */
        final boolean manual;

        Placement(String id, String title, int from, int to, double score) {
            this(id, title, from, to, score, false);
        }

        Placement(String id, String title, int from, int to, double score, boolean manual) {
            this.id = id;
            this.title = title;
            this.from = from;
            this.to = to;
            this.score = score;
            this.manual = manual;
        }
    }

    /** Contextes : auto (détection par passage), technique (passages traités comme expositifs), recit (passages traités comme narratifs). */
    static final String CONTEXT_AUTO = "auto", CONTEXT_TECHNIQUE = "technique", CONTEXT_RECIT = "recit";

    /** Un passage (paragraphe) et ce que le planificateur y a vu : type, phrases émotionnelles, décisions. */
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

    /**
     * Une décision du planificateur sur une fenêtre du texte : retenu, manuel, repetition, chevauchement, bloque,
     * faible (sous le seuil, proposé seulement), conflit (forçage impossible). Le texte exact de la fenêtre est
     * {@code text.substring(from, to)}.
     */
    static final class Pick {
        final int from, to;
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

    /** Décision manuelle : action (bloquer ou forcer), texte exact de la fenêtre, identifiant d’hologramme (forcer). */
    static final class Decision {
        final String action, text, id;

        Decision(String action, String text, String id) {
            this.action = action;
            this.text = text;
            this.id = id == null ? "" : id;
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
        final double score, floor;

        Option(String id, double score, double floor) {
            this.id = id;
            this.score = score;
            this.floor = floor;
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

    /** Fenêtre retenue par un forçage manuel. */
    private static final class Forced {
        final int from, to;
        final String id;
        final double score;
        final Candidate source;

        Forced(int from, int to, String id, double score, Candidate source) {
            this.from = from;
            this.to = to;
            this.id = id;
            this.score = score;
            this.source = source;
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
        return plan(text, entries, gate, CONTEXT_AUTO, Collections.<Decision>emptyList());
    }

    static Result plan(String text, List<HoloTriggers.Entry> entries, Gate gate, String context) {
        return plan(text, entries, gate, context, Collections.<Decision>emptyList());
    }

    /**
     * Planifie les hologrammes d’un texte dans un contexte (auto, technique ou recit), avec les décisions manuelles.
     * Déterministe : lecture, export et diagnostic reprennent le même plan à partir des mêmes entrées.
     */
    static Result plan(String text, List<HoloTriggers.Entry> installed, Gate gate, String context, List<Decision> decisions) {
        Result r = new Result();
        List<HoloTriggers.Entry> entries = lemmaEntries(installed);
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
        double nearFloor = NEAR_RATIO * minScore;
        int minChars = (int) Math.ceil(MIN_SHOW_MS / 1000.0 * CHARS_PER_SECOND);
        int gapChars = (int) Math.ceil(GAP_MS / 1000.0 * CHARS_PER_SECOND);
        List<int[]> quotes = quotes(text);
        String mode = CONTEXT_RECIT.equals(context) || CONTEXT_TECHNIQUE.equals(context) ? context : CONTEXT_AUTO;

        Index index = new Index(entries);
        List<Candidate> cands = new ArrayList<>();
        List<Candidate> weak = new ArrayList<>();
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
                    Option faible = null;
                    for (int k : index.hits(tset)) {
                        HoloTriggers.Entry e = entries.get(k);
                        Map<String, Double> factors = termFactors(e.phrases, tset, sentSets);
                        double sc = 0;
                        int nb = 0;
                        for (String t : sortedTerms.get(k)) {
                            Double f = factors.get(t);
                            if (f == null) continue;
                            sc += weight.get(t) * f;
                            if (!BANAL.contains(t)) nb++;
                        }
                        if (nb == 0 || sc <= 0) continue;
                        if (sc >= minScore) {
                            options.add(new Option(e.id, sc, minScore));
                        } else if (sc >= nearFloor && nb >= 2) {
                            // bénéfice du doute : deux termes non banals au moins, jamais un terme isolé
                            options.add(new Option(e.id, sc, nearFloor));
                        } else if (faible == null || sc > faible.score + 1e-12
                            || (Math.abs(sc - faible.score) <= 1e-12 && e.id.compareTo(faible.id) < 0)) {
                            faible = new Option(e.id, sc, 0);
                        }
                    }
                    if (options.isEmpty()) {
                        // candidat faible : jamais placé seul, mais proposé à la décision manuelle
                        if (faible != null) weak.add(new Candidate(s0, s1, Collections.singletonList(faible), info));
                        continue;
                    }
                    options.sort(Comparator.comparingDouble((Option o) -> -o.score).thenComparing(o -> o.id));
                    cands.add(new Candidate(s0, s1, options, info));
                    info.candidates++;
                }
            }
        }
        List<Candidate> allStrong = new ArrayList<>(cands);

        // Décisions manuelles, priorité sur les règles automatiques (seuil, chevauchement, respiration) :
        // 1) « forcer » : toutes les fenêtres de ce texte, fortes ou faibles, avant tout blocage ;
        //    une fenêtre forcée ne se retire pas, sauf si elle chevauche une autre fenêtre forcée (conflit) ;
        // 2) « bloquer » : retire les autres fenêtres qui chevauchent le texte bloqué ;
        // 3) les fenêtres forcées sont posées telles quelles, sans pénalité de répétition ; les autres candidats
        //    qui les chevauchent (avec respiration) sont écartés.
        // Les décisions sont dans l’ordre de saisie : un forçage plus récent remplace un forçage antérieur
        // qui chevauche (le remplacé devient « conflit » dans le diagnostic). Deux occurrences d’un même
        // texte ne se remplacent pas entre elles : elles restent en conflit.
        List<Forced> forced = new ArrayList<>();
        List<Candidate> conflicts = new ArrayList<>();
        Set<Candidate> fixedSet = Collections.newSetFromMap(new IdentityHashMap<Candidate, Boolean>());
        Map<Candidate, Integer> forcedBy = new IdentityHashMap<>();
        for (int di = 0; di < decisions.size(); di++) {
            Decision d = decisions.get(di);
            if (!ACTION_FORCE.equals(d.action) || d.text.isEmpty()) continue;
            for (Candidate hit : windowsOf(text, d.text, cands, weak)) {
                Option pick = hit.options.get(0);
                for (Option o : hit.options) if (o.id.equals(d.id)) { pick = o; break; }
                boolean clash = false;
                Iterator<Forced> fi = forced.iterator();
                while (fi.hasNext()) {
                    Forced f = fi.next();
                    if (f.to + gapChars <= hit.from || hit.to + gapChars <= f.from) continue;
                    if (forcedBy.get(f.source) == di) { clash = true; continue; }
                    fi.remove();
                    fixedSet.remove(f.source);
                    conflicts.add(f.source);
                    forcedBy.remove(f.source);
                }
                if (clash) {
                    conflicts.add(hit);
                    continue;
                }
                forced.add(new Forced(hit.from, hit.to, pick.id, pick.score, hit));
                fixedSet.add(hit);
                forcedBy.put(hit, di);
            }
        }
        Set<Candidate> banned = Collections.newSetFromMap(new IdentityHashMap<Candidate, Boolean>());
        for (Decision d : decisions) {
            if (!ACTION_BLOCK.equals(d.action) || d.text.isEmpty()) continue;
            for (int at = text.indexOf(d.text); at >= 0; at = text.indexOf(d.text, at + 1)) {
                int end = at + d.text.length();
                Iterator<Candidate> it = cands.iterator();
                while (it.hasNext()) {
                    Candidate c = it.next();
                    if (fixedSet.contains(c)) continue;
                    if (c.from < end && at < c.to) {
                        banned.add(c);
                        it.remove();
                    }
                }
            }
        }
        final List<Forced> fixed = forced;
        cands.removeIf(x -> {
            if (fixedSet.contains(x)) return true;
            for (Forced f : fixed) if (!(f.to + gapChars <= x.from || x.to + gapChars <= f.from)) return true;
            return false;
        });

        // Sélection optimale sans chevauchement, avec respiration : programmation pondérée.
        cands.sort(Comparator.comparingInt((Candidate c) -> c.to).thenComparingInt(c -> c.from));
        int m = cands.size();
        r.candidates = m;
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
        Set<Candidate> kept = Collections.newSetFromMap(new IdentityHashMap<Candidate, Boolean>());
        kept.addAll(chosen);

        // Décisions manuelles placées d’abord, puis pénalité progressive de répétition, en ordre de lecture.
        Map<String, Integer> counts = new HashMap<>();
        List<Placement> placed = new ArrayList<>();
        for (Forced f : forced) {
            counts.merge(f.id, 1, Integer::sum);
            placed.add(new Placement(f.id, titles.get(f.id), f.from, f.to, f.score, true));
            f.source.owner.picks.add(new Pick(f.from, f.to, f.id, titles.get(f.id), f.score, "manuel"));
        }
        for (Candidate c : chosen) {
            Option best = null;
            double bestAdj = 0;
            for (Option o : c.options) {
                double adj = o.score / (counts.getOrDefault(o.id, 0) + 1);
                if (adj >= o.floor && (best == null || adj > bestAdj + 1e-12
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
            placed.add(new Placement(best.id, titles.get(best.id), c.from, c.to, bestAdj));
            c.owner.picks.add(new Pick(c.from, c.to, best.id, titles.get(best.id), bestAdj, "retenu"));
        }
        Collections.sort(placed, Comparator.comparingInt((Placement p) -> p.from));
        r.placements.addAll(placed);

        // Diagnostic : bloqués, conflits, écartés par le chevauchement (les plus forts), candidats faibles.
        for (Candidate c : banned) {
            Option top = c.options.get(0);
            c.owner.picks.add(new Pick(c.from, c.to, top.id, titles.get(top.id), top.score, "bloque"));
        }
        for (Candidate c : conflicts) {
            Option top = c.options.get(0);
            c.owner.picks.add(new Pick(c.from, c.to, top.id, titles.get(top.id), top.score, "conflit"));
        }
        Map<Block, List<Candidate>> rejectedBy = new IdentityHashMap<>();
        Set<Candidate> conflictSet = Collections.newSetFromMap(new IdentityHashMap<Candidate, Boolean>());
        conflictSet.addAll(conflicts);
        for (Candidate c : allStrong) {
            if (kept.contains(c) || fixedSet.contains(c) || banned.contains(c) || conflictSet.contains(c)) continue;
            rejectedBy.computeIfAbsent(c.owner, x -> new ArrayList<>()).add(c);
        }
        Map<Block, List<Candidate>> weakBy = new IdentityHashMap<>();
        for (Candidate c : weak) if (!fixedSet.contains(c)) weakBy.computeIfAbsent(c.owner, x -> new ArrayList<>()).add(c);
        for (Block b : r.detail) {
            List<Candidate> rejected = new ArrayList<>(rejectedBy.getOrDefault(b, Collections.<Candidate>emptyList()));
            rejected.sort(Comparator.comparingDouble((Candidate c) -> -c.value).thenComparingInt(c -> c.from));
            for (int k = 0; k < rejected.size() && k < 6; k++) {
                Candidate c = rejected.get(k);
                Option top = c.options.get(0);
                b.picks.add(new Pick(c.from, c.to, top.id, titles.get(top.id), top.score, "chevauchement"));
            }
            List<Candidate> faibles = new ArrayList<>(weakBy.getOrDefault(b, Collections.<Candidate>emptyList()));
            faibles.sort(Comparator.comparingDouble((Candidate c) -> -c.value).thenComparingInt(c -> c.from));
            for (int k = 0; k < faibles.size() && k < 4; k++) {
                Candidate c = faibles.get(k);
                Option top = c.options.get(0);
                b.picks.add(new Pick(c.from, c.to, top.id, titles.get(top.id), top.score, "faible"));
            }
        }
        return r;
    }

    /** Toutes les fenêtres (fortes puis faibles) dont le texte est exactement {@code window}, dans l’ordre du texte. */
    private static List<Candidate> windowsOf(String text, String window, List<Candidate> strong, List<Candidate> weak) {
        List<Candidate> out = new ArrayList<>();
        for (Candidate c : strong) if (text.substring(c.from, c.to).equals(window)) out.add(c);
        for (Candidate c : weak) if (text.substring(c.from, c.to).equals(window)) out.add(c);
        return out;
    }

    /**
     * Forme lemmatisée des hologrammes : chaque mot de déclencheur est ramené au singulier, comme le texte.
     * Les déclencheurs sont reconstruits à partir de leurs mots ; le reste (titres, identifiants) est inchangé.
     */
    static List<HoloTriggers.Entry> lemmaEntries(List<HoloTriggers.Entry> installed) {
        List<HoloTriggers.Entry> out = new ArrayList<>(installed.size());
        for (HoloTriggers.Entry e : installed) {
            List<String> triggers = new ArrayList<>();
            for (Set<String> ph : e.phrases) {
                List<String> words = new ArrayList<>();
                for (String w : ph) words.add(lemma(w));
                triggers.add(String.join(" ", words));
            }
            out.add(new HoloTriggers.Entry(e.id, e.title, triggers));
        }
        return out;
    }

    /** Pluriel français : « algorithmes » devient « algorithme » (mots de plus de 4 lettres en -s, hors -ss, -us, -is). */
    static String lemma(String w) {
        if (w.length() > 4 && w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us") && !w.endsWith("is")) {
            return w.substring(0, w.length() - 1);
        }
        return w;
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

    /** Termes (lemmatisés) du lexique présents dans text[s0, s1), hors négations proches et hors citations. */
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
            for (String w : HoloTriggers.words(raws.get(idx))) {
                String l = lemma(w);
                if (lexicon.contains(l)) found.add(l);
            }
        }
        return found;
    }

    /** Limites des décisions enregistrées : nombre, longueur d’une fenêtre, longueur d’un identifiant. */
    static final int MAX_DECISIONS = 200, MAX_WINDOW = 2000, MAX_ID = 120;

    /** Décisions au format enregistré (reglages.decisionsHolo) : une entrée par décision, dans l’ordre. */
    static JSONArray decisionsJson(List<Decision> decisions) {
        JSONArray out = new JSONArray();
        for (Decision d : decisions) {
            JSONObject x = new JSONObject();
            try {
                x.put("action", d.action);
                x.put("texte", d.text);
                x.put("id", d.id);
            } catch (JSONException e) {
                continue;
            }
            out.put(x);
        }
        return out;
    }

    /**
     * Relit les décisions enregistrées. Entrées invalides ignorées ; une seule décision par texte de fenêtre
     * (la dernière gagne), comme à la saisie.
     */
    static List<Decision> decisionsFromJson(JSONArray array) {
        Map<String, Decision> byText = new LinkedHashMap<>();
        if (array == null) return new ArrayList<>();
        for (int i = 0; i < array.length() && byText.size() < MAX_DECISIONS; i++) {
            JSONObject x = array.optJSONObject(i);
            if (x == null) continue;
            String action = x.optString("action", ""), text = x.optString("texte", ""), id = x.optString("id", "");
            if (!(ACTION_BLOCK.equals(action) || ACTION_FORCE.equals(action)) || text.isEmpty() || text.length() > MAX_WINDOW) continue;
            byText.remove(text);
            byText.put(text, new Decision(action, text, id.length() > MAX_ID ? id.substring(0, MAX_ID) : id));
        }
        return new ArrayList<>(byText.values());
    }

    /** Empreinte exacte des décisions : deux listes identiques donnent la même clé, toute modification la change. */
    static String decisionsKey(List<Decision> decisions) {
        StringBuilder sb = new StringBuilder();
        for (Decision d : decisions) sb.append(d.action).append('\u0001').append(d.text).append('\u0001').append(d.id).append('\u0002');
        return sb.toString();
    }

    static Set<String> set(String words) {
        return new HashSet<>(Arrays.asList(words.trim().split("\\s+")));
    }

    private static boolean blank(String text, int a, int b) {
        for (int i = a; i < b; i++) if (!Character.isWhitespace(text.charAt(i))) return false;
        return true;
    }
}
