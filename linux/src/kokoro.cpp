#include "kokoro.hpp"
#include "model.hpp"
#include "model_download.hpp"
#include "script.hpp"

#include <QCoreApplication>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QFutureWatcher>
#include <QJsonArray>
#include <QJsonDocument>
#include <QLibrary>
#include <QStandardPaths>
#include <QtConcurrentRun>
#include <bzlib.h>
#include <onnxruntime_c_api.h>

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <stdexcept>

namespace lectura {
namespace {
constexpr char kokoroRoot[] = "kokoro-int8-multi-lang-v1_0/";
constexpr qint64 maxArchiveBytes = 210LL * 1024 * 1024;  // contenu tar décompressé, comme Android
constexpr qint64 maxTokensBytes = 64 * 1024;
constexpr qint64 maxVoicesBytes = 64LL * 1024 * 1024;
constexpr qint64 maxModelBytes = 200LL * 1024 * 1024;

QByteArray kokoroSha(const char *hex) { return QByteArray::fromHex(QByteArray(hex)); }

QString runtimeLibrary(const QString &assets) {
    const auto uninstalled = QDir(assets).filePath(QStringLiteral("native/") + QStringLiteral(LECTURA_ORT_NAME));
    if (QFileInfo::exists(uninstalled)) return uninstalled;
    const QDir bin(QCoreApplication::applicationDirPath());
    return bin.absoluteFilePath(QStringLiteral("../") + QStringLiteral(LECTURA_LIBDIR) + QStringLiteral("/lectura/") + QStringLiteral(LECTURA_ORT_NAME));
}

void ensureNotCancelled(const std::atomic_bool *flag) {
    if (flag && flag->load(std::memory_order_relaxed)) fail(QStringLiteral("Synthèse annulée."));
}

// Lit jusqu’à n octets ; -1 si l’archive est illisible. ended passe à vrai à la fin du flux.
qint64 readBzip(BZFILE *bz, char *dst, qint64 n, bool &ended) {
    qint64 total = 0;
    while (total < n && !ended) {
        const int want = int(std::min<qint64>(n - total, 1 << 20));
        int error = BZ_OK;
        const int got = BZ2_bzRead(&error, bz, dst + total, want);
        if (got > 0) total += got;
        if (error == BZ_STREAM_END) { ended = true; break; }
        if (error != BZ_OK) return -1;
        if (got == 0) { ended = true; break; }
    }
    return total;
}

bool skipBzip(BZFILE *bz, qint64 n, bool &ended) {
    char buffer[65536];
    while (n > 0) {
        const auto got = readBzip(bz, buffer, std::min<qint64>(n, sizeof buffer), ended);
        if (got <= 0) return false;
        n -= got;
    }
    return true;
}

template<class T> using Handle = std::unique_ptr<T, void (*)(T *)>;

void checkOrt(const OrtApi *api, OrtStatus *status) {
    const Handle<OrtStatus> owned(status, api->ReleaseStatus);
    if (owned) fail(QStringLiteral("Voix Kokoro : ") + QString::fromUtf8(api->GetErrorMessage(status)).left(350));
}

template<class T, class F> Handle<T> makeOrt(const OrtApi *api, void (*release)(T *), F create) {
    T *value = nullptr;
    const auto status = create(&value);
    Handle<T> owned(value, release);
    checkOrt(api, status);
    return owned;
}
}

QString kokoroArchiveUrl() {
    return QStringLiteral("https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-int8-multi-lang-v1_0.tar.bz2");
}
qint64 kokoroArchiveBytes() { return 132353410; }
QByteArray kokoroArchiveSha256() { return kokoroSha("72c347230107ef8a31098ec4d468a605244beef5f1ed00db97efa13518800653"); }

QString kokoroDirectory() {
    return QDir(QStandardPaths::writableLocation(QStandardPaths::AppLocalDataLocation)).filePath(QStringLiteral("voices/kokoro"));
}

const QVector<KokoroFile> &kokoroFiles() {
    static const QVector<KokoroFile> files = {
        {QStringLiteral("model.int8.onnx"), 114202993},
        {QStringLiteral("voices.bin"), 28200960},
        {QStringLiteral("tokens.txt"), 687},
        {QStringLiteral("LICENSE"), 11358},
        {QStringLiteral("README.md"), 730},
    };
    return files;
}

bool kokoroInstalled() {
    const auto directory = kokoroDirectory();
    for (const auto &file : kokoroFiles()) {
        const QFileInfo info(QDir(directory).filePath(file.name));
        if (!info.isFile() || info.size() != file.bytes) return false;
    }
    return true;
}

QMap<QString, int> parseKokoroTokens(const QByteArray &text) {
    QMap<QString, int> out;
    for (auto raw : text.split('\n')) {
        if (raw.endsWith('\r')) raw.chop(1);
        if (raw.trimmed().isEmpty()) continue;
        const auto line = QString::fromUtf8(raw);
        const int space = line.lastIndexOf(QLatin1Char(' '));
        bool ok = false;
        const int id = space < 0 ? 0 : line.mid(space + 1).toInt(&ok);
        if (!ok || id <= 0) throw std::runtime_error("Symboles Kokoro invalides.");
        const auto symbol = space <= 0 ? QStringLiteral(" ") : line.left(space);
        if (out.contains(symbol)) throw std::runtime_error("Symbole Kokoro répété.");
        out.insert(symbol, id);
    }
    if (out.size() < 10) throw std::runtime_error("Liste de symboles Kokoro vide.");
    return out;
}

QVector<float> kokoroStyle(const QByteArray &voices, int sid, int tokens) {
    const qint64 rowBytes = qint64(kokoroStyleDim) * sizeof(float);
    if (voices.size() != qint64(kokoroSpeakers) * kokoroRows * rowBytes) throw std::runtime_error("voices.bin de Kokoro incompatible.");
    if (sid < 0 || sid >= kokoroSpeakers) throw std::runtime_error("Voix Kokoro inconnue.");
    const int row = std::clamp(tokens, 0, kokoroRows - 1);
    const qint64 offset = (qint64(sid) * kokoroRows + row) * rowBytes;
    QVector<float> style(kokoroStyleDim);
    std::memcpy(style.data(), voices.constData() + offset, size_t(rowBytes));
    return style;
}

bool extractKokoroArchive(const QString &archive, const QString &directory, const QVector<KokoroFile> &expected, QString *error) {
    const auto reject = [&](const QString &message) {
        if (error) *error = message;
        return false;
    };
    QDir().mkpath(directory);
    std::FILE *file = std::fopen(QFile::encodeName(archive).constData(), "rb");
    if (!file) return reject(QStringLiteral("Archive Kokoro illisible."));
    int bzError = BZ_OK;
    BZFILE *bz = BZ2_bzReadOpen(&bzError, file, 0, 0, nullptr, 0);
    if (!bz || bzError != BZ_OK) {
        std::fclose(file);
        return reject(QStringLiteral("Archive Kokoro illisible."));
    }
    struct Guard {
        BZFILE *bz;
        std::FILE *file;
        ~Guard() {
            int error = BZ_OK;
            BZ2_bzReadClose(&error, bz);
            std::fclose(file);
        }
    } guard{bz, file};

    QMap<QString, QString> parts;  // nom court -> fichier partiel
    QMap<QString, qint64> sizes;   // nom court -> taille vérifiée
    QString problem;
    qint64 total = 0;
    bool ended = false;
    char header[512];
    char chunk[65536];
    while (problem.isEmpty()) {
        const auto got = readBzip(bz, header, 512, ended);
        if (got < 0) { problem = QStringLiteral("Archive Kokoro tronquée."); break; }
        if (got == 0) break;  // fin du flux sans bloc de fin : vérifié plus bas
        if (got < 512) { problem = QStringLiteral("Archive Kokoro tronquée."); break; }
        if (header[0] == 0) break;  // deux blocs nuls : fin du tar

        const auto name = QString::fromUtf8(header, int(strnlen(header, 100)));
        qint64 size = 0;
        const auto field = QByteArray(header + 124, int(strnlen(header + 124, 12))).trimmed();  // taille en octal, arrêtée au NUL
        if (!field.isEmpty()) {
            bool ok = false;
            size = field.toLongLong(&ok, 8);
            if (!ok || size < 0) { problem = QStringLiteral("En-tête tar invalide."); break; }
        }
        total += ((size + 511) / 512 + 1) * 512;
        if (total > maxArchiveBytes) { problem = QStringLiteral("Archive Kokoro trop volumineuse."); break; }

        const bool regular = header[156] == '0' || header[156] == 0;
        const auto shortName = name.startsWith(QLatin1String(kokoroRoot)) ? name.mid(int(std::strlen(kokoroRoot))) : QString();
        const KokoroFile *want = nullptr;
        for (const auto &item : expected) if (item.name == shortName) want = &item;

        if (want && regular) {
            if (sizes.contains(shortName)) { problem = QStringLiteral("Entrée Kokoro répétée."); break; }
            if (size != want->bytes) { problem = QStringLiteral("Taille Kokoro inattendue pour %1.").arg(shortName); break; }
            const auto part = QDir(directory).filePath(shortName + QStringLiteral(".part"));
            QFile out(part);
            if (!out.open(QIODevice::WriteOnly | QIODevice::Truncate)) { problem = QStringLiteral("Impossible d’écrire %1.").arg(shortName); break; }
            parts.insert(shortName, part);
            qint64 left = size;
            while (left > 0 && problem.isEmpty()) {
                const auto n = readBzip(bz, chunk, std::min<qint64>(left, sizeof chunk), ended);
                if (n <= 0 || out.write(chunk, n) != n) problem = QStringLiteral("Archive Kokoro tronquée.");
                else left -= n;
            }
            out.close();
            sizes.insert(shortName, size);
        } else if (!skipBzip(bz, size, ended)) {
            problem = QStringLiteral("Archive Kokoro tronquée.");
        }
        const qint64 padding = (512 - size % 512) % 512;
        if (problem.isEmpty() && padding > 0 && !skipBzip(bz, padding, ended)) problem = QStringLiteral("Archive Kokoro tronquée.");
    }
    if (problem.isEmpty()) {
        for (const auto &item : expected) {
            if (sizes.value(item.name, -1) != item.bytes) { problem = QStringLiteral("Archive Kokoro incomplète."); break; }
        }
    }
    if (!problem.isEmpty()) {
        for (const auto &part : parts) QFile::remove(part);
        return reject(problem);
    }
    for (const auto &item : expected) {
        const auto final = QDir(directory).filePath(item.name);
        QFile::remove(final);
        if (!QFile::rename(parts.value(item.name), final)) {
            for (const auto &part : parts) QFile::remove(part);
            return reject(QStringLiteral("Impossible de ranger %1.").arg(item.name));
        }
    }
    return true;
}

KokoroDownload::KokoroDownload(QString url_, qint64 bytes_, QByteArray sha_, QVector<KokoroFile> files_, QString directory_, QObject *parent)
    : QObject(parent), url(std::move(url_)), directory(std::move(directory_)), bytes(bytes_), sha256(std::move(sha_)), files(std::move(files_)) {
    archive = QDir(directory).filePath(QStringLiteral("kokoro-int8-multi-lang-v1_0.tar.bz2"));
}

KokoroDownload::~KokoroDownload() = default;

KokoroDownload *KokoroDownload::official(QObject *parent) {
    return new KokoroDownload(kokoroArchiveUrl(), kokoroArchiveBytes(), kokoroArchiveSha256(), kokoroFiles(), kokoroDirectory(), parent);
}

void KokoroDownload::start() {
    if (active) return;
    active = true;
    QDir().mkpath(directory);
    download = new ModelDownload(url, archive + QStringLiteral(".part"), archive, bytes, sha256, this);
    connect(download, &ModelDownload::progress, this, &KokoroDownload::progress);
    connect(download, &ModelDownload::finished, this, [this](bool ok, const QString &message) {
        download->deleteLater();
        download = nullptr;
        if (!ok) { settle(false, message); return; }
        auto *watcher = new QFutureWatcher<QString>(this);
        connect(watcher, &QFutureWatcher<QString>::finished, this, [this, watcher] {
            const auto error = watcher->result();
            watcher->deleteLater();
            // L’archive a déjà son empreinte vérifiée : en cas d’échec d’extraction, la retélécharger ne sert à rien.
            QFile::remove(archive);
            settle(error.isEmpty(), error);
        });
        const auto source = archive, target = directory;
        const auto wanted = files;
        watcher->setFuture(QtConcurrent::run([source, target, wanted] {
            QString error;
            return extractKokoroArchive(source, target, wanted, &error) ? QString() : error;
        }));
    });
    download->start();
}

void KokoroDownload::cancel() {
    if (download) download->cancel();  // ModelDownload garde le partiel et signale la fin
}

void KokoroDownload::settle(bool ok, const QString &message) {
    active = false;
    Q_EMIT finished(ok, message);
}

struct KokoroVoice::Impl {
    Impl(const QString &assets, const QString &directory)
        : script(QDir(assets).filePath(QStringLiteral("siwis.js")), "LecturaSiwis"), library(runtimeLibrary(assets)) {
        tokens = parseKokoroTokens(readFile(QDir(directory).filePath(QStringLiteral("tokens.txt")), maxTokensBytes));
        for (auto it = tokens.constBegin(); it != tokens.constEnd(); ++it) map.insert(it.key(), it.value());
        voices = readFile(QDir(directory).filePath(QStringLiteral("voices.bin")), maxVoicesBytes);
        if (voices.size() != qint64(kokoroSpeakers) * kokoroRows * kokoroStyleDim * sizeof(float)) fail(QStringLiteral("voices.bin de Kokoro incompatible."));
        const auto model = readFile(QDir(directory).filePath(QStringLiteral("model.int8.onnx")), maxModelBytes);

        library.setLoadHints(QLibrary::ResolveAllSymbolsHint);
        const auto getBase = reinterpret_cast<decltype(&OrtGetApiBase)>(library.resolve("OrtGetApiBase"));
        if (!getBase) fail(QStringLiteral("Le moteur natif de voix est indisponible. Réinstalle le paquet Lectura."));
        api = getBase()->GetApi(ORT_API_VERSION);
        if (!api) fail(QStringLiteral("Version du moteur de voix incompatible."));
        env = makeOrt(api, api->ReleaseEnv, [&](auto out) { return api->CreateEnv(ORT_LOGGING_LEVEL_WARNING, "Lectura", out); });
        const auto options = makeOrt(api, api->ReleaseSessionOptions, [&](auto out) { return api->CreateSessionOptions(out); });
        checkOrt(api, api->SetIntraOpNumThreads(options.get(), 2));
        checkOrt(api, api->SetSessionGraphOptimizationLevel(options.get(), ORT_ENABLE_ALL));
        session = makeOrt(api, api->ReleaseSession, [&](auto out) {
            return api->CreateSessionFromArray(env.get(), model.constData(), model.size(), options.get(), out);
        });
        memory = makeOrt(api, api->ReleaseMemoryInfo, [&](auto out) { return api->CreateCpuMemoryInfo(OrtArenaAllocator, OrtMemTypeDefault, out); });
    }

