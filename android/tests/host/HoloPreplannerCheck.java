package io.github.initdv.lectura;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Tests du pré-planificateur (JVM). Données réelles : les 400 hologrammes des 5 domaines de l’Atlas
 * (commit 6b98039), le corpus de textes de tests/fixtures/preplanificateur, et le lexique émotionnel
 * data/sentiments_fr.json. Les résultats attendus viennent du prototype de référence (attendu.json).
 * Usage : HoloPreplannerCheck <atlas-400.json> <corpus.json> <attendu.json> <sentiments_fr.json>
 */
public final class HoloPreplannerCheck {
    private static int failures = 0;
    private static int passed = 0;

    private static void check(boolean ok, String label) {
        System.out.println((ok ? "OK    " : "ECHEC ") + label);
        if (ok) passed++; else failures++;
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    /** Détecteur émotionnel de test : même règle que le pré-planificateur, avec le lexique du dépôt. */
    static final class LexiconGate implements HoloPreplanner.Gate {
        private final Map<String, Set<String>> exact = new HashMap<>();
        private final List<String[]> prefixes = new ArrayList<>();
        /** Mots exacts marqués « forts » : un seul suffit à rendre la phrase émotionnelle (règle « deux », ref.py). */
        private final Set<String> strong = new HashSet<>();

        LexiconGate(JSONObject sentiments) {
            JSONObject emotions = sentiments.getJSONObject("emotions");
            Iterator<String> names = emotions.keys();
            while (names.hasNext()) {
                String name = names.next();
                JSONObject emo = emotions.getJSONObject(name);
                for (String key : new String[] {"mots", "forts"}) {
                    if (!emo.has(key)) continue;
                    JSONArray a = emo.getJSONArray(key);
                    for (int i = 0; i < a.length(); i++) {
                        String raw = a.getString(i).trim();
                        if (raw.endsWith("*")) {
                            prefixes.add(new String[] {lemmas(raw.replaceAll("\\*+$", "")), name});
                        } else {
                            String k = lemmas(raw);
                            if (!exact.containsKey(k)) exact.put(k, new HashSet<String>());
                            exact.get(k).add(name);
                            if (key.equals("forts")) strong.add(k);
                        }
                    }
                }
            }
        }

        private static String lemmas(String raw) {
            List<String> out = new ArrayList<>();
            for (String w : HoloTriggers.words(raw)) out.add(HoloPreplanner.lemma(w));
            return String.join(" ", out);
        }

        /** Règle « deux » : deux indices lexicaux, ou un terme fort (mot exact). Postures d’enseignement exclues. */
        @Override
        public boolean emotional(String sentence) {
            int hits = 0;
            for (String raw : HoloTriggers.words(sentence)) {
                String w = HoloPreplanner.lemma(raw);
                Set<String> emos = new HashSet<>();
                if (exact.containsKey(w)) emos.addAll(exact.get(w));
                for (String[] p : prefixes) if (!p[0].isEmpty() && w.startsWith(p[0])) emos.add(p[1]);
                boolean indicated = false;
                for (String e : emos) if (!HoloPreplanner.NON_GATING.contains(e)) indicated = true;
                if (!indicated) continue;
                hits++;
                if (strong.contains(w)) return true;
            }
            return hits >= 2;
        }
    }

    /** Vrai si le plan contient l’hologramme id, posé à from, marqué manuel (forçage). */
    private static boolean placedManual(HoloPreplanner.Result r, String id, int from) {
        for (HoloPreplanner.Placement p : r.placements) if (p.manual && p.id.equals(id) && p.from == from) return true;
        return false;
    }

    private static boolean sameRun(HoloPreplanner.Result a, HoloPreplanner.Result b) {
        if (a.placements.size() != b.placements.size()) return false;
        for (int i = 0; i < a.placements.size(); i++) {
            HoloPreplanner.Placement x = a.placements.get(i), y = b.placements.get(i);
            if (!x.id.equals(y.id) || x.from != y.from || x.to != y.to) return false;
        }
        return true;
    }

    public static void main(String[] args) throws Exception {
        JSONArray rows = new JSONArray(read(new File(args[0])));
        List<HoloTriggers.Entry> entries = new ArrayList<>();
        Map<String, String> domainOf = new HashMap<>();
        Set<String> domains = new TreeSet<>();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);
            List<String> triggers = new ArrayList<>();
            JSONArray t = o.getJSONArray("declencheurs");
            for (int j = 0; j < t.length(); j++) triggers.add(t.getString(j));
            entries.add(new HoloTriggers.Entry(o.getString("id"), o.getString("titre"), triggers));
            domainOf.put(o.getString("id"), o.getString("domaine"));
            domains.add(o.getString("domaine"));
            ids.add(o.getString("id"));
        }
        check(entries.size() == 400, "catalogue : 400 hologrammes (" + entries.size() + ")");
        check(domains.size() == 5, "catalogue : 5 domaines " + domains);
        check(ids.size() == 400, "catalogue : identifiants uniques");

