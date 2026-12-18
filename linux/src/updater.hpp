#pragma once

// « Rechercher une mise à jour » : aucun réseau sans demande de l’utilisateur. Le téléchargement reprend
// (ModelDownload), la vérification est SHA-256, l’installation passe par pkexec et apt-get.

#include "release.hpp"

#include <QObject>

class QNetworkAccessManager;
class QNetworkReply;
class QProcess;

namespace lectura {
class ModelDownload;

class Updater final : public QObject {
    Q_OBJECT
public:
    explicit Updater(QObject *parent = nullptr);
    ~Updater() override;

    /** Interroge les publications GitHub « linux-v… ». Seul appel réseau, à la demande de l’utilisateur. */
    void check();
    /** Télécharge la version proposée (reprise, SHA-256), puis l’installe avec pkexec. */
    void install();
    /** Arrête le téléchargement en cours ; le fichier partiel reste pour une reprise. */
    void cancel();
    bool busy() const { return active || downloader != nullptr || process != nullptr; }
    bool updateAvailable() const { return newer; }
    const LinuxRelease &latest() const { return release; }

    /** Adresses réelles, ou celles de LECTURA_TEST_UPDATE_API / LECTURA_TEST_PKEXEC pour les tests. */
    static QString releasesUrl();
    static QString installProgram();
    static QString updatesDirectory();

Q_SIGNALS:
    void checked(bool newer, const QString &message);
    void progress(qint64 received, qint64 total);
    /** ok : paquet téléchargé, vérifié et installé. */
    void finished(bool ok, const QString &message);

private:
    void settle(bool ok, const QString &message);
    void runInstall(const QString &path);

    QNetworkAccessManager *network = nullptr;
    QNetworkReply *reply = nullptr;
    ModelDownload *downloader = nullptr;
    QProcess *process = nullptr;
    LinuxRelease release;
    bool newer = false;
    bool active = false;
};
}  // namespace lectura