    Script script;
    QLibrary library;  // détruite après les poignées ORT
    QMap<QString, int> tokens;
    QJsonObject map;
    QByteArray voices;
    const OrtApi *api = nullptr;
    Handle<OrtEnv> env{nullptr, nullptr};
    Handle<OrtSession> session{nullptr, nullptr};
    Handle<OrtMemoryInfo> memory{nullptr, nullptr};

    // Symboles (pads compris) de la phrase, tels que calculés par le G2p JS.
    QJsonArray symbols(const QString &text) {
        const QJsonObject request{{QStringLiteral("text"), text}, {QStringLiteral("map"), map}};
        return QJsonDocument::fromJson(script.call("kokoroIds", QJsonDocument(request).toJson(QJsonDocument::Compact))).array();
    }

    // Une inférence ; la phrase tient dans la fenêtre du modèle (510 symboles avec pads).
    QVector<float> run(const QJsonArray &ids, double speed, const std::atomic_bool *cancel) {
        QVector<int64_t> tokens;
        tokens.reserve(ids.size());
        for (const auto &value : ids) tokens.append(value.toInt());
        const auto count = int64_t(tokens.size());
        const auto style = kokoroStyle(voices, kokoroSid, int(count));
        const int64_t tokenShape[] = {1, count}, styleShape[] = {1, kokoroStyleDim}, speedShape[] = {1};
        float speedValue = float(speed > 0 ? speed : 1.0);

        std::vector<Handle<OrtValue>> owned;
        const auto tensor = [&](void *data, size_t bytes, const int64_t *dims, size_t dimCount, ONNXTensorElementDataType type) {
            owned.push_back(makeOrt(api, api->ReleaseValue, [&](auto out) {
                return api->CreateTensorWithDataAsOrtValue(memory.get(), data, bytes, dims, dimCount, type, out);
            }));
        };
        tensor(tokens.data(), size_t(count) * sizeof(int64_t), tokenShape, 2, ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64);
        tensor(const_cast<float *>(style.constData()), size_t(kokoroStyleDim) * sizeof(float), styleShape, 2, ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT);
        tensor(&speedValue, sizeof(speedValue), speedShape, 1, ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT);
        const char *names[] = {"tokens", "style", "speed"};
        const OrtValue *values[] = {owned[0].get(), owned[1].get(), owned[2].get()};
        const char *outputName = "audio";

        const auto runOptions = makeOrt(api, api->ReleaseRunOptions, [&](auto out) { return api->CreateRunOptions(out); });
        const auto output = makeOrt(api, api->ReleaseValue, [&](auto out) {
            return api->Run(session.get(), runOptions.get(), names, values, 3, &outputName, 1, out);
        });
        ensureNotCancelled(cancel);

        const auto info = makeOrt(api, api->ReleaseTensorTypeAndShapeInfo, [&](auto out) { return api->GetTensorTypeAndShape(output.get(), out); });
        size_t elements = 0;
        ONNXTensorElementDataType type = ONNX_TENSOR_ELEMENT_DATA_TYPE_UNDEFINED;
        checkOrt(api, api->GetTensorShapeElementCount(info.get(), &elements));
        checkOrt(api, api->GetTensorElementType(info.get(), &type));
        if (type != ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT || elements == 0 || elements > size_t(kokoroRate) * 60)
            fail(QStringLiteral("Une phrase dépasse la capacité de la voix Kokoro."));
        void *data = nullptr;
        checkOrt(api, api->GetTensorMutableData(output.get(), &data));
        const auto *samples = static_cast<const float *>(data);
        QVector<float> pcm(static_cast<qsizetype>(elements));
        for (size_t i = 0; i < elements; ++i) {
            if (!std::isfinite(samples[i])) fail(QStringLiteral("La voix Kokoro a produit des échantillons invalides."));
            pcm[static_cast<qsizetype>(i)] = samples[i];
        }
        return pcm;
    }

