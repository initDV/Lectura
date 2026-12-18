#include "holo_plan.hpp"

#include <QJsonValue>
#include <QRegularExpression>

#include <algorithm>
#include <cmath>
#include <map>
#include <unordered_map>
#include <utility>

namespace lectura::holo {
namespace {

// Ensembles de mots : mêmes listes que HoloTriggers.java et HoloPreplanner.java.
std::set<QString> wordSet(const char *list) {
    std::set<QString> out;
    for (const QString &w : QString::fromUtf8(list).split(u' ', Qt::SkipEmptyParts)) out.insert(w);
    return out;
}

const std::set<QString> &stopwords() {
    static const std::set<QString> s = wordSet(
        "a au aux avec ce ces dans de des du elle en est et il ils la le les leur l d j m n s t c qu qui que ou par pour "
        "sa se ses son sur un une y the of and to in is");
    return s;
}

const std::set<QString> &banal() {
    static const std::set<QString> s = wordSet(
        "ne pas non plus sous entre long air histoire jour temps homme femme tout tous toute toutes tres bien mais donc "
        "alors aussi comme encore deja ici lui nous vous eux moins avant apres ainsi meme autre autres chaque quelque "
        "quelques rien tant peu beaucoup assez trop beau bon grand petit vrai vraie fait faire etre avoir dire voir aller "
        "venir prendre donner mettre passer jamais sans ni guere local table page dynamique programmation");
    return s;
}

const std::set<QString> &nonGating() {
    static const std::set<QString> s = wordSet("concentre curieux sceptique neutre");
    return s;
}

const std::set<QString> &negWords() {
    static const std::set<QString> s = wordSet("ne pas jamais aucun aucune sans ni guere plus rien");
    return s;
}

const std::set<QString> &negAfterParticle() {
    static const std::set<QString> s = wordSet("ne n");
    return s;
}

const std::set<QString> &negAfterWord() {
    static const std::set<QString> s = wordSet("pas jamais plus rien aucun");
    return s;
}

const std::set<QString> &pronouns() {
    static const std::set<QString> s = wordSet("il elle ils elles");
    return s;
}

const std::set<QString> &past() {
    static const std::set<QString> s = wordSet("avait etait etaient avaient lisait monta sourit ressentit vint soupira leva regarda dit");
    return s;
}

const QStringList &pastSuffix() {
    static const QStringList s = {"ait", "aient", "erent", "irent", "urent"};
    return s;
}

const QRegularExpression &blockSplit() {
    static const QRegularExpression re(QStringLiteral("\\n\\s*\\n"));
    return re;
}

const QRegularExpression &sentenceRe() {
    static const QRegularExpression re(QStringLiteral("[^.!?\\x{2026}\\n]+[.!?\\x{2026}]*[\\x{00bb}\"\\x{201d})]*"));
    return re;
}

const QRegularExpression &quoteRe() {
    static const QRegularExpression re(QStringLiteral("\\x{00ab}[^\\x{00bb}]*\\x{00bb}"));
    return re;
}

const QRegularExpression &wordRe() {
    static const QRegularExpression re(QStringLiteral("[\\p{L}\\p{N}_]+"));
    return re;
}

// Espace au sens de Java (Character.isWhitespace) : les espaces insécables ne comptent pas.
bool javaWhitespace(QChar ch) {
    const ushort u = ch.unicode();
    if (u == 0xA0 || u == 0x2007 || u == 0x202F) return false;
    if ((u >= 9 && u <= 13) || (u >= 0x1C && u <= 0x1F)) return true;
    const QChar::Category cat = ch.category();
    return cat == QChar::Separator_Space || cat == QChar::Separator_Line || cat == QChar::Separator_Paragraph;
}

// Espace au sens de \s de Java (ASCII seulement).
bool asciiSpace(QChar ch) {
    const ushort u = ch.unicode();
    return u == ' ' || (u >= 9 && u <= 13);
}

bool blank(const QString &text, int a, int b) {
    for (int i = a; i < b; ++i)
        if (!javaWhitespace(text.at(i))) return false;
    return true;
}

using Span = std::pair<int, int>;

std::vector<Span> quotes(const QString &text) {
    std::vector<Span> out;
    auto it = quoteRe().globalMatch(text);
    while (it.hasNext()) {
        const auto m = it.next();
        out.emplace_back(int(m.capturedStart(0)), int(m.capturedEnd(0)));
    }
    return out;
}

// Paragraphes non vides, en positions de caractères.
std::vector<Span> blocksOf(const QString &text) {
    std::vector<Span> all;
    int pos = 0;
    auto it = blockSplit().globalMatch(text);
    while (it.hasNext()) {
        const auto m = it.next();
        all.emplace_back(pos, int(m.capturedStart(0)));
        pos = int(m.capturedEnd(0));
    }
    all.emplace_back(pos, int(text.size()));
    std::vector<Span> keep;
    for (const Span &b : all)
        if (!blank(text, b.first, b.second)) keep.push_back(b);
    return keep;
}

// Phrases non vides d’un paragraphe, en positions absolues.
std::vector<Span> sentencesOf(const QString &text, int a, int b) {
    std::vector<Span> out;
    const QString sub = text.mid(a, b - a);
    auto it = sentenceRe().globalMatch(sub);
    while (it.hasNext()) {
        const auto m = it.next();
        const QString seg = m.captured(0);
        int lead = 0;
        while (lead < seg.size() && javaWhitespace(seg.at(lead))) ++lead;
        int end = seg.size();
        while (end > lead && javaWhitespace(seg.at(end - 1))) --end;
        if (end > lead) {
            const int s0 = a + int(m.capturedStart(0)) + lead;
            out.emplace_back(s0, s0 + (end - lead));
        }
    }
    return out;
}

bool endsWithPastSuffix(const QString &w) {
    for (const QString &s : pastSuffix())
        if (w.endsWith(s)) return true;
    return false;
}

// Un paragraphe est narratif s’il porte au moins deux indices, ou s’il ouvre un dialogue.
bool narrative(const QString &block) {
    int cues = 0;
    for (const QString &w : words(block))
        if (pronouns().count(w) || past().count(w) || endsWithPastSuffix(w)) ++cues;
    int lead = 0;
    while (lead < block.size() && asciiSpace(block.at(lead))) ++lead;
    const QString rest = block.mid(lead);
    return cues >= 2 || rest.startsWith(QChar(0x2014)) || rest.startsWith(QChar(0x2013));
}

// Termes (lemmatisés) du lexique présents dans text[s0, s1), hors négations proches et hors citations.
std::set<QString> termsIn(const QString &text, int s0, int s1, const std::vector<Span> &quoteSpans,
                          const std::set<QString> &lexicon) {
    std::set<QString> found;
    const QString sub = text.mid(s0, s1 - s0);
    std::vector<QString> raws;
    std::vector<int> starts;
    auto it = wordRe().globalMatch(sub);
    while (it.hasNext()) {
        const auto m = it.next();
        raws.push_back(m.captured(0));
        starts.push_back(s0 + int(m.capturedStart(0)));
    }
    for (int idx = 0; idx < int(raws.size()); ++idx) {
        const int ws = starts[idx];
        bool quoted = false;
        for (const Span &q : quoteSpans)
            if (q.first <= ws && ws < q.second) quoted = true;
        if (quoted) continue;
        bool negatedBefore = false;
        for (int q = std::max(0, idx - 3); q < idx && !negatedBefore; ++q)
            for (const QString &t : words(raws[q]))
                if (negWords().count(t)) negatedBefore = true;
        if (negatedBefore) continue;
        bool particle = false, word = false;
        for (int q = idx + 1; q <= idx + 4 && q < int(raws.size()); ++q)
            for (const QString &t : words(raws[q])) {
                if (negAfterParticle().count(t)) particle = true;
                if (negAfterWord().count(t)) word = true;
            }
        if (particle && word) continue;
        for (const QString &w : words(raws[idx])) {
            const QString l = lemma(w);
            if (lexicon.count(l)) found.insert(l);
        }
    }
    return found;
}

// Facteur de poids des termes d’un hologramme entendus dans la fenêtre (ref.py, term_factors).
std::map<QString, double> termFactors(const std::vector<std::set<QString>> &phrases, const std::set<QString> &heard,
                                      const std::vector<std::set<QString>> &sentences) {
    std::map<QString, double> out;
    for (const auto &ph : phrases) {
        std::set<QString> hit;
        for (const QString &w : ph)
            if (heard.count(w)) hit.insert(w);
        if (hit.empty()) continue;
        bool full = ph.size() == 1;
        for (size_t s = 0; s < sentences.size() && !full; ++s) {
            int c = 0;
            for (const QString &w : ph)
                if (sentences[s].count(w)) ++c;
            if (c >= 2) full = true;
        }
        const double f = full ? 1.0 : 0.5;
        for (const QString &t : hit) {
            auto found = out.find(t);
            if (found == out.end()) out.emplace(t, f);
            else found->second = std::max(found->second, f);
        }
    }
    return out;
}

// Nombre d’éléments de a[0..hi) inférieurs ou égaux à key (a trié).
int countAtMost(const std::vector<int> &a, int hi, int key) {
    int lo = 0, h = hi;
    while (lo < h) {
        const int mid = (lo + h) >> 1;
        if (a[mid] <= key) lo = mid + 1;
        else h = mid;
    }
    return lo;
}

struct Option {
    QString id;
    double score = 0, floor = 0;
};

struct Candidate {
    int from = 0, to = 0;
    std::vector<Option> options;
    double value = 0;
    std::shared_ptr<Block> owner;