        LexiconGate gate = new LexiconGate(new JSONObject(read(new File(args[3]))));
        check(!gate.emotional("Il est triste."), "lexique : un seul indice émotionnel ne suffit pas (règle deux)");
        check(gate.emotional("Elle était triste et en colère."), "lexique : deux indices émotionnels suffisent");
        check(gate.emotional("Bravo, le cache accélère les lectures."), "lexique : un terme fort suffit");
        check(!gate.emotional("Le cache accélère les lectures."), "lexique : phrase technique non émotionnelle");

        JSONArray corpus = new JSONArray(read(new File(args[1])));
        JSONObject expected = new JSONObject(read(new File(args[2])));
        Set<String> usedDomains = new TreeSet<>();
        StringBuilder table = new StringBuilder();
        for (int c = 0; c < corpus.length(); c++) {
            JSONObject item = corpus.getJSONObject(c);
            String id = item.getString("id"), genre = item.getString("genre");
            HoloPreplanner.Result r = HoloPreplanner.plan(item.getString("texte"), entries, gate);
            List<String> got = new ArrayList<>();
            boolean spaced = true, long_enough = true;
            for (int k = 0; k < r.placements.size(); k++) {
                HoloPreplanner.Placement p = r.placements.get(k);
                got.add(p.id);
                usedDomains.add(domainOf.get(p.id));
                if (p.to - p.from < 35) long_enough = false;
                if (k > 0 && p.from - r.placements.get(k - 1).to < 42) spaced = false;
            }
            JSONObject exp = expected.getJSONObject(id);
            List<String> want = new ArrayList<>();
            JSONArray wa = exp.getJSONArray("ids");
            for (int k = 0; k < wa.length(); k++) want.add(wa.getString(k));
            check(got.equals(want), "corpus « " + id + " » : obtenu " + got + ", attendu " + want);
            check(spaced && long_enough, "respiration et durée minimale : « " + id + " »");
            if (genre.equals("narratif") || genre.equals("emotionnel")) {
                check(got.isEmpty(), "aucun hologramme dans un passage " + genre + " : « " + id + " »");
            }
            table.append(String.format("%-12s %-24s %d%n", genre, id, got.size()));
        }
        System.out.print(table);
        check(usedDomains.size() == 5, "corpus : hologrammes placés dans les 5 domaines " + usedDomains);

        // Cas synthétiques : densité sans plafond, répétition pénalisée, mots banals.
        String dense = String.join(" ", Collections.nCopies(12,
            "Le cache mémoire accélère les lectures du processeur, la mémoire vive stocke les données."));
        int denseCount = HoloPreplanner.plan(dense, entries, gate).placements.size();
        check(denseCount == 6, "densité : 12 phrases pertinentes, 6 hologrammes (sans plafond) -> " + denseCount);