    // Phrase quelconque : si elle dépasse la fenêtre du modèle, coupe sur l’espace le plus proche du milieu,
    // synthétise les deux moitiés et les joint avec 120 ms de silence.
    QVector<float> speak(const QString &text, double speed, const std::atomic_bool *cancel, int depth = 0) {
        ensureNotCancelled(cancel);
        const auto ids = symbols(text);
        if (ids.size() <= 2) return {};  // seulement les pads : rien à dire
        if (ids.size() <= kokoroMaxTokens) return run(ids, speed, cancel);
        if (depth > 8) fail(QStringLiteral("Phrase trop longue pour la voix Kokoro."));
        const int middle = int(text.size() / 2);
        int cut = text.lastIndexOf(QLatin1Char(' '), middle);
        if (cut <= 0) cut = text.indexOf(QLatin1Char(' '), middle);
        if (cut <= 0) fail(QStringLiteral("Mot trop long pour la voix Kokoro."));
        QVector<float> pcm = speak(text.left(cut).trimmed(), speed, cancel, depth + 1);
        const auto right = speak(text.mid(cut + 1).trimmed(), speed, cancel, depth + 1);
        if (!pcm.isEmpty() && !right.isEmpty()) pcm.resize(pcm.size() + kokoroRate * 120 / 1000, 0.f);
        pcm += right;
        return pcm;
    }
};

KokoroVoice::KokoroVoice(const QString &assets, const QString &directory) : impl(std::make_unique<Impl>(assets, directory)) {}

KokoroVoice::~KokoroVoice() = default;

QVector<float> KokoroVoice::synthesize(const QString &text, double speed, const std::atomic_bool *cancel) {
    ensureNotCancelled(cancel);
    if (text.trimmed().isEmpty()) return {};
    return impl->speak(text.trimmed(), speed, cancel);
}
}
