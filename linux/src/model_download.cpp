#include "model_download.hpp"

#include "atlas_packs.hpp"

#include <QCryptographicHash>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QNetworkRequest>

namespace lectura {
ModelDownload::ModelDownload(QString url, QString part, QString destination, qint64 size, QByteArray sha256, QObject *parent)
    : QObject(parent), url(std::move(url)), part(std::move(part)), destination(std::move(destination)), size(size),
      sha256(std::move(sha256)) {}

void ModelDownload::start() {
    if (reply) return;
    QDir().mkpath(QFileInfo(part).absolutePath());
    have = QFileInfo(part).size();
    if (have > size) { QFile::remove(part); have = 0; }
    written = have;
    if (!network) network = new QNetworkAccessManager(this);
    QNetworkRequest request{QUrl(url)};
    request.setAttribute(QNetworkRequest::RedirectPolicyAttribute, QNetworkRequest::NoLessSafeRedirectPolicy);
    request.setHeader(QNetworkRequest::UserAgentHeader, QStringLiteral("Lectura"));
    // HTTP/1.1 : les flux HTTP/2 de GitHub se coupent pendant les gros fichiers (D56).
    request.setAttribute(QNetworkRequest::Http2AllowedAttribute, false);
    if (have > 0 && have < size) request.setRawHeader("Range", QStringLiteral("bytes=%1-").arg(have).toLatin1());
    complete = refused = cancelled = false;
    file = new QFile(part, this);
    reply = network->get(request);
    connect(reply, &QNetworkReply::metaDataChanged, this, [this] {
        const int code = reply->attribute(QNetworkRequest::HttpStatusCodeAttribute).toInt();
        // GitHub Releases répond 302 vers le stockage : Qt suit la redirection ; seule la réponse finale décide (D53).
        if (code >= 300 && code < 400) return;
        const auto action = resumeAction(code, have, size, QString::fromLatin1(reply->rawHeader("Content-Range")));
        // Pas d’abort() ici : Qt a déjà signalé l’erreur HTTP ; le corps est jeté (file n’est pas ouvert) et finished décide (D58).
        if (action == ResumeAction::Fail) { refused = true; return; }
        if (action == ResumeAction::Complete) { complete = true; return; }
        if (action == ResumeAction::Replace) {
            written = 0;
            if (!file->open(QIODevice::WriteOnly | QIODevice::Truncate)) { refused = true; reply->abort(); }
        } else if (!file->open(QIODevice::WriteOnly | QIODevice::Append)) {
            refused = true; reply->abort();
        }
    });
    connect(reply, &QNetworkReply::readyRead, this, [this] {
        if (!file->isOpen()) return;
        const auto data = reply->readAll();
        file->write(data);
        written += data.size();
        Q_EMIT progress(written, size);
    });
    connect(reply, &QNetworkReply::finished, this, [this] {
        if (file->isOpen()) file->close();
        const bool failed = reply->error() != QNetworkReply::NoError;
        reply->deleteLater();
        reply = nullptr;
        if (refused) { QFile::remove(part); settle(false, QStringLiteral("Téléchargement refusé par le serveur. Relance « Télécharger la voix »."));
            return; }
        if (cancelled || (failed && !complete)) {
            settle(false, QStringLiteral("Téléchargement interrompu. Relance « Télécharger la voix » : il reprend là où il s’est arrêté."));
            return;
        }
        QFile check(part);
        if (QFileInfo(part).size() != size || !check.open(QIODevice::ReadOnly)) {
            settle(false, QStringLiteral("Téléchargement incomplet. Relance « Télécharger la voix »."));
            return;
        }
        QCryptographicHash hash(QCryptographicHash::Sha256);
        const bool hashed = hash.addData(&check);
        check.close();
        if (!hashed || hash.result() != sha256) {
            QFile::remove(part);
            settle(false, QStringLiteral("Empreinte incorrecte : la voix téléchargée est refusée. Relance « Télécharger la voix »."));
            return;
        }
        QFile::remove(destination);
        if (!QFile::rename(part, destination)) {
            settle(false, QStringLiteral("Installation impossible : le dossier des voix n’est pas accessible."));
            return;
        }
        settle(true, QString());
    });
}

void ModelDownload::cancel() {
    if (!reply) return;
    cancelled = true;
    reply->abort();
}

void ModelDownload::settle(bool ok, const QString &message) {
    if (file) { file->deleteLater(); file = nullptr; }
    Q_EMIT finished(ok, message);
}
}