        String para = "Le processeur exécute chaque instruction du programme en lisant la mémoire cache. ";
        List<String> paragraphs = new ArrayList<>();
        for (int i = 0; i < 10; i++) paragraphs.add(para + para);
        HoloPreplanner.Result rep = HoloPreplanner.plan(String.join("\n\n", paragraphs), entries, gate);
        // Répétition progressive : le k-ième emploi d’un hologramme exige score/k >= seuil, donc k <= score du premier emploi / seuil.
        double minScore = HoloTriggers.THRESHOLD_RATIO * Math.log(entries.size() + 1.0);
        Map<String, Integer> uses = new HashMap<>();
        Map<String, Double> firstScore = new HashMap<>();
        for (HoloPreplanner.Placement p : rep.placements) {
            uses.merge(p.id, 1, Integer::sum);
            firstScore.putIfAbsent(p.id, p.score);
        }
        boolean progressive = true;
        for (Map.Entry<String, Integer> u : uses.entrySet()) {
            if (u.getValue() > Math.floor(firstScore.get(u.getKey()) / minScore + 1e-9)) progressive = false;
        }
        check(rep.placements.size() == 10 && progressive,
            "répétition progressive : 10 paragraphes identiques, chaque emploi répété est justifié par son score (" + uses + ")");

        int banal = HoloPreplanner.plan("Plus de temps, ne pas attendre, non. Une histoire longue sans fin, sous le ciel.",
            entries, gate).placements.size();
        check(banal == 0, "mots banals : aucun déclenchement seul (" + banal + ")");

        // Non-régression des faux positifs : « ip » seul dans « suite tcp ip », « cellules » seul dans
        // « reseau cellulaire et cellules ». Témoins positifs : les deux mots ensemble, et un déclencheur de deux mots.
        int ipOnly = HoloPreplanner.plan("Le réseau local et l’adresse IP sont deux notions du projet.", entries, gate).placements.size();
        check(ipOnly == 0, "non-régression : « ip » seul ne déclenche pas (" + ipOnly + ")");
        int cellOnly = HoloPreplanner.plan("Les mâles, gros et lourds, sortent de leurs vastes cellules, parcourent les rayons.",
            entries, gate).placements.size();
        check(cellOnly == 0, "non-régression : « cellules » seul ne déclenche pas (" + cellOnly + ")");
        HoloPreplanner.Result cell = HoloPreplanner.plan(
            "Le réseau cellulaire découpe la zone en cellules reliées à une station de base.", entries, gate);
        check(cell.placements.size() == 1 && cell.placements.get(0).id.equals("net-040-reseau-cellulaire-et-cellules"),
            "témoin : « réseau cellulaire » et « cellules » ensemble déclenchent net-040");
        HoloPreplanner.Result unit = HoloPreplanner.plan(
            "Un test unitaire vérifie les calculs avant la livraison du logiciel.", entries, gate);
        check(unit.placements.size() == 1 && unit.placements.get(0).id.equals("info-073-tests-unitaires"),
            "témoin : déclencheur de plusieurs mots entendu en entier déclenche info-073");

        // Déterminisme (lecture et export reprennent le même plan), diagnostic cohérent avec les placements,
        // contexte récit imposé : aucun hologramme. Temps indicatif (non mesuré sur téléphone).
        int mismatch = 0, recitCount = 0;
        long t0 = System.nanoTime();
        for (int c = 0; c < corpus.length(); c++) {
            String texte = corpus.getJSONObject(c).getString("texte");
            HoloPreplanner.Result first = HoloPreplanner.plan(texte, entries, gate, HoloPreplanner.CONTEXT_AUTO);
            HoloPreplanner.Result second = HoloPreplanner.plan(texte, entries, gate, HoloPreplanner.CONTEXT_AUTO);
            if (!sameRun(first, second)) mismatch++;
            int kept = 0;
            for (HoloPreplanner.Block b : first.detail) for (HoloPreplanner.Pick k : b.picks) if ("retenu".equals(k.status)) kept++;
            if (kept != first.placements.size()) mismatch++;
            recitCount += HoloPreplanner.plan(texte, entries, gate, HoloPreplanner.CONTEXT_RECIT).placements.size();
        }
        long millis = (System.nanoTime() - t0) / 1_000_000L;
        check(mismatch == 0, "déterminisme et diagnostic cohérent avec les placements (écarts " + mismatch + ")");
        check(recitCount == 0, "contexte récit imposé : aucun hologramme (" + recitCount + ")");
        System.out.println("temps de planification des " + corpus.length() + " textes (hôte, indicatif) : " + millis + " ms");

