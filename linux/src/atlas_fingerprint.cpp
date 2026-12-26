#include "atlas_fingerprint.hpp"

#include "atlas_packs.hpp"
#include "zipread.hpp"

#include <QFile>

#include <QCryptographicHash>
#include <QDir>
#include <QFileInfo>

#include <algorithm>

namespace lectura::atlasid {

QString contentSha256(std::vector<JsonFile> files) {
    if (files.empty()) return QString();
    std::sort(files.begin(), files.end(), [](const JsonFile &a, const JsonFile &b) { return a.name < b.name; });
    QCryptographicHash digest(QCryptographicHash::Sha256);
    const QByteArray nul(1, '\0');
    for (const auto &file : files) {
        digest.addData(file.name.toUtf8());
        digest.addData(nul);
        digest.addData(file.content);
        digest.addData(nul);
    }
    return QString::fromLatin1(digest.result().toHex());
}

std::vector<JsonFile> packJsonFiles(const QString &slug, const QString &zipPath) {
    std::vector<JsonFile> out;
    const zip::Archive archive(zipPath);
    if (!archive.ok()) return out;
    // Une entrée illisible ou au-delà de 16 Mio rend l’empreinte invalide : aucun BACKLOG (repli sûr).
    for (const auto &name : archive.names()) {
        if (!name.endsWith(QStringLiteral(".json")) || name.endsWith(QLatin1Char('/'))) continue;
        const QByteArray content = archive.entry(name, 16 * 1024 * 1024);
        if (content.isNull()) return {};
        out.push_back({slug + QLatin1Char('/') + name, content});
    }
    return out;
}

// Règle de la référence v0.7.5 (partagée avec Android, AtlasEmpreinte.java) : chaque JSON est nommé « slug/nom »
// (slug du pack, pas le domain_id du dossier), plus packs-index.json à plat, tous triés ensemble.
// Vide si : pas d’index lisible, ZIP ambigu, ZIP illisible ou sans JSON.
QString installedSha256(const QString &root) {
    QFile indexFile(atlasInstalledIndexPath(root));
    if (!indexFile.open(QIODevice::ReadOnly)) return QString();
    const QByteArray index = indexFile.readAll();
    QVector<AtlasPack> packs;
    QString error;
    if (!parseAtlasPacks(index, &packs, &error)) return QString();
    std::vector<JsonFile> files;
    for (const auto &pack : packs) {
        const QDir dir(atlasDomainDir(root, pack.domainId));
        if (!dir.exists()) continue;
        const auto zips = dir.entryList({QStringLiteral("*.zip")}, QDir::Files, QDir::Name);
        if (zips.isEmpty()) continue;
        if (zips.size() > 1) return QString();  // ambigu : pas d’empreinte, donc pas de BACKLOG
        auto packed = packJsonFiles(pack.slug, dir.filePath(zips.first()));
        if (packed.empty()) return QString();
        files.insert(files.end(), std::make_move_iterator(packed.begin()), std::make_move_iterator(packed.end()));
    }
    if (files.empty()) return QString();
    files.push_back({QStringLiteral("packs-index.json"), index});
    return contentSha256(std::move(files));
}

}  // namespace lectura::atlasid
