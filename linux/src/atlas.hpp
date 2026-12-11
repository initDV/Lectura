#pragma once

#include <QByteArray>
#include <QStringList>
#include <QVector>
#include <QWidget>

#include <functional>

class QLabel;
class QLineEdit;
class QListWidget;
class QNetworkAccessManager;
class QPushButton;

namespace lectura {

/** Fiche du répertoire Atlas (couche « repertoire » publiée par le build web). */
struct AtlasEntry {
    QString id, name, description, example, search;
    QStringList classification;
};

/** Lot du manifeste : fichier, taille, empreinte et nombre de fiches. */
struct AtlasLot {
    QString file, sha256;
    qint64 bytes = 0;
    int count = 0;
};

// Fonctions pures : vérifiées sans réseau par les contrôles de la CI.
/** Même normalisation que plierRecherche dans src/modules/atlas/format.js. */
QString atlasNormalize(const QString &text);
/** Nom du manifeste lu dans embarque.js du build (« index-<16 hex>.json »), ou vide. */
QString atlasIndexName(const QByteArray &embarque);
/** Vrai si le SHA-256 (hexadécimal, minuscules) des octets correspond. */
bool atlasVerify(const QByteArray &bytes, const QString &sha256Hex);
/** Contrôle le manifeste : nom lié à son empreinte, format, lots et total. */
bool atlasParseIndex(const QByteArray &bytes, const QString &name, QVector<AtlasLot> *lots, int *total, QString *error);
/** Lit un lot « repertoire » : exactement `expected` fiches. */
bool atlasParseDirectory(const QByteArray &bytes, int expected, QVector<AtlasEntry> *out, QString *error);
/** Indices des fiches dont le texte de recherche contient tous les mots de la requête. */
QVector<int> atlasSearch(const QVector<AtlasEntry> &entries, const QString &query, int limit = 60);

/**
 * Répertoire HOLO : téléchargé seulement sur demande de l’utilisateur, depuis les
 * paquets publiés par le site Lectura, puis conservé dans le cache de l’application.
 */
class AtlasPanel final : public QWidget {
    Q_OBJECT
public:
    explicit AtlasPanel(QWidget *parent = nullptr);

private:
    void loadCached();
    void download();
    void fetch(const QString &path, const std::function<void(QByteArray, QString)> &done);
    void takeLot(int index);
    void lotDone(int index, const QByteArray &bytes);
    void fail(const QString &message);
    void present(QVector<AtlasEntry> all);
    void refresh();
    void showEntry(int row);
    QString cacheDir() const;
    bool readCache(const QString &file, QByteArray *bytes) const;
    void writeCache(const QString &file, const QByteArray &bytes) const;

    QNetworkAccessManager *network = nullptr;
    QPushButton *fetchButton = nullptr;
    QLabel *status = nullptr, *detail = nullptr;
    QLineEdit *query = nullptr;
    QListWidget *results = nullptr;
    QVector<AtlasEntry> entries;
    QVector<int> hits;

    // État du téléchargement en cours.
    QVector<AtlasLot> lots;
    QVector<QVector<AtlasEntry>> parts;
    int nextLot = 0, finishedLots = 0, running = 0;
    bool busy = false;
};

}
