#pragma once

// Versions du PC : version du paquet et révision (linux/PACKAGE_REVISION), comparaison, lecture des versions publiées.

#include <QByteArray>
#include <QString>
#include <QVector>

namespace lectura {
/** Version affichée, par exemple « 1.2.1-2 ». */
QString packageVersion();
/** Compare deux versions « X.Y.Z-R » : -1, 0 ou 1. Une version mal formée est plus ancienne que toute version valide. */
int compareVersions(const QString &a, const QString &b);

struct LinuxRelease {
    QString tag;        // « linux-v1.2.1-2 »
    QString version;    // « 1.2.1-2 »
    QString debName;    // « lectura_1.2.1-2_amd64.deb »
    QString debUrl, checksumUrl;
    qint64 debBytes = 0;
    QByteArray sha256;  // empreinte brute, 32 octets
    bool prerelease = false;
};

/**
 * Versions du PC dans la réponse de l’API GitHub (liste des publications) : tags « linux-vX.Y.Z-R », brouillons exclus,
 * un .deb et son .sha256 requis pour l’architecture donnée. Lève std::runtime_error si la réponse est illisible.
 */
QVector<LinuxRelease> parseLinuxReleases(const QByteArray &json, const QString &arch);
/** Empreinte du .deb dans un fichier « <sha256>  <nom> ». Lève std::runtime_error si elle manque. */
QByteArray parseChecksum(const QByteArray &text, const QString &debName);
}  // namespace lectura
