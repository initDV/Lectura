#pragma once

#include <QByteArray>
#include <QObject>
#include <QString>

class QFile;
class QNetworkAccessManager;
class QNetworkReply;

namespace lectura {
/**
 * Téléchargement d’un modèle de voix dans l’application : progression, reprise (Range), vérification de taille
 * puis de SHA-256, rangement à la destination. Une interruption garde le fichier partiel pour reprendre ; un
 * fichier refusé est supprimé. Rien n’est écrit à la destination avant la vérification.
 */
class ModelDownload final : public QObject {
    Q_OBJECT
public:
    ModelDownload(QString url, QString part, QString destination, qint64 size, QByteArray sha256, QObject *parent = nullptr);
    void start();
    /** Arrête sans supprimer le partiel : la prochaine fois, la reprise part de là. */
    void cancel();
    bool running() const { return reply != nullptr; }

Q_SIGNALS:
    void progress(qint64 received, qint64 total);
    /** ok, ou le message à montrer (vide si ok). */
    void finished(bool ok, const QString &message);

private:
    void settle(bool ok, const QString &message);

    QString url, part, destination;
    qint64 size = 0, have = 0, written = 0;
    QByteArray sha256;
    QNetworkAccessManager *network = nullptr;
    QNetworkReply *reply = nullptr;
    QFile *file = nullptr;
    bool complete = false, refused = false, cancelled = false;
};
}
