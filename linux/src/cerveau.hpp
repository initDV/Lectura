#pragma once

// Cerveau de Lectura (PC) : conseil optionnel sur les hologrammes, éteint par défaut.
// Adaptateur côté Lectura, pur calcul sans widget. Il ne modifie jamais le placement du planificateur :
// seul le panneau HOLO affiche sa phrase. Contrat : docs/INTERFACE-LECTURA.md du dépôt Cerveau-de-lectura
// (proposition, PR #1 non fusionnée). Le moteur E5 n’est pas intégré : sans lui, la réponse est une abstention.

#include <QByteArray>
#include <QString>

#include <functional>
#include <optional>
#include <vector>

namespace lectura::cerveau {

/** Réglage QSettings, éteint par défaut (comme modeAtlas). */
inline constexpr const char *kSettingEnabled = "cerveauActif";
/** Journal local (hors Git) : réglage QSettings, éteint par défaut. */
inline constexpr const char *kSettingJournal = "cerveauJournal";
/** Chemins locaux des poids E5 et du tokenizer (jamais dans Git). Absents : le Cerveau s’abstient. */
inline constexpr const char *kEnvModelPath = "CERVEAU_E5_MODEL_PATH";
inline constexpr const char *kEnvTokenizerPath = "CERVEAU_E5_TOKENIZER_PATH";
inline constexpr const char *kContractVersion = "1";
inline constexpr int kMaxProposals = 3;

/** Une fiche Atlas proposée par la recherche (jamais une décision). */
struct Proposal {
    QString cardId, title;
    double score = 0;
};

/** Réponse du Cerveau après contrôle par Lectura. Par défaut : abstention « à vérifier ». */
struct Advice {
    QString status = QStringLiteral("à vérifier");   // ready, rebuilt ou à vérifier
    QString triage = QStringLiteral("à vérifier");   // NON, BACKLOG_CATALOGUE ou à vérifier
    QString reasonCode;                               // motif stable ; vide si le triage est explicite
    QString atlasSha256;
    QString modelSha256, tokenizerVersion, indexStatus;  // versions réellement utilisées (vides si abstention)
    std::vector<Proposal> proposals;                  // au plus 3, seulement si l’index est valide
    QString line;                                     // phrase affichée dans le panneau HOLO
};

/** Appel au moteur : renvoie la réponse JSON brute (contrat v1), ou lève une exception. */
using Backend = std::function<QByteArray(const QString &text, const QString &context, const QString &atlasSha)>;

bool enabledSetting();
void setEnabled(bool on);
bool journalEnabled();
void setJournalEnabled(bool on);
/** Fichier JSON Lines du journal, dans le dossier de données de l’utilisateur (jamais dans le dépôt). */
QString journalPath();
/** Ajoute une ligne au journal (phrase, contexte, versions, top-3, décision). Sans effet si le journal est éteint. */
void appendJournal(const QString &text, const QString &context, const QString &atlasSha, const Advice &advice);

/** Texte d’abstention pour un motif stable, en français. */
QString reasonText(const QString &reasonCode);

/** Réponse d’abstention « à vérifier ». */
Advice abstain(const QString &reasonCode);

/**
 * Lit une réponse JSON du Cerveau et applique les garde-fous de Lectura :
 * version de contrat, statuts connus, empreinte Atlas courante pour BACKLOG, contexte technique pour BACKLOG,
 * motif explicite pour NON. Toute anomalie donne une abstention. Ne lève jamais.
 */
Advice parse(const QByteArray &json, const QString &context, const QString &atlasSha);

/**
 * Point d’appel unique. Renvoie rien si le réglage est éteint : le moteur n’est alors jamais appelé.
 * Sans backend, le moteur n’est pas branché : abstention avec le motif exact (poids, tokenizer ou index absent).
 */
std::optional<Advice> consult(bool enabled, const QString &text, const QString &context, const QString &atlasSha,
                              const Backend &backend = nullptr);

}  // namespace lectura::cerveau
