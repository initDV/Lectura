#pragma once

// Client du serveur local du Cerveau (PC) : POST http://127.0.0.1:<port>/api/analyze, asynchrone.
// Actif seulement si l’interrupteur « Cerveau » est allumé. Le serveur ne reçoit que du loopback :
// l’hôte est fixé en dur (127.0.0.1), sans proxy. Réponse et erreurs deviennent des abstentions à motif.
// Contrat de la réponse : src/cerveau/serveur.py (cerveau serveur). Voir D63.

#include "cerveau.hpp"

#include <QNetworkAccessManager>
#include <QObject>
#include <QString>

#include <vector>

class QNetworkReply;

namespace lectura::cerveau {

/** Port du serveur local. Variable CERVEAU_SERVEUR_PORT, sinon réglage cerveauPort, défaut 8765. */
inline constexpr const char *kSettingPort = "cerveauPort";
inline constexpr const char *kEnvPort = "CERVEAU_SERVEUR_PORT";
inline constexpr int kDefaultPort = 8765;

int serverPort();

/** Identifiant d’une demande : texte, contexte, empreinte Atlas et port. Deux demandes égales ne sont envoyées qu’une fois. */
QString requestKey(const QString &text, const QString &context, const QString &atlasSha);

/** Réponse par phrase (une ligne du texte), prête pour le panneau et le journal. */
struct LineAdvice {
    int line = 0;
    QString text;
    Advice advice;
};

/**
 * Lit la réponse de /api/analyze. Une ligne dont l’empreinte Atlas diffère de atlasSha, ou dont l’index n’est
 * pas prêt, n’a aucune proposition. Une réponse illisible ou vide : error renseigné, aucune ligne. Ne lève jamais.
 */
std::vector<LineAdvice> parseAnalysis(const QByteArray &json, const QString &atlasSha, QString *error);

/** Phrase de bilan pour le panneau HOLO (sans prose générée présentée comme preuve). */
QString summarize(const std::vector<LineAdvice> &lines, const QString &reason);

class LocalClient final : public QObject {
    Q_OBJECT
public:
    explicit LocalClient(QObject *parent = nullptr);
    /**
     * Envoie le texte au serveur local. Sans effet (aucune requête) si le Cerveau est éteint.
     * Annule la requête précédente. Renvoie la clé de la requête lancée, ou vide.
     */
    QString analyze(const QString &text, const QString &context, const QString &atlasSha);
    /** Annule la requête en cours, sans signal. */
    void cancel();
    /** Nombre de requêtes réellement envoyées (tests de non-régression). */
    int requestsStarted() const { return started; }
    /** Résultat de la dernière requête terminée. */
    const std::vector<LineAdvice> &lines() const { return result; }

Q_SIGNALS:
    /** Requête terminée : key identifie la demande, reason est vide si des lignes ont été reçues. */
    void finished(const QString &key, const QString &reason);

private:
    QNetworkAccessManager manager;
    QNetworkReply *reply = nullptr;
    QString key;
    std::vector<LineAdvice> result;
    int started = 0;
};

}  // namespace lectura::cerveau
