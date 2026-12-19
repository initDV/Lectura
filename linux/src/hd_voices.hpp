#pragma once

#include <QByteArray>
#include <QJsonObject>
#include <QObject>
#include <QString>
#include <QVector>

class QNetworkAccessManager;
class QNetworkReply;

namespace lectura {
class KokoroDownload;
class ModelDownload;

/** Une voix Lectura HD (Piper, MIT). Même liste et mêmes noms qu’Android (tools/fetch_voice.mjs). */
struct HdVoice {
    QString id, name, model;
    int speaker = -1;  // voix d’un modèle à plusieurs locuteurs (MLS) ; -1 sinon
};
/** Voix Piper dans l’ordre d’Android : Siwis et Tom d’abord. */
const QVector<HdVoice> &hdVoices();
const HdVoice *hdVoiceById(const QString &id);
/** Kokoro (archive officielle, moteur ONNX) : hors du catalogue Piper, téléchargé par KokoroDownload. */
bool hdVoiceIsKokoro(const HdVoice &voice);

/** Adresse du catalogue et des modèles (la même que sur Android). LECTURA_TEST_HD_BASE la remplace pour les tests. */
QString hdBaseUrl();
QString hdVoiceDirectory();
QString hdModelFile(const QString &model);
QString hdConfigFile(const QString &model);

struct HdFile {
    QString name;
    qint64 bytes = 0;
    QByteArray sha256;  // empreinte brute (32 octets)
};
struct HdIndexEntry {
    QString id;
    HdFile model;
};
/** Lit index.json : une entrée par voix connue, vérifiée (nom de fichier, taille 1–150 Mio, SHA-256). Lève std::runtime_error. */
QVector<HdIndexEntry> parseHdIndex(const QByteArray &json);
/** Configuration Piper : phoneme_id_map, audio.sample_rate et inference obligatoires. Lève std::runtime_error. */
QJsonObject readHdConfig(const QByteArray &json);
QJsonObject readHdConfigFile(const QString &model);
/** Modèle et configuration présents (Siwis : la configuration est embarquée, seul le modèle compte). */
bool hdVoiceInstalled(const HdVoice &voice);
/** Taux de sortie de la voix : configuration du modèle, sinon 22050 Hz. */
int hdSampleRate(const HdVoice &voice);

/**
 * Téléchargement d’une voix Lectura HD : catalogue (index.json), configuration, puis modèle avec reprise
 * et vérification SHA-256 (ModelDownload). Rien n’est rangé avant la vérification.
 */
class HdVoiceDownload final : public QObject {
    Q_OBJECT
public:
    explicit HdVoiceDownload(HdVoice voice, QObject *parent = nullptr);
    ~HdVoiceDownload() override;
    void start();
    void cancel();
    bool running() const { return active; }

Q_SIGNALS:
    void progress(qint64 received, qint64 total);
    void finished(bool ok, const QString &message);

private:
    void fetch(const QString &name, qint64 maximum, void (HdVoiceDownload::*next)(const QByteArray &));
    void readIndex(const QByteArray &data);
    void readConfig(const QByteArray &data);
    void settle(bool ok, const QString &message);
    void startKokoro();

    HdVoice voice;
    HdFile file;
    QNetworkAccessManager *network = nullptr;
    QNetworkReply *reply = nullptr;
    ModelDownload *download = nullptr;
    KokoroDownload *kokoro = nullptr;
    bool active = false;
};
}
