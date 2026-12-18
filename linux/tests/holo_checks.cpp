// Pré-planificateur des hologrammes : mêmes assertions que android/tests/host/HoloPreplannerCheck.java,
// sur les mêmes fichiers (catalogue de 400 hologrammes, corpus réel, attendu produit par
// tools/preplanificateur/ref.py, lexique data/sentiments_fr.json, passages de test).

#include "holo_catalog.hpp"
#include "holo_plan.hpp"
#include "holo_show.hpp"
#include "model.hpp"
#include "zipread.hpp"

#include <QDir>
#include <QTemporaryDir>

#include <zlib.h>

#include <QElapsedTimer>
#include <QFile>
#include <QIODevice>
#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QJsonParseError>
#include <QStringList>

#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <map>
#include <set>

using namespace lectura::holo;
using lectura::emotionGate;
using lectura::installedHolograms;
using lectura::installedHologramSvg;
namespace zip = lectura::zip;

namespace {

int passed = 0, failures = 0;

void check(bool ok, const QString &what) {
    if (ok) {
        passed++;
    } else {
        failures++;
        std::printf("ECHEC : %s\n", qPrintable(what));
    }
}

QJsonDocument load(const QString &path) {
    QFile file(path);
    if (!file.open(QIODevice::ReadOnly)) {
        std::printf("fichier illisible : %s\n", qPrintable(path));
        std::exit(2);
    }
    QJsonParseError err;
    QJsonDocument doc = QJsonDocument::fromJson(file.readAll(), &err);
    if (err.error != QJsonParseError::NoError) {
        std::printf("JSON invalide : %s (%s)\n", qPrintable(path), qPrintable(err.errorString()));
        std::exit(2);
    }
    return doc;
}

QString readText(const QString &path) {
    QFile file(path);
    if (!file.open(QIODevice::ReadOnly)) {
        std::printf("fichier illisible : %s\n", qPrintable(path));
        std::exit(2);
    }
    return QString::fromUtf8(file.readAll());
}

bool placedManual(const Result &r, const QString &id, int from) {
    for (const Placement &p : r.placements)
        if (p.manual && p.id == id && p.from == from) return true;
    return false;
}

bool sameRun(const Result &a, const Result &b) {
    if (a.placements.size() != b.placements.size()) return false;
    for (size_t i = 0; i < a.placements.size(); ++i) {
        const Placement &x = a.placements[i], &y = b.placements[i];
        if (x.id != y.id || x.from != y.from || x.to != y.to) return false;
    }
    return true;
}

Result planAuto(const QString &text, const std::vector<TriggerEntry> &entries, const Gate &gate,
                const std::vector<Decision> &decisions = {}) {
    return plan(text, entries, gate, kContextAuto, decisions);
}

// Écriture d’un ZIP de test : entrées stockées ou deflate (zlib brut), comme les packs de l’Atlas.
struct TestEntry {
    QString name;
    QByteArray data;
    bool deflate;
};

QByteArray makeZip(const std::vector<TestEntry> &entries) {
    QByteArray out, central;
    const auto put16 = [](QByteArray &b, quint32 v) {
        b.append(char(v & 0xff));
        b.append(char((v >> 8) & 0xff));
    };
    const auto put32 = [&](QByteArray &b, quint32 v) {
        put16(b, v & 0xffff);
        put16(b, v >> 16);
    };
    for (const TestEntry &e : entries) {
        QByteArray packed = e.data;
        if (e.deflate) {
            z_stream s{};
            deflateInit2(&s, Z_DEFAULT_COMPRESSION, Z_DEFLATED, -MAX_WBITS, 8, Z_DEFAULT_STRATEGY);
            packed.resize(int(deflateBound(&s, uLong(e.data.size()))));
            s.next_in = reinterpret_cast<Bytef *>(const_cast<char *>(e.data.constData()));
            s.avail_in = uInt(e.data.size());
            s.next_out = reinterpret_cast<Bytef *>(packed.data());
            s.avail_out = uInt(packed.size());
            deflate(&s, Z_FINISH);
            packed.resize(int(s.total_out));
            deflateEnd(&s);
        }
        const quint32 local = quint32(out.size());
        const QByteArray name = e.name.toUtf8();
        const quint32 method = e.deflate ? 8 : 0;
        put32(out, 0x04034b50); put16(out, 20); put16(out, 0); put16(out, method); put16(out, 0); put16(out, 0);
        put32(out, 0); put32(out, quint32(packed.size())); put32(out, quint32(e.data.size()));
        put16(out, quint32(name.size())); put16(out, 0);
        out.append(name);
        out.append(packed);
        put32(central, 0x02014b50); put16(central, 20); put16(central, 20); put16(central, 0); put16(central, method);
        put16(central, 0); put16(central, 0); put32(central, 0); put32(central, quint32(packed.size()));
        put32(central, quint32(e.data.size())); put16(central, quint32(name.size())); put16(central, 0);
        put16(central, 0); put16(central, 0); put16(central, 0); put32(central, 0); put32(central, local);
        central.append(name);
    }
    const quint32 start = quint32(out.size());
    out.append(central);
    put32(out, 0x06054b50); put16(out, 0); put16(out, 0); put16(out, quint32(entries.size()));
    put16(out, quint32(entries.size())); put32(out, quint32(central.size())); put32(out, start); put16(out, 0);
    return out;
}

bool writeFile(const QString &path, const QByteArray &bytes) {
    QFile f(path);
    if (!f.open(QIODevice::WriteOnly)) return false;
    return f.write(bytes) == bytes.size();
}

void zipChecks(const QString &dir) {
    const QByteArray stored("texte stocké"), packed = QByteArray(400, 'a') + "fin";
    const QString file = dir + QStringLiteral("/pack.zip");
    writeFile(file, makeZip({{QStringLiteral("a.txt"), stored, false},
                             {QStringLiteral("dossier/b.txt"), packed, true},
                             {QStringLiteral("vide.txt"), QByteArray(), true}}));
    const zip::Archive archive(file);
    check(archive.ok(), QStringLiteral("zip : archive lisible"));
    check(archive.names() == (QStringList() << "a.txt" << "dossier/b.txt" << "vide.txt"),
          QStringLiteral("zip : noms dans l’ordre du répertoire central"));
    check(archive.entry(QStringLiteral("a.txt"), 1000) == stored, QStringLiteral("zip : entrée stockée relue"));
    check(archive.entry(QStringLiteral("dossier/b.txt"), 1000) == packed, QStringLiteral("zip : entrée deflate relue"));
    check(archive.entry(QStringLiteral("dossier/b.txt"), 10).isEmpty(), QStringLiteral("zip : taille maximale respectée"));
    check(archive.entry(QStringLiteral("absent.txt"), 1000).isEmpty(), QStringLiteral("zip : entrée absente"));
    writeFile(dir + QStringLiteral("/bruit.zip"), QByteArray("pas une archive"));
    check(!zip::Archive(dir + QStringLiteral("/bruit.zip")).ok(), QStringLiteral("zip : fichier non ZIP refusé"));
    check(!zip::Archive(dir + QStringLiteral("/absent.zip")).ok(), QStringLiteral("zip : fichier absent refusé"));
}

void catalogueChecks(const QString &dir) {
    const QString root = dir + QStringLiteral("/atlas");
    QDir().mkpath(root + QStringLiteral("/processor"));
    const QByteArray good = QByteArrayLiteral("{\"id\":\"cpu-001-test\",\"title_fr\":\"Processeur test\",\"triggers\":[\"processeur cache\",\"mémoire\"]}");
    const QByteArray svg("<svg/>");
    writeFile(root + QStringLiteral("/processor/1.0.0.zip"), makeZip({
        {QStringLiteral("holograms/cpu-001-test.json"), good, false},
        {QStringLiteral("holograms/cpu-001-test.svg"), svg, false},
        // Sans SVG : ignoré. Identifiant invalide : ignoré. Identifiant différent du nom : ignoré.
        {QStringLiteral("holograms/cpu-002-sans-svg.json"), QByteArrayLiteral("{\"id\":\"cpu-002-sans-svg\",\"triggers\":[\"x\"]}"), false},
        {QStringLiteral("holograms/Mauvais_ID.json"), QByteArrayLiteral("{\"id\":\"Mauvais_ID\",\"triggers\":[\"x\"]}"), false},
        {QStringLiteral("holograms/Mauvais_ID.svg"), svg, false},
        {QStringLiteral("holograms/cpu-003-id.json"), QByteArrayLiteral("{\"id\":\"autre\",\"triggers\":[\"x\"]}"), false},
        {QStringLiteral("holograms/cpu-003-id.svg"), svg, false}}));
    const auto found = installedHolograms(root);
    check(found.size() == 1 && found[0].id == QStringLiteral("cpu-001-test"),
          QStringLiteral("catalogue : seul l’hologramme complet est retenu (%1)").arg(int(found.size())));
    if (found.size() == 1) {
        check(found[0].title == QStringLiteral("Processeur test"), QStringLiteral("catalogue : titre title_fr"));
        check(found[0].terms.count(QStringLiteral("memoire")) == 1 && found[0].terms.count(QStringLiteral("processeur")) == 1,
              QStringLiteral("catalogue : déclencheurs normalisés (accents, mots vides)"));
    }
    check(installedHolograms(dir + QStringLiteral("/absent")).empty(), QStringLiteral("catalogue : dossier absent, aucun hologramme"));
    check(installedHologramSvg(root, QStringLiteral("cpu-001-test")) == svg,
          QStringLiteral("catalogue : SVG de l’hologramme complet lu dans le pack"));
    check(installedHologramSvg(root, QStringLiteral("cpu-002-sans-svg")).isEmpty(),
          QStringLiteral("catalogue : SVG absent, rien à afficher"));
}

// Fenêtres d’apparition, placement et animation des hologrammes sur la scène (holo_show).
void showChecks() {
    const QString text = QStringLiteral("Première phrase du passage. Seconde phrase ici.");
    QVector<lectura::Cue> cues = lectura::splitText(text);
    check(cues.size() == 2, QStringLiteral("affichage : deux répliques pour deux phrases"));
    if (cues.size() != 2) return;
    cues[0].start = 0; cues[0].speechEnd = 3000; cues[0].end = 3000;
    cues[1].start = 3000; cues[1].speechEnd = 6000; cues[1].end = 6000;
    const std::set<QString> installed{QStringLiteral("alpha")};
    // Deux placements du même hologramme, au début de chaque réplique.
    const std::vector<Placement> placed{
        {QStringLiteral("alpha"), QStringLiteral("Alpha"), int(cues[0].offset), int(cues[0].offset) + 10, 1.0, false},
        {QStringLiteral("alpha"), QStringLiteral("Alpha"), int(cues[1].offset), int(cues[1].offset) + 10, 1.0, false}};

    const auto blocked = lectura::holo::timeline(placed, cues, installed, 20000);
    check(blocked.size() == 1 && blocked[0].from == 0,
          QStringLiteral("affichage : délai de réapparition respecté (un seul passage à 20 s)"));
    if (!blocked.empty()) check(blocked[0].to >= 2500, QStringLiteral("affichage : durée minimale de 2,5 s"));

    const auto repeated = lectura::holo::timeline(placed, cues, installed, 0);
    check(repeated.size() == 2 && std::abs(repeated[1].from - 3000) < 1e-6,
          QStringLiteral("affichage : délai nul, second passage calé sur la seconde réplique"));
    if (repeated.size() == 2) check(repeated[0].to <= repeated[1].from + 1e-6,
                                    QStringLiteral("affichage : une fenêtre ne dépasse pas le début de la suivante"));

    const auto absent = lectura::holo::timeline(placed, cues, std::set<QString>{}, 0);
    check(absent.empty(), QStringLiteral("affichage : hologramme non installé, rien à afficher"));

    // Cadre : 480 × 300 ajusté à 96 % de la zone, centré ; décalage borné au bord.
    const QRectF centred = lectura::holo::placementRect(QRectF(0, 0, 480, 300), 100, 0, 0);
    check(std::abs(centred.width() - 460.8) < 1e-6 && std::abs(centred.left() - 9.6) < 1e-6,
          QStringLiteral("placement : 96 % de la zone, centré"));
    const QRectF shifted = lectura::holo::placementRect(QRectF(0, 0, 480, 300), 100, 50, 0);
    check(std::abs(shifted.right() - 480) < 1e-6, QStringLiteral("placement : décalage borné au bord de la zone"));

    // Animations : opacité (linéaire) et translation (ease-in-out, symétrique à mi-course).
    const QByteArray svg = QByteArrayLiteral(
        "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 480 300\"><style>"
        ".atlas-motion{animation: fade 1000ms linear infinite}"
        ".atlas-motion.slide{animation: slide 2000ms ease-in-out infinite}"
        "@keyframes fade{from{opacity:0} to{opacity:1}}"
        "@keyframes slide{from{transform:translateX(0px)} to{transform:translateX(100px)}}"
        "</style><rect class=\"atlas-motion\" width=\"10\" height=\"10\"/>"
        "<path class=\"atlas-motion slide\" d=\"M0 0\"/><circle cx=\"5\" cy=\"5\" r=\"2\"/></svg>");
    const lectura::holo::HologramArt art(svg);
    check(art.ok(), QStringLiteral("animation : SVG lu"));
    // À 1 s : l’opacité (1 s) est au début de son cycle, la translation (2 s) à mi-course.
    const QByteArray mid = art.at(1000, false);
    check(mid.contains("opacity:0.000") && mid.contains("translate(50.000 0.000)") && mid.contains("<circle"),
          QStringLiteral("animation : opacité et translation calculées à l’instant donné"));
    check(art.at(500, true) == svg, QStringLiteral("animation : Réduire les animations rend le SVG source"));
    check(lectura::holo::HologramArt(QByteArrayLiteral("<html/>")).at(0, false) == QByteArrayLiteral("<html/>"),
          QStringLiteral("animation : document qui n’est pas un SVG rendu tel quel"));
}

void emotionChecks(const QString &dir) {
    bool loaded = false;
    const Gate gate = emotionGate(QStringLiteral(LECTURA_TEST_REPO), &loaded);
    check(loaded && gate(QStringLiteral("Elle était triste et en colère.")),
          QStringLiteral("émotion : lexique des ressources chargé"));
    bool missing = true;
    const Gate none = emotionGate(dir, &missing);
    check(!missing && !none(QStringLiteral("Elle était triste et en colère.")),
          QStringLiteral("émotion : lexique absent, aucun passage émotionnel"));
}

}  // namespace

