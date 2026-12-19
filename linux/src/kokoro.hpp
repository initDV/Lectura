#pragma once

#include <QByteArray>
#include <QJsonObject>
#include <QMap>
#include <QObject>
#include <QString>
#include <QVector>
#include <atomic>
#include <memory>

class QNetworkAccessManager;

namespace lectura {
class ModelDownload;

/**
 * Voix Kokoro v1.0 INT8 (« Siwis · F · Kokoro »), voix 30 (ff_siwis) : même voix et même moteur de texte
 * qu’Android. Le modèle tourne dans ONNX Runtime (même bibliothèque que Siwis) ; les phonèmes viennent du
 * même texte, avec le profil Kokoro (ɲ conservé). Taux de sortie : 24 kHz.
 */
constexpr int kokoroSid = 30, kokoroRate = 24000, kokoroRows = 510, kokoroStyleDim = 256, kokoroSpeakers = 54;
constexpr int kokoroMaxTokens = 510;

/** Archive officielle (k2-fsa/sherpa-onnx), la même que sur Android. */
QString kokoroArchiveUrl();
qint64 kokoroArchiveBytes();
QByteArray kokoroArchiveSha256();  // 32 octets bruts
/** Dossier de la voix : AppLocalData/voices/kokoro. */
QString kokoroDirectory();

struct KokoroFile {
    QString name;
    qint64 bytes = 0;
};
/** Fichiers gardés de l’archive (comme sur Android) : modèle, voix, symboles, licence, notes. */
const QVector<KokoroFile> &kokoroFiles();
/** Tous les fichiers gardés présents et de la bonne taille. */
bool kokoroInstalled();

/** tokens.txt : une ligne « symbole id ». Une ligne « ␠ id » désigne l’espace. Lève std::runtime_error. */
QMap<QString, int> parseKokoroTokens(const QByteArray &text);
/** Ligne de style (256 flottants) : voix sid, longueur de la séquence avec pads (bornée à 509). Lève std::runtime_error. */
QVector<float> kokoroStyle(const QByteArray &voices, int sid, int tokens);

/**
 * Extrait les fichiers attendus d’une archive tar.bz2 (dossier racine « kokoro-int8-multi-lang-v1_0/ »).
 * Chaque fichier est écrit à côté de sa destination puis renommé seulement si toutes les tailles
 * correspondent. Rien n’est laissé si une vérification échoue.
 */
bool extractKokoroArchive(const QString &archive, const QString &directory, const QVector<KokoroFile> &expected, QString *error);

/**
 * Téléchargement de l’archive Kokoro : progression, reprise, SHA-256 (ModelDownload), extraction dans un fil
 * séparé, suppression de l’archive ensuite. Rien n’est rangé avant la vérification.
 */
class KokoroDownload final : public QObject {
    Q_OBJECT
public:
    KokoroDownload(QString url, qint64 bytes, QByteArray sha256, QVector<KokoroFile> files, QString directory,
                   QObject *parent = nullptr);
    ~KokoroDownload() override;
    /** Avec les valeurs officielles. */
    static KokoroDownload *official(QObject *parent = nullptr);
    void start();
    void cancel();
    bool running() const { return active; }

Q_SIGNALS:
    void progress(qint64 received, qint64 total);
    void finished(bool ok, const QString &message);

private:
    void settle(bool ok, const QString &message);

    QString url, directory, archive;
    qint64 bytes = 0;
    QByteArray sha256;
    QVector<KokoroFile> files;
    ModelDownload *download = nullptr;
    bool active = false;
};

/** Moteur Kokoro : modèle et voix chargés une fois ; une synthèse par phrase. */
class KokoroVoice {
public:
    /** directory : dossier où sont l’archive extraite (modèle, voix, symboles). assets : moteur ONNX et script. */
    KokoroVoice(const QString &assets, const QString &directory);
    ~KokoroVoice();
    KokoroVoice(const KokoroVoice &) = delete;
    KokoroVoice &operator=(const KokoroVoice &) = delete;
    /** Échantillons mono à 24 kHz. Phrase vide : rien. Une phrase trop longue (plus de 510 symboles avec pads) est coupée sur un espace et recollée. */
    QVector<float> synthesize(const QString &text, double speed, const std::atomic_bool *cancel = nullptr);

private:
    struct Impl;
    std::unique_ptr<Impl> impl;
};
}