        // Décisions manuelles (même scénario que export_attendu.py) : bloquer retire la fenêtre, forcer la pose.
        String demo = "Le processeur exécute les instructions une à une. Son horloge à quartz bat à une fréquence de plusieurs gigahertz, "
            + "et chaque battement synchronise les étapes du calcul. L’unité arithmétique et logique effectue les additions, "
            + "les comparaisons et les opérations booléennes sur des registres de 64 bits.";
        HoloPreplanner.Result base = HoloPreplanner.plan(demo, entries, gate, HoloPreplanner.CONTEXT_AUTO);
        check(base.placements.size() == 2 && base.placements.get(0).id.equals("cpu-072-frequency-ghz"),
            "décisions : sans décision, la première fenêtre est cpu-072 (" + base.placements.size() + ")");
        String firstWindow = demo.substring(base.placements.get(0).from, base.placements.get(0).to);
        List<HoloPreplanner.Decision> block = new ArrayList<>();
        block.add(new HoloPreplanner.Decision(HoloPreplanner.ACTION_BLOCK, firstWindow, null));
        HoloPreplanner.Result blocked = HoloPreplanner.plan(demo, entries, gate, HoloPreplanner.CONTEXT_AUTO, block);
        boolean overlapBlocked = false;
        for (HoloPreplanner.Placement p : blocked.placements) if (p.from < base.placements.get(0).to && base.placements.get(0).from < p.to) overlapBlocked = true;
        check(!overlapBlocked && blocked.placements.size() == 1 && blocked.placements.get(0).id.equals("cpu-071-quartz-clock-pll"),
            "décisions : bloquer retire la fenêtre et libère le voisin cpu-071 (" + blocked.placements.size() + ")");
        int at = demo.indexOf("Son horloge");
        String forcedWindow = demo.substring(at, demo.indexOf("calcul.") + 7);
        List<HoloPreplanner.Decision> force = new ArrayList<>();
        force.add(new HoloPreplanner.Decision(HoloPreplanner.ACTION_FORCE, forcedWindow, "cpu-071-quartz-clock-pll"));
        HoloPreplanner.Result forced = HoloPreplanner.plan(demo, entries, gate, HoloPreplanner.CONTEXT_AUTO, force);
        boolean manualKept = false;
        for (HoloPreplanner.Placement p : forced.placements) if (p.manual && p.id.equals("cpu-071-quartz-clock-pll")) manualKept = true;
        check(manualKept && forced.placements.size() == 1 && forced.placements.get(0).from == at,
            "décisions : forcer pose cpu-071 à sa fenêtre, marquée manuelle (" + forced.placements.size() + ")");