    Candidate(int f, int t, std::vector<Option> opts, std::shared_ptr<Block> o)
        : from(f), to(t), options(std::move(opts)), value(options.front().score), owner(std::move(o)) {}
};
using CandPtr = std::shared_ptr<Candidate>;

struct Forced {
    int from = 0, to = 0;
    QString id;
    double score = 0;
    CandPtr source;
};

// Index inversé : pour un ensemble de termes entendus, les hologrammes concernés, en ordre croissant.
class Index {
public:
    explicit Index(const std::vector<TriggerEntry> &entries) {
        for (int k = 0; k < int(entries.size()); ++k)
            for (const QString &t : entries[k].terms) postings_[t].push_back(k);
    }

    std::vector<int> hits(const std::set<QString> &heard) const {
        std::set<int> out;
        for (const QString &t : heard) {
            auto it = postings_.find(t);
            if (it == postings_.end()) continue;
            out.insert(it->second.begin(), it->second.end());
        }
        return std::vector<int>(out.begin(), out.end());
    }

private:
    std::unordered_map<QString, std::vector<int>> postings_;
};

std::vector<TriggerEntry> lemmaEntries(const std::vector<TriggerEntry> &installed) {
    std::vector<TriggerEntry> out;
    out.reserve(installed.size());
    for (const TriggerEntry &e : installed) {
        QStringList triggers;
        for (const auto &ph : e.phrases) {
            QStringList ws;
            for (const QString &w : ph) ws << lemma(w);
            triggers << ws.join(u' ');
        }
        out.push_back(makeEntry(e.id, e.title, triggers));
    }
    return out;
}

// Toutes les fenêtres (fortes puis faibles) dont le texte est exactement window, dans l’ordre du texte.
std::vector<CandPtr> windowsOf(const QString &text, const QString &window, const std::vector<CandPtr> &strong,
                               const std::vector<CandPtr> &weak) {
    std::vector<CandPtr> out;
    for (const CandPtr &c : strong)
        if (text.mid(c->from, c->to - c->from) == window) out.push_back(c);
    for (const CandPtr &c : weak)
        if (text.mid(c->from, c->to - c->from) == window) out.push_back(c);
    return out;
}

}  // namespace

QStringList words(const QString &text) {
    const QString decomposed = text.normalized(QString::NormalizationForm_D);
    QString plain;
    plain.reserve(decomposed.size());
    for (const QChar c : decomposed) {
        const QChar::Category cat = c.category();
        if (cat == QChar::Mark_NonSpacing || cat == QChar::Mark_SpacingCombining || cat == QChar::Mark_Enclosing) continue;
        plain.append(c);
    }
    plain = plain.toLower();
    QStringList out;
    QString current;
    for (const QChar c : plain) {
        const ushort u = c.unicode();
        const bool keep = (u >= 'a' && u <= 'z') || (u >= '0' && u <= '9');
        if (keep) {
            current.append(c);
        } else if (!current.isEmpty()) {
            out << current;
            current.clear();
        }
    }
    if (!current.isEmpty()) out << current;
    return out;
}

QString lemma(const QString &w) {
    if (w.size() > 4 && w.endsWith(u's') && !w.endsWith(QStringLiteral("ss")) && !w.endsWith(QStringLiteral("us"))
        && !w.endsWith(QStringLiteral("is")))
        return w.left(w.size() - 1);
    return w;
}

double weight(int n, int df) { return std::log((n + 1.0) / std::max(1, df)); }

TriggerEntry makeEntry(const QString &id, const QString &title, const QStringList &triggers) {
    TriggerEntry e;
    e.id = id;
    e.title = title;
    for (const QString &trigger : triggers) {
        std::set<QString> one;
        for (const QString &w : words(trigger))
            if (!stopwords().count(w)) one.insert(w);
        e.terms.insert(one.begin(), one.end());
        if (!one.empty() && std::find(e.phrases.begin(), e.phrases.end(), one) == e.phrases.end()) e.phrases.push_back(one);
    }
    return e;
}

Result plan(const QString &text, const std::vector<TriggerEntry> &installed, const Gate &gate, const QString &context,
            const std::vector<Decision> &decisions) {
    Result r;
    const std::vector<TriggerEntry> entries = lemmaEntries(installed);
    const int n = int(entries.size());
    std::map<QString, int> df;
    std::map<QString, QString> titles;
    for (const TriggerEntry &e : entries) {
        titles[e.id] = e.title;
        for (const QString &t : e.terms) ++df[t];
    }
    std::map<QString, double> weightOf;
    std::set<QString> lexicon;
    for (const auto &d : df) {
        weightOf[d.first] = weight(n, d.second);
        lexicon.insert(d.first);
    }
    const double minScore = kThresholdRatio * std::log(n + 1.0);
    const double nearFloor = kNearRatio * minScore;
    const int minChars = int(std::ceil(kMinShowMs / 1000.0 * kCharsPerSecond));
    const int gapChars = int(std::ceil(kGapMs / 1000.0 * kCharsPerSecond));
    const std::vector<Span> quoteSpans = quotes(text);
    const QString mode = (context == kContextRecit || context == kContextTechnique) ? context : QString(kContextAuto);

    const Index index(entries);
    std::vector<CandPtr> cands, weak;
    for (const Span &block : blocksOf(text)) {
        r.blocks++;
        const bool narr = mode == kContextRecit || (mode != kContextTechnique && narrative(text.mid(block.first, block.second - block.first)));
        QString kind = narr ? QStringLiteral("narratif") : QStringLiteral("expositif");
        if (mode != kContextAuto) kind += QStringLiteral("-contexte");
        auto info = std::make_shared<Block>();
        info->from = block.first;
        info->to = block.second;
        info->kind = kind;
        r.detail.push_back(info);
        if (narr) {
            r.narrativeBlocks++;
            continue;
        }
        const std::vector<Span> sents = sentencesOf(text, block.first, block.second);
        std::vector<std::set<QString>> hitsOf;
        hitsOf.reserve(sents.size());
        for (const Span &s : sents) hitsOf.push_back(termsIn(text, s.first, s.second, quoteSpans, lexicon));
        std::vector<bool> emo(sents.size(), false);
        for (size_t i = 0; i < sents.size(); ++i) {
            emo[i] = gate(text.mid(sents[i].first, sents[i].second - sents[i].first));
            if (emo[i]) {
                r.emotionalSentences++;
                info->emotional++;
            }
        }
        for (size_t i = 0; i < sents.size(); ++i) {
            if (emo[i]) continue;
            std::set<QString> tset;
            std::vector<std::set<QString>> sentSets;
            for (size_t j = i; j < sents.size(); ++j) {
                if (emo[j]) break;
                const int s0 = sents[i].first, s1 = sents[j].second;
                const std::set<QString> &hits = hitsOf[j];
                tset.insert(hits.begin(), hits.end());
                sentSets.push_back(hits);
                if (s1 - s0 < minChars) continue;
                std::vector<Option> options;
                bool hasFaible = false;
                Option faible;
                for (const int k : index.hits(tset)) {
                    const TriggerEntry &e = entries[k];
                    const auto factors = termFactors(e.phrases, tset, sentSets);
                    double sc = 0;
                    int nb = 0;
                    for (const QString &t : e.terms) {  // ordre trié, comme le TreeSet Java
                        const auto f = factors.find(t);
                        if (f == factors.end()) continue;
                        sc += weightOf[t] * f->second;
                        if (!banal().count(t)) nb++;
                    }
                    if (nb == 0 || sc <= 0) continue;
                    if (sc >= minScore) {
                        options.push_back(Option{e.id, sc, minScore});
                    } else if (sc >= nearFloor && nb >= 2) {
                        options.push_back(Option{e.id, sc, nearFloor});
                    } else if (!hasFaible || sc > faible.score + 1e-12
                               || (std::abs(sc - faible.score) <= 1e-12 && e.id < faible.id)) {
                        faible = Option{e.id, sc, 0};
                        hasFaible = true;
                    }
                }
                if (options.empty()) {
                    if (hasFaible) weak.push_back(std::make_shared<Candidate>(s0, s1, std::vector<Option>{faible}, info));
                    continue;
                }
                std::stable_sort(options.begin(), options.end(), [](const Option &a, const Option &b) {
                    if (a.score != b.score) return a.score > b.score;
                    return a.id < b.id;
                });
                cands.push_back(std::make_shared<Candidate>(s0, s1, options, info));
                info->candidates++;
            }
        }
    }
    const std::vector<CandPtr> allStrong = cands;

    // Décisions manuelles, prioritaires sur les règles automatiques (même ordre que HoloPreplanner.java).
    std::vector<Forced> forced;
    std::vector<CandPtr> conflicts;
    std::set<const Candidate *> fixedSet;
    std::map<const Candidate *, int> forcedBy;
    for (int di = 0; di < int(decisions.size()); ++di) {
        const Decision &d = decisions[di];
        if (d.action != kActionForce || d.text.isEmpty()) continue;
        for (const CandPtr &hit : windowsOf(text, d.text, cands, weak)) {
            const Option *pick = &hit->options.front();
            for (const Option &o : hit->options)
                if (o.id == d.id) {
                    pick = &o;
                    break;
                }
            bool clash = false;
            for (auto it = forced.begin(); it != forced.end();) {
                if (it->to + gapChars <= hit->from || hit->to + gapChars <= it->from) {
                    ++it;
                    continue;
                }
                const auto by = forcedBy.find(it->source.get());
                if (by != forcedBy.end() && by->second == di) {
                    clash = true;
                    ++it;
                    continue;
                }
                fixedSet.erase(it->source.get());
                conflicts.push_back(it->source);
                forcedBy.erase(it->source.get());
                it = forced.erase(it);
            }
            if (clash) {
                conflicts.push_back(hit);
                continue;
            }
            forced.push_back(Forced{hit->from, hit->to, pick->id, pick->score, hit});
            fixedSet.insert(hit.get());
            forcedBy[hit.get()] = di;
        }
    }
    std::set<const Candidate *> banned;
    std::vector<CandPtr> bannedList;
    for (const Decision &d : decisions) {
        if (d.action != kActionBlock || d.text.isEmpty()) continue;
        for (int at = text.indexOf(d.text); at >= 0; at = text.indexOf(d.text, at + 1)) {
            const int end = at + int(d.text.size());
            for (auto it = cands.begin(); it != cands.end();) {
                const CandPtr &c = *it;
                if (fixedSet.count(c.get()) == 0 && c->from < end && at < c->to) {
                    if (banned.insert(c.get()).second) bannedList.push_back(c);
                    it = cands.erase(it);
                } else {
                    ++it;
                }
            }
        }
    }
    cands.erase(std::remove_if(cands.begin(), cands.end(),
                               [&](const CandPtr &x) {
                                   if (fixedSet.count(x.get())) return true;
                                   for (const Forced &f : forced)
                                       if (!(f.to + gapChars <= x->from || x->to + gapChars <= f.from)) return true;
                                   return false;
                               }),
                cands.end());

    // Sélection optimale sans chevauchement, avec respiration : programmation pondérée.
    std::stable_sort(cands.begin(), cands.end(), [](const CandPtr &a, const CandPtr &b) {
        if (a->to != b->to) return a->to < b->to;
        return a->from < b->from;
    });
    const int m = int(cands.size());
    r.candidates = m;
    std::vector<int> ends(m);
    for (int k = 0; k < m; ++k) ends[k] = cands[k]->to;
    std::vector<double> dp(m + 1, 0.0);
    std::vector<bool> take(m + 1, false);
    std::vector<int> prev(m + 1, 0);
    for (int k = 1; k <= m; ++k) {
        const CandPtr &c = cands[k - 1];
        const int p = countAtMost(ends, k - 1, c->from - gapChars);
        prev[k] = p;
        const double withK = c->value + dp[p];
        if (withK > dp[k - 1] + 1e-12) {
            dp[k] = withK;
            take[k] = true;
        } else {
            dp[k] = dp[k - 1];
        }
    }
    std::vector<CandPtr> chosen;
    for (int k = m; k > 0;) {
        if (take[k]) {
            chosen.push_back(cands[k - 1]);
            k = prev[k];
        } else {
            --k;
        }
    }
    std::reverse(chosen.begin(), chosen.end());
    std::set<const Candidate *> kept;
    for (const CandPtr &c : chosen) kept.insert(c.get());

    // Décisions manuelles d’abord, puis pénalité progressive de répétition, en ordre de lecture.
    std::map<QString, int> counts;
    std::vector<Placement> placed;
    for (const Forced &f : forced) {
        counts[f.id] += 1;
        placed.push_back(Placement{f.id, titles[f.id], f.from, f.to, f.score, true});
        f.source->owner->picks.push_back(Pick{f.from, f.to, f.id, titles[f.id], f.score, QStringLiteral("manuel")});
    }
    for (const CandPtr &c : chosen) {
        const Option *best = nullptr;
        double bestAdj = 0;
        for (const Option &o : c->options) {
            const double adj = o.score / (counts[o.id] + 1);
            if (adj >= o.floor
                && (best == nullptr || adj > bestAdj + 1e-12 || (std::abs(adj - bestAdj) <= 1e-12 && o.id < best->id))) {
                best = &o;
                bestAdj = adj;
            }
        }
        if (best == nullptr) {
            r.droppedByRepeat++;
            const Option &top = c->options.front();
            c->owner->picks.push_back(Pick{c->from, c->to, top.id, titles[top.id], top.score, QStringLiteral("repetition")});
            continue;
        }
        counts[best->id] += 1;
        placed.push_back(Placement{best->id, titles[best->id], c->from, c->to, bestAdj});
        c->owner->picks.push_back(Pick{c->from, c->to, best->id, titles[best->id], bestAdj, QStringLiteral("retenu")});
    }
    std::stable_sort(placed.begin(), placed.end(), [](const Placement &a, const Placement &b) { return a.from < b.from; });
    r.placements = placed;

    // Diagnostic : bloqués, conflits, écartés par le chevauchement (les plus forts), candidats faibles.
    for (const CandPtr &c : bannedList) {
        const Option &top = c->options.front();
        c->owner->picks.push_back(Pick{c->from, c->to, top.id, titles[top.id], top.score, QStringLiteral("bloque")});
    }
    for (const CandPtr &c : conflicts) {
        const Option &top = c->options.front();
        c->owner->picks.push_back(Pick{c->from, c->to, top.id, titles[top.id], top.score, QStringLiteral("conflit")});
    }
    std::set<const Candidate *> conflictSet;
    for (const CandPtr &c : conflicts) conflictSet.insert(c.get());
    std::map<const Block *, std::vector<CandPtr>> rejectedBy, weakBy;
    for (const CandPtr &c : allStrong) {
        if (kept.count(c.get()) || fixedSet.count(c.get()) || banned.count(c.get()) || conflictSet.count(c.get())) continue;
        rejectedBy[c->owner.get()].push_back(c);
    }
    for (const CandPtr &c : weak)
        if (!fixedSet.count(c.get())) weakBy[c->owner.get()].push_back(c);
    const auto byValue = [](const CandPtr &a, const CandPtr &b) {
        if (a->value != b->value) return a->value > b->value;
        return a->from < b->from;
    };
    for (const auto &b : r.detail) {
        auto rejected = rejectedBy[b.get()];
        std::stable_sort(rejected.begin(), rejected.end(), byValue);
        for (int k = 0; k < int(rejected.size()) && k < 6; ++k) {
            const CandPtr &c = rejected[k];
            const Option &top = c->options.front();
            b->picks.push_back(Pick{c->from, c->to, top.id, titles[top.id], top.score, QStringLiteral("chevauchement")});
        }
        auto faibles = weakBy[b.get()];
        std::stable_sort(faibles.begin(), faibles.end(), byValue);
        for (int k = 0; k < int(faibles.size()) && k < 4; ++k) {
            const CandPtr &c = faibles[k];
            const Option &top = c->options.front();
            b->picks.push_back(Pick{c->from, c->to, top.id, titles[top.id], top.score, QStringLiteral("faible")});
        }
    }
    return r;
}

QJsonArray decisionsToJson(const std::vector<Decision> &decisions) {
    QJsonArray out;
    for (const Decision &d : decisions) {
        QJsonObject x;
        x.insert(QStringLiteral("action"), d.action);
        x.insert(QStringLiteral("texte"), d.text);
        x.insert(QStringLiteral("id"), d.id);
        out.append(x);
    }
    return out;
}

std::vector<Decision> decisionsFromJson(const QJsonArray &array) {
    std::vector<Decision> out;
    for (int i = 0; i < array.size() && int(out.size()) < kMaxDecisions; ++i) {
        const QJsonValue value = array.at(i);
        if (!value.isObject()) continue;
        const QJsonObject x = value.toObject();
        const QString action = x.value(QStringLiteral("action")).toString();
        const QString text = x.value(QStringLiteral("texte")).toString();
        QString id = x.value(QStringLiteral("id")).toString();
        if (!(action == kActionBlock || action == kActionForce) || text.isEmpty() || text.size() > kMaxWindow) continue;
        if (id.size() > kMaxId) id = id.left(kMaxId);
        // Une seule décision par texte : la dernière gagne, et prend la dernière place (comme LinkedHashMap).
        out.erase(std::remove_if(out.begin(), out.end(), [&](const Decision &d) { return d.text == text; }), out.end());
        out.push_back(Decision{action, text, id});
    }
    return out;
}

QString decisionsKey(const std::vector<Decision> &decisions) {
    QString key;
    for (const Decision &d : decisions) {
        key += d.action;
        key += QChar(1);
        key += d.text;
        key += QChar(1);
        key += d.id;
        key += QChar(2);
    }
    return key;
}

Gate lexiconGate(const QJsonObject &sentiments) {
    struct Lexicon {
        std::map<QString, std::set<QString>> exact;
        std::vector<std::pair<QString, QString>> prefixes;
        std::set<QString> strong;
    };
    auto lex = std::make_shared<Lexicon>();
    const auto lemmasOf = [](const QString &raw) {
        QStringList out;
        for (const QString &w : words(raw)) out << lemma(w);
        return out.join(u' ');
    };
    const QJsonObject emotions = sentiments.value(QStringLiteral("emotions")).toObject();
    for (auto it = emotions.begin(); it != emotions.end(); ++it) {
        const QString name = it.key();
        const QJsonObject emo = it.value().toObject();
        for (const char *key : {"mots", "forts"}) {
            const QString field = QString::fromLatin1(key);
            if (!emo.contains(field)) continue;
            for (const QJsonValue &v : emo.value(field).toArray()) {
                const QString raw = v.toString().trimmed();
                if (raw.endsWith(u'*')) {
                    QString stem = raw;
                    while (stem.endsWith(u'*')) stem.chop(1);
                    lex->prefixes.emplace_back(lemmasOf(stem), name);
                } else {
                    const QString k = lemmasOf(raw);
                    lex->exact[k].insert(name);
                    if (field == QStringLiteral("forts")) lex->strong.insert(k);
                }
            }
        }
    }
    return [lex](const QString &sentence) {
        int hits = 0;
        for (const QString &raw : words(sentence)) {
            const QString w = lemma(raw);
            std::set<QString> emos;
            const auto found = lex->exact.find(w);
            if (found != lex->exact.end()) emos.insert(found->second.begin(), found->second.end());
            for (const auto &p : lex->prefixes)
                if (!p.first.isEmpty() && w.startsWith(p.first)) emos.insert(p.second);
            bool indicated = false;
            for (const QString &e : emos)
                if (!nonGating().count(e)) indicated = true;
            if (!indicated) continue;
            hits++;
            if (lex->strong.count(w)) return true;
        }
        return hits >= 2;
    };
}

}  // namespace lectura::holo
