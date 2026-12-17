#pragma once

// Pré-planificateur des hologrammes (PC). Port C++ de HoloPreplanner.java et HoloTriggers.java (Android) :
// pur calcul, sans widget. Référence des règles : tools/preplanificateur/ref.py, données de contrôle :
// tests/fixtures/preplanificateur et tests/fixtures/holo.

#include <QJsonArray>
#include <QJsonObject>
#include <QString>
#include <QStringList>

#include <functional>
#include <memory>
#include <set>
#include <vector>

namespace lectura::holo {

/** Un hologramme installé : identifiant, titre et déclencheurs (mots normalisés, sans mots vides). */
struct TriggerEntry {
    QString id, title;
    std::set<QString> terms;
    /** Un ensemble de mots par déclencheur, sans doublon. */
    std::vector<std::set<QString>> phrases;
};

/** Un hologramme placé : identifiant, titre, intervalle de caractères et score. */
struct Placement {
    QString id, title;
    int from = 0, to = 0;
    double score = 0;
    /** Vrai si la décision manuelle a fixé cet hologramme (« forcer »). */
    bool manual = false;
};

/** Une décision du planificateur sur une fenêtre : retenu, manuel, repetition, chevauchement, bloque, faible, conflit. */
struct Pick {
    int from = 0, to = 0;
    QString id, title;
    double score = 0;
    QString status;
};

/** Un passage (paragraphe) et ce que le planificateur y a vu. */
struct Block {
    int from = 0, to = 0;
    /** narratif ou expositif, suffixé par -contexte si le contexte est imposé. */
    QString kind;
    int emotional = 0, candidates = 0;
    std::vector<Pick> picks;
};

/** Décision manuelle : « bloquer » ou « forcer », texte exact de la fenêtre, identifiant (forcer). */
struct Decision {
    QString action, text, id;
};

struct Result {
    std::vector<Placement> placements;
    std::vector<std::shared_ptr<Block>> detail;
    int blocks = 0, narrativeBlocks = 0, emotionalSentences = 0, candidates = 0, droppedByRepeat = 0;
};

/** Détecteur émotionnel : vrai si la phrase est un passage émotionnel (règle « deux »). */
using Gate = std::function<bool(const QString &sentence)>;

inline constexpr int kMinShowMs = 2500;
inline constexpr int kGapMs = 3000;
inline constexpr double kCharsPerSecond = 14.0;
inline constexpr double kThresholdRatio = 0.55;
inline constexpr double kNearRatio = 0.8;
inline constexpr int kMaxDecisions = 200, kMaxWindow = 2000, kMaxId = 120;

inline const char *kContextAuto = "auto";
inline const char *kContextTechnique = "technique";
inline const char *kContextRecit = "recit";
inline const char *kActionBlock = "bloquer";
inline const char *kActionForce = "forcer";

/** Mots normalisés d’un texte : sans accents, en minuscules, séparés par tout ce qui n’est pas a-z ou 0-9. */
QStringList words(const QString &text);
/** Pluriel français : « algorithmes » devient « algorithme ». */
QString lemma(const QString &word);
/** Poids d’un terme présent dans df hologrammes sur n : ln((n+1)/df). */
double weight(int n, int df);
/** Construit un hologramme à partir de ses déclencheurs (texte libre). */
TriggerEntry makeEntry(const QString &id, const QString &title, const QStringList &triggers);

/** Planifie les hologrammes d’un texte. Déterministe. */
Result plan(const QString &text, const std::vector<TriggerEntry> &installed, const Gate &gate,
            const QString &context = kContextAuto, const std::vector<Decision> &decisions = {});

/** Décisions au format enregistré (tableau JSON) ; relecture : entrées invalides ignorées, la dernière gagne. */
QJsonArray decisionsToJson(const std::vector<Decision> &decisions);
std::vector<Decision> decisionsFromJson(const QJsonArray &array);
/** Empreinte exacte des décisions : toute modification change la clé. */
QString decisionsKey(const std::vector<Decision> &decisions);

/** Détecteur lexical (fichier data/sentiments_fr.json) : règle « deux » et termes forts. */
Gate lexiconGate(const QJsonObject &sentiments);

}  // namespace lectura::holo