        // Forçage manuel (texte de test : les 6 passages reconstruits) : candidat faible, priorité sur les blocages,
        // persistance et actualisation du diagnostic.
        String six = "Ce cours traite de l’ordinateur, de la manière dont il calcule, communique et apprend. Nous allons suivre le chemin d’une information, depuis le processeur jusqu’aux réseaux, puis jusqu’aux modèles d’intelligence artificielle.\n"
            + "\n"
            + "Le processeur exécute les instructions une à une. Son horloge à quartz bat à une fréquence de plusieurs gigahertz, et chaque battement synchronise les étapes du calcul. L’unité arithmétique et logique effectue les additions, les comparaisons et les opérations booléennes sur des registres de 64 bits.\n"
            + "\n"
            + "Un paquet traverse le réseau en plusieurs étapes. Le protocole TCP ouvre une connexion, numérote les segments et redemande ceux qui manquent. L’adresse IP indique la destination, tandis que la couche Ethernet transporte la trame sur le câble ou la liaison radio.\n"
            + "\n"
            + "La lectrice ne voyait plus la fin de la route. Elle avait peur, puis elle sourit en reconnaissant la lumière de la maison. Son cœur battait vite, et la joie revenait par vagues.\n"
            + "\n"
            + "Le cerveau compte environ quatre-vingt-six milliards de neurones. Chaque neurone reçoit des signaux par ses dendrites et transmet l’influx par son axone. Aux synapses, la transmission chimique renforce ou affaiblit la connexion selon l’activité passée.\n"
            + "\n"
            + "Un algorithme est une suite finie d’opérations qui résout un problème. Pour trier une liste, on compare les éléments deux à deux et l’on répète la comparaison jusqu’à ce que l’ordre soit atteint. La complexité mesure combien d’opérations croissent avec la taille des données.\n"
            + "\n";
        HoloPreplanner.Result sixBase = HoloPreplanner.plan(six, entries, gate, HoloPreplanner.CONTEXT_AUTO);
        HoloPreplanner.Pick weakPick = null;
        for (HoloPreplanner.Block blk : sixBase.detail) for (HoloPreplanner.Pick k : blk.picks) if (weakPick == null && k.status.equals("faible")) weakPick = k;
        check(weakPick != null, "forçage : le texte de test contient un candidat faible");
        if (weakPick != null) {
            List<HoloPreplanner.Decision> forcedList = new ArrayList<>();
            forcedList.add(new HoloPreplanner.Decision(HoloPreplanner.ACTION_FORCE, six.substring(weakPick.from, weakPick.to), weakPick.id));
            HoloPreplanner.Result forcedWeak = HoloPreplanner.plan(six, entries, gate, HoloPreplanner.CONTEXT_AUTO, forcedList);
            check(placedManual(forcedWeak, weakPick.id, weakPick.from), "forçage d’un candidat faible : posé et marqué manuel");
            // Persistance : enregistrement, relecture, nouveau calcul (actualisation du diagnostic)
            List<HoloPreplanner.Decision> reloaded = HoloPreplanner.decisionsFromJson(
                new JSONArray(HoloPreplanner.decisionsJson(forcedList).toString()));
            HoloPreplanner.Result again = HoloPreplanner.plan(six, entries, gate, HoloPreplanner.CONTEXT_AUTO, reloaded);
            check(sameRun(forcedWeak, again) && placedManual(again, weakPick.id, weakPick.from),
                "persistance : décision relue et nouveau calcul donnent le même plan forcé");
            check(HoloPreplanner.decisionsKey(reloaded).equals(HoloPreplanner.decisionsKey(forcedList)),
                "persistance : la clé de session est la même après relecture");
            check(!HoloPreplanner.decisionsKey(new ArrayList<HoloPreplanner.Decision>()).equals(HoloPreplanner.decisionsKey(forcedList)),
                "session : retirer la décision change la clé (lecture relancée)");
            boolean shownManual = false;
            for (HoloPreplanner.Block blk : again.detail) for (HoloPreplanner.Pick k : blk.picks)
                if (k.status.equals("manuel") && k.from == weakPick.from) shownManual = true;
            check(shownManual, "diagnostic : l’hologramme forcé apparaît « manuel » après actualisation");
        }

