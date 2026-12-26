#include "hd_voices.hpp"
#include "kokoro.hpp"
#include "model.hpp"
#include "model_download.hpp"
#include "siwis.hpp"

#include <QCoreApplication>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QJsonArray>
#include <QJsonDocument>
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QNetworkRequest>
#include <QRegularExpression>
#include <QStandardPaths>
#include <QUrl>

#include <stdexcept>

namespace lectura {
namespace {
constexpr qint64 minModelBytes = 1024 * 1024, maxModelBytes = 150LL * 1024 * 1024;
constexpr qint64 maxIndexBytes = 350000, maxConfigBytes = 700000;
}

const QVector<HdVoice> &hdVoices() {
    static const QVector<HdVoice> voices = {
        {QStringLiteral("siwis"), QStringLiteral("Siwis · F · douce"), QStringLiteral("siwis"), -1},
        {QStringLiteral("tom"), QStringLiteral("Tom · M · grave"), QStringLiteral("tom"), -1},
        {QStringLiteral("kokoro-siwis"), QStringLiteral("Siwis · F · Kokoro"), QStringLiteral("kokoro"), -1},
        {QStringLiteral("upmc"), QStringLiteral("UPMC · F · posée"), QStringLiteral("upmc"), -1},
        {QStringLiteral("mls_f1"), QStringLiteral("MLS 1 · F · claire"), QStringLiteral("mls"), 0},
        {QStringLiteral("mls_f2"), QStringLiteral("MLS 2 · F · chaleureuse"), QStringLiteral("mls"), 1},
        {QStringLiteral("mls_f3"), QStringLiteral("MLS 3 · F · neutre"), QStringLiteral("mls"), 2},
        {QStringLiteral("mls_m1"), QStringLiteral("MLS 4 · M · clair"), QStringLiteral("mls"), 3},
        {QStringLiteral("mls_m2"), QStringLiteral("MLS 5 · M · jeune"), QStringLiteral("mls"), 4},
        {QStringLiteral("mls_m3"), QStringLiteral("MLS 6 · M · chaleureux"), QStringLiteral("mls"), 5},
    };
    return voices;
}

const HdVoice *hdVoiceById(const QString &id) {
    for (const auto &voice : hdVoices()) if (voice.id == id) return &voice;
    return nullptr;
}

bool hdVoiceIsKokoro(const HdVoice &voice) { return voice.model == QStringLiteral("kokoro"); }

QString hdBaseUrl() {
    const auto test = qEnvironmentVariable("LECTURA_TEST_HD_BASE");
    return test.isEmpty() ? QStringLiteral("https://initdv.github.io/Lectura/models/") : test;
}

QString hdVoiceDirectory() {
    return QDir(QStandardPaths::writableLocation(QStandardPaths::AppLocalDataLocation)).filePath(QStringLiteral("voices"));
}
QString hdModelFile(const QString &model) { return QDir(hdVoiceDirectory()).filePath(model + QStringLiteral(".onnx")); }
QString hdConfigFile(const QString &model) { return QDir(hdVoiceDirectory()).filePath(model + QStringLiteral(".onnx.json")); }

QVector<HdIndexEntry> parseHdIndex(const QByteArray &json) {
    const auto list = QJsonDocument::fromJson(json).object().value(QStringLiteral("voix")).toArray();
    if (list.isEmpty()) throw std::runtime_error("Catalogue Lectura HD vide ou illisible.");
    static const QRegularExpression sha(QStringLiteral("^[0-9a-fA-F]{64}$"));
    QVector<HdIndexEntry> out;
    for (const auto &value : list) {
        const auto entry = value.toObject();
        const HdVoice *voice = hdVoiceById(entry.value(QStringLiteral("id")).toString());
        if (!voice) continue;  // seules les voix de la liste locale sont installées
        const auto parts = entry.value(QStringLiteral("parts")).toArray();
        if (parts.size() != 1) throw std::runtime_error(QStringLiteral("Le catalogue Lectura HD a changé pour « %1 ».").arg(voice->name).toStdString());
        const auto part = parts.at(0).toObject();
        const auto file = voice->model + QStringLiteral(".onnx");
        if (part.value(QStringLiteral("fichier")).toString() != file || entry.value(QStringLiteral("config")).toString() != voice->model + QStringLiteral(".onnx.json"))
            throw std::runtime_error(QStringLiteral("Le catalogue Lectura HD a changé pour « %1 ».").arg(voice->name).toStdString());
        const auto bytes = qint64(part.value(QStringLiteral("taille")).toDouble());
        if (bytes < minModelBytes || bytes > maxModelBytes) throw std::runtime_error("Taille du modèle Lectura HD invalide.");
        const auto hash = part.value(QStringLiteral("sha256")).toString();
        if (!sha.match(hash).hasMatch()) throw std::runtime_error(QStringLiteral("Empreinte SHA-256 absente du catalogue pour « %1 ».").arg(voice->name).toStdString());
        out.append({voice->id, {file, bytes, QByteArray::fromHex(hash.toLatin1())}});
    }
    if (out.isEmpty()) throw std::runtime_error("Aucune voix Lectura HD dans le catalogue.");
    return out;
}

QJsonObject readHdConfig(const QByteArray &json) {
    const auto object = QJsonDocument::fromJson(json).object();
    if (!object.value(QStringLiteral("phoneme_id_map")).isObject() || !object.value(QStringLiteral("inference")).isObject()
        || object.value(QStringLiteral("audio")).toObject().value(QStringLiteral("sample_rate")).toInt() <= 0)
        throw std::runtime_error("Configuration Piper invalide.");
    return object;
}

QJsonObject readHdConfigFile(const QString &model) {
    const auto bytes = readFile(hdConfigFile(model), maxConfigBytes);
    return readHdConfig(bytes);
}

bool hdVoiceInstalled(const HdVoice &voice) {
    if (voice.model == QStringLiteral("siwis")) return siwisInstalled();
    if (hdVoiceIsKokoro(voice)) return kokoroInstalled();
    const QFileInfo model(hdModelFile(voice.model));
    if (!model.isFile() || model.size() < minModelBytes) return false;
    try { readHdConfigFile(voice.model); } catch (const std::exception &) { return false; }
    return true;
}

int hdSampleRate(const HdVoice &voice) {
    if (voice.model == QStringLiteral("siwis")) return siwisRate;
    if (hdVoiceIsKokoro(voice)) return kokoroRate;
    try { return readHdConfigFile(voice.model).value(QStringLiteral("audio")).toObject().value(QStringLiteral("sample_rate")).toInt(siwisRate); }
    catch (const std::exception &) { return siwisRate; }
}

HdVoiceDownload::HdVoiceDownload(HdVoice value, QObject *parent)
    : QObject(parent), voice(std::move(value)), network(new QNetworkAccessManager(this)) {}

HdVoiceDownload::~HdVoiceDownload() = default;

void HdVoiceDownload::start() {
    if (active) return;
    active = true;
    if (hdVoiceIsKokoro(voice)) { startKokoro(); return; }
    fetch(QStringLiteral("index.json"), maxIndexBytes, &HdVoiceDownload::readIndex);
}

void HdVoiceDownload::startKokoro() {
    kokoro = KokoroDownload::official(this);
    connect(kokoro, &KokoroDownload::progress, this, &HdVoiceDownload::progress);
    connect(kokoro, &KokoroDownload::finished, this, [this](bool ok, const QString &message) {
        kokoro->deleteLater();
        kokoro = nullptr;
        settle(ok, message);
    });
    kokoro->start();
}

void HdVoiceDownload::cancel() {
    if (kokoro) { kokoro->cancel(); return; }
    if (download) { download->cancel(); return; }  // ModelDownload garde le partiel et signale la fin
    if (reply) reply->abort();                     // la fin est signalée par fetch
}

void HdVoiceDownload::fetch(const QString &name, qint64 maximum, void (HdVoiceDownload::*next)(const QByteArray &)) {
    QNetworkRequest request(QUrl(hdBaseUrl() + name));
    request.setAttribute(QNetworkRequest::RedirectPolicyAttribute, QNetworkRequest::NoLessSafeRedirectPolicy);
    reply = network->get(request);
    connect(reply, &QNetworkReply::finished, this, [this, maximum, next] {
        const auto current = reply;
        reply = nullptr;
        current->deleteLater();
        if (current->error() != QNetworkReply::NoError) {
            settle(false, current->error() == QNetworkReply::OperationCanceledError
                ? QStringLiteral("Téléchargement interrompu. Reprends plus tard.")
                : QStringLiteral("Catalogue Lectura HD injoignable : %1").arg(current->errorString()));
            return;
        }
        const auto data = current->readAll();
        if (data.size() > maximum) { settle(false, QStringLiteral("Réponse Lectura HD trop volumineuse.")); return; }
        (this->*next)(data);
    });
}

void HdVoiceDownload::readIndex(const QByteArray &data) {
    try {
        const auto entries = parseHdIndex(data);
        bool found = false;
        for (const auto &entry : entries) {
            if (entry.id != voice.id) continue;
            file = entry.model;
            found = true;
        }
        if (!found) { settle(false, QStringLiteral("« %1 » n’est pas dans le catalogue Lectura HD.").arg(voice.name)); return; }
    } catch (const std::exception &error) {
        settle(false, QString::fromUtf8(error.what()));
        return;
    }
    fetch(voice.model + QStringLiteral(".onnx.json"), maxConfigBytes, &HdVoiceDownload::readConfig);
}

void HdVoiceDownload::readConfig(const QByteArray &data) {
    try { readHdConfig(data); } catch (const std::exception &error) { settle(false, QString::fromUtf8(error.what())); return; }
    QDir().mkpath(hdVoiceDirectory());
    const auto config = hdConfigFile(voice.model);
    QFile temp(config + QStringLiteral(".part"));
    if (!temp.open(QIODevice::WriteOnly | QIODevice::Truncate) || temp.write(data) != data.size()) {
        settle(false, QStringLiteral("Impossible d’écrire la configuration de « %1 ».").arg(voice.name));
        return;
    }
    temp.close();
    QFile::remove(config);
    if (!temp.rename(config)) { settle(false, QStringLiteral("Impossible de ranger la configuration de « %1 ».").arg(voice.name)); return; }
    const auto modelFile = hdModelFile(voice.model);
    download = new ModelDownload(hdBaseUrl() + file.name, modelFile + QStringLiteral(".part"), modelFile, file.bytes, file.sha256, this);
    connect(download, &ModelDownload::progress, this, &HdVoiceDownload::progress);
    connect(download, &ModelDownload::finished, this, [this](bool ok, const QString &message) {
        download->deleteLater();
        download = nullptr;
        settle(ok, ok ? QString() : message);
    });
    download->start();
}

void HdVoiceDownload::settle(bool ok, const QString &message) {
    active = false;
    Q_EMIT finished(ok, message);
}
}