int main() {
    const QString root = QStringLiteral(LECTURA_TEST_REPO);
    const QString fx = root + QStringLiteral("/tests/fixtures");

    // Catalogue : 400 hologrammes, 5 domaines, identifiants uniques.
    const QJsonArray rows = load(fx + "/holo/atlas-declencheurs-400.json").array();
    std::vector<TriggerEntry> entries;
    std::map<QString, QString> domainOf;
    std::set<QString> domains, ids;
    for (const QJsonValue &v : rows) {
        const QJsonObject o = v.toObject();
        QStringList triggers;
        for (const QJsonValue &t : o.value(QStringLiteral("declencheurs")).toArray()) triggers << t.toString();
        const QString id = o.value(QStringLiteral("id")).toString();
        const QString domaine = o.value(QStringLiteral("domaine")).toString();
        entries.push_back(makeEntry(id, o.value(QStringLiteral("titre")).toString(), triggers));
        domainOf[id] = domaine;
        domains.insert(domaine);
        ids.insert(id);
    }
    check(entries.size() == 400, QStringLiteral("catalogue : 400 hologrammes (%1)").arg(int(entries.size())));
    check(domains.size() == 5, QStringLiteral("catalogue : 5 domaines (%1)").arg(int(domains.size())));
    check(ids.size() == 400, QStringLiteral("catalogue : identifiants uniques"));

    // Détecteur émotionnel : règle « deux » et termes forts.
    const Gate gate = lexiconGate(load(root + "/data/sentiments_fr.json").object());
    check(!gate("Il est triste."), QStringLiteral("lexique : un seul indice émotionnel ne suffit pas (règle deux)"));
    check(gate("Elle était triste et en colère."), QStringLiteral("lexique : deux indices émotionnels suffisent"));
    check(gate("Bravo, le cache accélère les lectures."), QStringLiteral("lexique : un terme fort suffit"));
    check(!gate("Le cache accélère les lectures."), QStringLiteral("lexique : phrase technique non émotionnelle"));

    // Corpus réel : placements attendus, respiration, durée minimale, aucun passage narratif ou émotionnel retenu.
    const QJsonArray corpus = load(fx + "/preplanificateur/corpus.json").array();
    const QJsonObject expected = load(fx + "/preplanificateur/attendu.json").object();
    std::set<QString> usedDomains;
    for (const QJsonValue &cv : corpus) {
        const QJsonObject item = cv.toObject();
        const QString id = item.value(QStringLiteral("id")).toString();
        const QString genre = item.value(QStringLiteral("genre")).toString();
        const Result r = planAuto(item.value(QStringLiteral("texte")).toString(), entries, gate);
        QStringList got;
        bool spaced = true, longEnough = true;
        for (size_t k = 0; k < r.placements.size(); ++k) {
            const Placement &p = r.placements[k];
            got << p.id;
            usedDomains.insert(domainOf[p.id]);
            if (p.to - p.from < 35) longEnough = false;
            if (k > 0 && p.from - r.placements[k - 1].to < 42) spaced = false;
        }
        QStringList want;
        for (const QJsonValue &w : expected.value(id).toObject().value(QStringLiteral("ids")).toArray()) want << w.toString();
        check(got == want, QStringLiteral("corpus « %1 » : obtenu %2, attendu %3").arg(id, got.join(u", "), want.join(u", ")));
        check(spaced && longEnough, QStringLiteral("respiration et durée minimale : « %1 »").arg(id));
        if (genre == QStringLiteral("narratif") || genre == QStringLiteral("emotionnel"))
            check(got.isEmpty(), QStringLiteral("aucun hologramme dans un passage %1 : « %2 »").arg(genre, id));
    }
    check(usedDomains.size() == 5, QStringLiteral("corpus : hologrammes placés dans les 5 domaines (%1)").arg(int(usedDomains.size())));

    // Cas synthétiques : densité sans plafond, répétition pénalisée, mots banals, faux positifs.
    QStringList denseParts;
    for (int i = 0; i < 12; ++i)
        denseParts << QStringLiteral("Le cache mémoire accélère les lectures du processeur, la mémoire vive stocke les données.");
    const int denseCount = int(planAuto(denseParts.join(u' '), entries, gate).placements.size());
    check(denseCount == 6, QStringLiteral("densité : 12 phrases pertinentes, 6 hologrammes (sans plafond) -> %1").arg(denseCount));

    const QString para = QStringLiteral("Le processeur exécute chaque instruction du programme en lisant la mémoire cache. ");
    QStringList paragraphs;
    for (int i = 0; i < 10; ++i) paragraphs << para + para;
    const Result rep = planAuto(paragraphs.join(QStringLiteral("\n\n")), entries, gate);
    // Répétition progressive : le k-ième emploi exige score/k >= seuil, donc k <= score du premier emploi / seuil.
    const double minScore = kThresholdRatio * std::log(entries.size() + 1.0);
    std::map<QString, int> uses;
    std::map<QString, double> firstScore;
    for (const Placement &p : rep.placements) {
        uses[p.id] += 1;
        if (!firstScore.count(p.id)) firstScore[p.id] = p.score;
    }
    bool progressive = true;
    for (const auto &u : uses)
        if (u.second > std::floor(firstScore[u.first] / minScore + 1e-9)) progressive = false;
    check(rep.placements.size() == 10 && progressive,
          QStringLiteral("répétition progressive : 10 paragraphes identiques, chaque emploi répété est justifié par son score (%1)").arg(int(uses.size())));

    const int banal = int(planAuto(QStringLiteral("Plus de temps, ne pas attendre, non. Une histoire longue sans fin, sous le ciel."),
                                   entries, gate).placements.size());
    check(banal == 0, QStringLiteral("mots banals : aucun déclenchement seul (%1)").arg(banal));

    const int ipOnly = int(planAuto(QStringLiteral("Le réseau local et l’adresse IP sont deux notions du projet."), entries, gate).placements.size());
    check(ipOnly == 0, QStringLiteral("non-régression : « ip » seul ne déclenche pas (%1)").arg(ipOnly));
    const int cellOnly = int(planAuto(QStringLiteral("Les mâles, gros et lourds, sortent de leurs vastes cellules, parcourent les rayons."),
                                      entries, gate).placements.size());
    check(cellOnly == 0, QStringLiteral("non-régression : « cellules » seul ne déclenche pas (%1)").arg(cellOnly));
    const Result cell = planAuto(QStringLiteral("Le réseau cellulaire découpe la zone en cellules reliées à une station de base."), entries, gate);
    check(cell.placements.size() == 1 && cell.placements[0].id == QStringLiteral("net-040-reseau-cellulaire-et-cellules"),
          QStringLiteral("témoin : « réseau cellulaire » et « cellules » ensemble déclenchent net-040"));
    const Result unit = planAuto(QStringLiteral("Un test unitaire vérifie les calculs avant la livraison du logiciel."), entries, gate);
    check(unit.placements.size() == 1 && unit.placements[0].id == QStringLiteral("info-073-tests-unitaires"),
          QStringLiteral("témoin : déclencheur de plusieurs mots entendu en entier déclenche info-073"));

    // Déterminisme, diagnostic cohérent avec les placements, contexte récit imposé : aucun hologramme.
    int mismatch = 0, recitCount = 0;
    QElapsedTimer timer;
    timer.start();
    for (const QJsonValue &cv : corpus) {
        const QString texte = cv.toObject().value(QStringLiteral("texte")).toString();
        const Result first = plan(texte, entries, gate, kContextAuto);
        const Result second = plan(texte, entries, gate, kContextAuto);
        if (!sameRun(first, second)) mismatch++;
        int kept = 0;
        for (const auto &b : first.detail)
            for (const Pick &k : b->picks)
                if (k.status == QStringLiteral("retenu")) kept++;
        if (kept != int(first.placements.size())) mismatch++;
        recitCount += int(plan(texte, entries, gate, kContextRecit).placements.size());
    }
    check(mismatch == 0, QStringLiteral("déterminisme et diagnostic cohérent avec les placements (écarts %1)").arg(mismatch));
    check(recitCount == 0, QStringLiteral("contexte récit imposé : aucun hologramme (%1)").arg(recitCount));
    std::printf("temps de planification des %d textes (indicatif) : %lld ms\n", int(corpus.size()), static_cast<long long>(timer.elapsed()));

    // Décisions manuelles (même scénario que export_attendu.py) : bloquer retire la fenêtre, forcer la pose.
    const QString demo = QStringLiteral(
        "Le processeur exécute les instructions une à une. Son horloge à quartz bat à une fréquence de plusieurs gigahertz, "
        "et chaque battement synchronise les étapes du calcul. L’unité arithmétique et logique effectue les additions, "
        "les comparaisons et les opérations booléennes sur des registres de 64 bits.");
    const Result base = planAuto(demo, entries, gate);
    check(base.placements.size() == 2 && base.placements[0].id == QStringLiteral("cpu-072-frequency-ghz"),
          QStringLiteral("décisions : sans décision, la première fenêtre est cpu-072 (%1)").arg(int(base.placements.size())));
    const QString firstWindow = demo.mid(base.placements[0].from, base.placements[0].to - base.placements[0].from);
    const Result blocked = planAuto(demo, entries, gate, {Decision{kActionBlock, firstWindow, QString()}});
    bool overlapBlocked = false;
    for (const Placement &p : blocked.placements)
        if (p.from < base.placements[0].to && base.placements[0].from < p.to) overlapBlocked = true;
    check(!overlapBlocked && blocked.placements.size() == 1 && blocked.placements[0].id == QStringLiteral("cpu-071-quartz-clock-pll"),
          QStringLiteral("décisions : bloquer retire la fenêtre et libère le voisin cpu-071 (%1)").arg(int(blocked.placements.size())));
    const int at = int(demo.indexOf(QStringLiteral("Son horloge")));
    const QString forcedWindow = demo.mid(at, demo.indexOf(QStringLiteral("calcul.")) + 7 - at);
    const Result forced = planAuto(demo, entries, gate,
                                   {Decision{kActionForce, forcedWindow, QStringLiteral("cpu-071-quartz-clock-pll")}});
    bool manualKept = false;
    for (const Placement &p : forced.placements)
        if (p.manual && p.id == QStringLiteral("cpu-071-quartz-clock-pll")) manualKept = true;
    check(manualKept && forced.placements.size() == 1 && forced.placements[0].from == at,
          QStringLiteral("décisions : forcer pose cpu-071 à sa fenêtre, marquée manuelle (%1)").arg(int(forced.placements.size())));

    // Forçage manuel sur les six passages : candidat faible, priorité sur les blocages, persistance, diagnostic.
    const QString six = readText(fx + "/preplanificateur/six-passages.txt");
    const Result sixBase = planAuto(six, entries, gate);
    const Pick *weakPick = nullptr;
    for (const auto &blk : sixBase.detail)
        for (const Pick &k : blk->picks)
            if (weakPick == nullptr && k.status == QStringLiteral("faible")) weakPick = &k;
    check(weakPick != nullptr, QStringLiteral("forçage : le texte de test contient un candidat faible"));
    if (weakPick != nullptr) {
        const Pick wp = *weakPick;
        const std::vector<Decision> forcedList = {Decision{kActionForce, six.mid(wp.from, wp.to - wp.from), wp.id}};
        const Result forcedWeak = planAuto(six, entries, gate, forcedList);
        check(placedManual(forcedWeak, wp.id, wp.from), QStringLiteral("forçage d’un candidat faible : posé et marqué manuel"));
        // Persistance : enregistrement JSON, relecture, nouveau calcul.
        const QJsonArray saved = QJsonDocument::fromJson(QJsonDocument(decisionsToJson(forcedList)).toJson()).array();
        const std::vector<Decision> reloaded = decisionsFromJson(saved);
        const Result again = planAuto(six, entries, gate, reloaded);
        check(sameRun(forcedWeak, again) && placedManual(again, wp.id, wp.from),
              QStringLiteral("persistance : décision relue et nouveau calcul donnent le même plan forcé"));
        check(decisionsKey(reloaded) == decisionsKey(forcedList),
              QStringLiteral("persistance : la clé de session est la même après relecture"));
        check(decisionsKey({}) != decisionsKey(forcedList),
              QStringLiteral("session : retirer la décision change la clé (lecture relancée)"));
        bool shownManual = false;
        for (const auto &blk : again.detail)
            for (const Pick &k : blk->picks)
                if (k.status == QStringLiteral("manuel") && k.from == wp.from) shownManual = true;
        check(shownManual, QStringLiteral("diagnostic : l’hologramme forcé apparaît « manuel » après actualisation"));
    }

    // Priorité du forçage : un écarté qui chevauche un retenu bloqué est posé ; le bloqué ne l’est pas.
    int pairs = 0, pairsOk = 0;
    for (const Placement &pB : sixBase.placements)
        for (const auto &blk : sixBase.detail)
            for (const Pick &pK : blk->picks) {
                if (pK.status != QStringLiteral("chevauchement") || !(pK.from < pB.to && pB.from < pK.to)) continue;
                pairs++;
                const std::vector<Decision> ds = {
                    Decision{kActionBlock, six.mid(pB.from, pB.to - pB.from), QString()},
                    Decision{kActionForce, six.mid(pK.from, pK.to - pK.from), pK.id}};
                const Result r = planAuto(six, entries, gate, ds);
                bool autoInside = false;
                for (const Placement &p : r.placements)
                    if (!p.manual && p.from < pB.to && pB.from < p.to) autoInside = true;
                if (placedManual(r, pK.id, pK.from) && !autoInside) pairsOk++;
            }
    check(pairs > 0 && pairsOk == pairs, QStringLiteral("priorité : forçage sur fenêtre bloquée posé, bloqué écarté (%1/%2)").arg(pairsOk).arg(pairs));

    // Deux forçages qui se chevauchent : le plus récent gagne, l’ancien devient « conflit ».
    int swaps = 0, swapsOk = 0;
    for (const Placement &pB : sixBase.placements)
        for (const auto &blk : sixBase.detail)
            for (const Pick &pK : blk->picks) {
                if (pK.status != QStringLiteral("chevauchement") || !(pK.from < pB.to && pB.from < pK.to)) continue;
                swaps++;
                const std::vector<Decision> ds = {
                    Decision{kActionForce, six.mid(pK.from, pK.to - pK.from), pK.id},
                    Decision{kActionForce, six.mid(pB.from, pB.to - pB.from), pB.id}};
                const Result r = planAuto(six, entries, gate, ds);
                bool oldConflict = false;
                for (const auto &b2 : r.detail)
                    for (const Pick &k : b2->picks)
                        if (k.status == QStringLiteral("conflit") && k.from == pK.from && k.to == pK.to) oldConflict = true;
                bool oldPlaced = false;
                for (const Placement &p : r.placements)
                    if (p.from == pK.from && p.to == pK.to && p.id == pK.id) oldPlaced = true;
                if (placedManual(r, pB.id, pB.from) && oldConflict && !oldPlaced) swapsOk++;
            }
    check(swaps > 0 && swapsOk == swaps, QStringLiteral("priorité : le forçage le plus récent remplace l’ancien, qui devient « conflit » (%1/%2)").arg(swapsOk).arg(swaps));

    // Relecture d’un enregistrement : entrées invalides ignorées, une décision par texte (la dernière gagne).
    const QJsonArray raw = QJsonDocument::fromJson(QByteArrayLiteral(
        "[{\"action\":\"forcer\",\"texte\":\"abc def\",\"id\":\"x\"},{\"action\":\"inconnue\",\"texte\":\"a\"},"
        "{\"action\":\"bloquer\",\"texte\":\"\"},{\"action\":\"bloquer\",\"texte\":\"abc def\"}]")).array();
    const std::vector<Decision> clean = decisionsFromJson(raw);
    check(clean.size() == 1 && clean[0].action == kActionBlock && clean[0].text == QStringLiteral("abc def"),
          QStringLiteral("relecture : entrées invalides ignorées, la dernière décision d’un texte l’emporte"));

    {
        QTemporaryDir tmp;
        check(tmp.isValid(), QStringLiteral("zip : dossier temporaire"));
        zipChecks(tmp.path());
        catalogueChecks(tmp.path());
        emotionChecks(tmp.path());
    }
    showChecks();

    std::printf("%d OK, %d ECHEC\n", passed, failures);
    return failures > 0 ? 1 : 0;
}
