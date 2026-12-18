#include "updater.hpp"

#include "model_download.hpp"

#include <QDir>
#include <QFile>
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QNetworkRequest>
#include <QProcess>
#include <QStandardPaths>
#include <QSysInfo>
#include <QUrl>

#include <stdexcept>

namespace lectura {
namespace {
QString architecture() {
    const auto cpu = QSysInfo::currentCpuArchitecture();
    return cpu == QStringLiteral("x86_64") ? QStringLiteral("amd64") : cpu;
}

// Requête vers GitHub : suit les redirections https (les pièces jointes passent par un autre domaine).
QNetworkRequest githubRequest(const QString &url, bool api) {
    QNetworkRequest request{QUrl(url)};
    request.setAttribute(QNetworkRequest::RedirectPolicyAttribute, QNetworkRequest::NoLessSafeRedirectPolicy);
    if (api) request.setRawHeader("Accept", "application/vnd.github+json");
    request.setRawHeader("User-Agent", "Lectura-Linux");
    return request;
}
}  // namespace

Updater::Updater(QObject *parent) : QObject(parent), network(new QNetworkAccessManager(this)) {}

Updater::~Updater() = default;

QString Updater::releasesUrl() {
    const auto test = qEnvironmentVariable("LECTURA_TEST_UPDATE_API");
    return test.isEmpty() ? QStringLiteral("https://api.github.com/repos/initDV/Lectura/releases?per_page=30") : test;
}

QString Updater::installProgram() {
    const auto test = qEnvironmentVariable("LECTURA_TEST_PKEXEC");
    return test.isEmpty() ? QStringLiteral("pkexec") : test;
}

QString Updater::updatesDirectory() {
    return QDir(QStandardPaths::writableLocation(QStandardPaths::AppLocalDataLocation)).filePath(QStringLiteral("updates"));
}

void Updater::check() {
    if (busy()) return;
    active = true;
    reply = network->get(githubRequest(releasesUrl(), true));
    connect(reply, &QNetworkReply::finished, this, [this] {
        const auto current = reply;
        reply = nullptr;
        current->deleteLater();
        active = false;
        if (current->error() != QNetworkReply::NoError) {
            Q_EMIT checked(false, QStringLiteral("Recherche impossible : %1").arg(current->errorString()));
            return;
        }
        try {
            const auto list = parseLinuxReleases(current->readAll(), architecture());
            release = {};
            newer = false;
            for (const auto &item : list) {
                if (release.version.isEmpty() || compareVersions(item.version, release.version) > 0) release = item;
            }
            if (release.version.isEmpty()) {
                Q_EMIT checked(false, QStringLiteral("Aucune version du PC n’est publiée pour l’instant. Tu as %1.").arg(packageVersion()));
                return;
            }
            newer = compareVersions(release.version, packageVersion()) > 0;
            Q_EMIT checked(newer, newer
                ? QStringLiteral("Version %1 disponible (tu as %2).").arg(release.version, packageVersion())
                : QStringLiteral("Lectura est à jour (%1).").arg(packageVersion()));
        } catch (const std::exception &error) {
            Q_EMIT checked(false, QString::fromUtf8(error.what()));
        }
    });
}

void Updater::install() {
    if (busy() || !newer) return;
    active = true;
    // Le volume de téléchargement n’est lancé qu’après l’empreinte : rien n’est installé sans elle.
    reply = network->get(githubRequest(release.checksumUrl, false));
    connect(reply, &QNetworkReply::finished, this, [this] {
        const auto current = reply;
        reply = nullptr;
        current->deleteLater();
        active = false;
        if (current->error() != QNetworkReply::NoError) {
            settle(false, QStringLiteral("Empreinte indisponible : %1").arg(current->errorString()));
            return;
        }
        try {
            release.sha256 = parseChecksum(current->readAll(), release.debName);
        } catch (const std::exception &error) {
            settle(false, QString::fromUtf8(error.what()));
            return;
        }
        QDir().mkpath(updatesDirectory());
        const auto dest = QDir(updatesDirectory()).filePath(release.debName);
        downloader = new ModelDownload(release.debUrl, dest + QStringLiteral(".part"), dest, release.debBytes, release.sha256, this);
        connect(downloader, &ModelDownload::progress, this, &Updater::progress);
        connect(downloader, &ModelDownload::finished, this, [this, dest](bool ok, const QString &message) {
            downloader->deleteLater();
            downloader = nullptr;
            if (!ok) { settle(false, message); return; }
            runInstall(dest);
        });
        downloader->start();
    });
}

void Updater::cancel() {
    if (downloader) downloader->cancel();
    else if (reply) reply->abort();
}

void Updater::runInstall(const QString &path) {
    process = new QProcess(this);
    auto *child = process;
    connect(child, &QProcess::errorOccurred, this, [this, child](QProcess::ProcessError error) {
        if (error != QProcess::FailedToStart || child != process) return;
        child->deleteLater();
        process = nullptr;
        settle(false, QStringLiteral("Impossible de lancer pkexec pour installer la mise à jour."));
    });
    connect(child, &QProcess::finished, this, [this, child, path](int code, QProcess::ExitStatus status) {
        if (child != process) return;
        child->deleteLater();
        process = nullptr;
        if (status == QProcess::NormalExit && code == 0) {
            QFile::remove(path);
            settle(true, QStringLiteral("Lectura %1 est installé.").arg(release.version));
        } else if (code == 126 || code == 127) {
            settle(false, QStringLiteral("Installation annulée. Le paquet reste téléchargé, tu peux relancer l’installation."));
        } else {
            settle(false, QStringLiteral("L’installation a échoué (code %1).").arg(code));
        }
    });
    child->start(installProgram(), {QStringLiteral("apt-get"), QStringLiteral("install"), QStringLiteral("-y"), path});
}

void Updater::settle(bool ok, const QString &message) {
    active = false;
    Q_EMIT finished(ok, message);
}
}  // namespace lectura