        // Priorité du forçage : un écarté qui chevauche un retenu bloqué est posé ; le bloqué ne l’est pas.
        int pairs = 0, pairsOk = 0;
        for (HoloPreplanner.Placement pB : sixBase.placements) for (HoloPreplanner.Block blk : sixBase.detail) for (HoloPreplanner.Pick pK : blk.picks) {
            if (!pK.status.equals("chevauchement") || !(pK.from < pB.to && pB.from < pK.to)) continue;
            pairs++;
            List<HoloPreplanner.Decision> ds = new ArrayList<>();
            ds.add(new HoloPreplanner.Decision(HoloPreplanner.ACTION_BLOCK, six.substring(pB.from, pB.to), null));
            ds.add(new HoloPreplanner.Decision(HoloPreplanner.ACTION_FORCE, six.substring(pK.from, pK.to), pK.id));
            HoloPreplanner.Result r = HoloPreplanner.plan(six, entries, gate, HoloPreplanner.CONTEXT_AUTO, ds);
            boolean autoInside = false;
            for (HoloPreplanner.Placement p : r.placements) if (!p.manual && p.from < pB.to && pB.from < p.to) autoInside = true;
            if (placedManual(r, pK.id, pK.from) && !autoInside) pairsOk++;
        }
        check(pairs > 0 && pairsOk == pairs, "priorité : forçage sur fenêtre bloquée posé, bloqué écarté (" + pairsOk + "/" + pairs + ")");

        // Deux forçages qui se chevauchent : le plus récent (dernier saisi) gagne, l’ancien devient « conflit ».
        int swaps = 0, swapsOk = 0;
        for (HoloPreplanner.Placement pB : sixBase.placements) for (HoloPreplanner.Block blk : sixBase.detail) for (HoloPreplanner.Pick pK : blk.picks) {
            if (!pK.status.equals("chevauchement") || !(pK.from < pB.to && pB.from < pK.to)) continue;
            swaps++;
            List<HoloPreplanner.Decision> ds = new ArrayList<>();
            ds.add(new HoloPreplanner.Decision(HoloPreplanner.ACTION_FORCE, six.substring(pK.from, pK.to), pK.id));
            ds.add(new HoloPreplanner.Decision(HoloPreplanner.ACTION_FORCE, six.substring(pB.from, pB.to), pB.id));
            HoloPreplanner.Result r = HoloPreplanner.plan(six, entries, gate, HoloPreplanner.CONTEXT_AUTO, ds);
            boolean oldConflict = false;
            for (HoloPreplanner.Block b2 : r.detail) for (HoloPreplanner.Pick k : b2.picks)
                if (k.status.equals("conflit") && k.from == pK.from && k.to == pK.to) oldConflict = true;
            boolean oldPlaced = false;
            for (HoloPreplanner.Placement p : r.placements) if (p.from == pK.from && p.to == pK.to && p.id.equals(pK.id)) oldPlaced = true;
            if (placedManual(r, pB.id, pB.from) && oldConflict && !oldPlaced) swapsOk++;
        }
        check(swaps > 0 && swapsOk == swaps, "priorité : le forçage le plus récent remplace l’ancien, qui devient « conflit » (" + swapsOk + "/" + swaps + ")");

        // Relecture d’un enregistrement : entrées invalides ignorées, une décision par texte (la dernière gagne).
        JSONArray raw = new JSONArray("[{\"action\":\"forcer\",\"texte\":\"abc def\",\"id\":\"x\"},"
            + "{\"action\":\"inconnue\",\"texte\":\"a\"},{\"action\":\"bloquer\",\"texte\":\"\"},"
            + "{\"action\":\"bloquer\",\"texte\":\"abc def\"}]");
        List<HoloPreplanner.Decision> clean = HoloPreplanner.decisionsFromJson(raw);
        check(clean.size() == 1 && clean.get(0).action.equals(HoloPreplanner.ACTION_BLOCK) && clean.get(0).text.equals("abc def"),
            "relecture : entrées invalides ignorées, la dernière décision d’un texte l’emporte");

        System.out.println(passed + " OK, " + failures + " ECHEC");
        if (failures > 0) System.exit(1);
    }
}
