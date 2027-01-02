#include "atlas_packs.hpp"

#include <algorithm>

#include <QCryptographicHash>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QProcessEnvironment>
#include <QRegularExpression>
#include <QSaveFile>
#include <QSet>
#include <QStringList>

namespace lectura {
namespace {
const QString kPackPrefix = QStringLiteral("https://github.com/initDV/atlas/releases/");
const QString kIndexUrl = QStringLiteral("https://github.com/initDV/atlas/releases/latest/download/packs-index.json");
const QString kSlug = QStringLiteral("[a-z0-9]+(?:-[a-z0-9]+)*");
const QString kVersion = QStringLiteral("[0-9]+(?:\\.[0-9]+)*");
const QString kSha = QStringLiteral("[a-f0-9]{64}");

bool fullMatch(const QString &pattern, const QString &text) {
    return QRegularExpression(QStringLiteral("\\A(?:%1)\\z").arg(pattern)).match(text).hasMatch();
}

QString sha256Of(const QString &path) {
    QFile file(path);
    if (!file.open(QIODevice::ReadOnly)) return {};
    QCryptographicHash hash(QCryptographicHash::Sha256);
    if (!hash.addData(&file)) return {};
    return QString::fromLatin1(hash.result().toHex());
}
}

QString atlasIndexUrl() {
    // Seul le test de la recette change cette adresse (LECTURA_TEST_ATLAS_INDEX, serveur local).
    const auto override = QProcessEnvironment::systemEnvironment().value(QStringLiteral("LECTURA_TEST_ATLAS_INDEX"));
    return override.isEmpty() ? kIndexUrl : override;
}

QString atlasPackPrefix() {
    const auto override = QProcessEnvironment::systemEnvironment().value(QStringLiteral("LECTURA_TEST_ATLAS_PREFIX"));
    return override.isEmpty() ? kPackPrefix : override;
}

bool parseAtlasPacks(const QByteArray &bytes, QVector<AtlasPack> *packs, QString *error) {
    const auto document = QJsonDocument::fromJson(bytes);
    if (!document.isObject()) { *error = "Index de l’Atlas illisible."; return false; }
    const auto index = document.object();
    if (index.value("schema_version").toInt(-1) != 1) { *error = "Index de l’Atlas : version de schéma inconnue."; return false; }
    const auto list = index.value("packs").toArray();
    if (list.isEmpty()) { *error = "Index de l’Atlas : aucun pack publié."; return false; }
    QVector<AtlasPack> out;
    QSet<QString> slugs;
    for (const auto &value : list) {
        const auto p = value.toObject();
        AtlasPack pack{p.value("domain_id").toString(), p.value("slug").toString(), p.value("title_fr").toString(),
            p.value("version").toString(), p.value("url").toString(), p.value("sha256").toString().toLower(),
            qint64(p.value("size_bytes").toDouble()), p.value("hologram_count").toInt()};
        if (!fullMatch(kSlug, pack.slug) || !fullMatch(kSlug, pack.domainId) || !fullMatch(kVersion, pack.version)
            || pack.title.isEmpty() || !pack.url.startsWith(atlasPackPrefix()) || !pack.url.endsWith(".zip")
            || !fullMatch(kSha, pack.sha256) || pack.size <= 0 || pack.count <= 0 || slugs.contains(pack.slug)) {
            *error = "Index de l’Atlas : entrée invalide.";
            return false;
        }
        slugs.insert(pack.slug);
        out.append(pack);
    }
    *packs = out;
    return true;
}

int compareAtlasVersions(const QString &a, const QString &b) {
    const auto left = a.split('.'), right = b.split('.');
    for (qsizetype i = 0; i < std::max(left.size(), right.size()); ++i) {
        const int x = i < left.size() ? left.at(i).toInt() : 0;
        const int y = i < right.size() ? right.at(i).toInt() : 0;
        if (x != y) return x < y ? -1 : 1;
    }
    return 0;
}

QString atlasDomainDir(const QString &root, const QString &domainId) {
    return QDir(root).filePath(domainId);
}

QString atlasInstalledIndexPath(const QString &root) {
    return QDir(root).filePath(QStringLiteral("packs-index.json"));
}

bool saveAtlasIndex(const QString &root, const QByteArray &bytes) {
    if (!QDir().mkpath(root)) return false;
    QSaveFile file(atlasInstalledIndexPath(root));
    if (!file.open(QIODevice::WriteOnly)) return false;
    if (file.write(bytes) != bytes.size()) return false;
    return file.commit();
}

QString installedAtlasVersion(const QString &root, const QString &domainId) {
    const QDir dir(atlasDomainDir(root, domainId));
    const auto names = dir.entryList({QStringLiteral("*.zip")}, QDir::Files, QDir::Name);
    return names.isEmpty() ? QString() : QFileInfo(names.constFirst()).completeBaseName();
}

bool installAtlasPack(const QString &root, const AtlasPack &pack, const QString &zip, QString *error) {
    const auto refuse = [&](const QString &message) {
        QFile::remove(zip);
        *error = message;
        return false;
    };
    if (QFileInfo(zip).size() != pack.size) return refuse("Taille du pack incorrecte : relance le téléchargement.");
    if (sha256Of(zip) != pack.sha256) return refuse("Empreinte incorrecte : pack refusé.");
    const QDir dir(atlasDomainDir(root, pack.domainId));
    if (!dir.exists() && !QDir().mkpath(dir.path())) { *error = "Stockage de l’Atlas indisponible."; return false; }
    const auto target = dir.filePath(pack.version + ".zip");
    QFile::remove(target);
    if (!QFile::rename(zip, target)) { QFile::remove(zip); *error = "Installation impossible."; return false; }
    // Une seule version est gardée par domaine.
    for (const auto &name : dir.entryList({QStringLiteral("*.zip")}, QDir::Files)) {
        if (name != pack.version + ".zip") QFile::remove(dir.filePath(name));
    }
    return true;
}

ResumeAction resumeAction(int status, qint64 have, qint64 size, const QString &contentRange) {
    if (status == 416) return have == size ? ResumeAction::Complete : ResumeAction::Fail;
    if (status == 200) return ResumeAction::Replace;
    if (status == 206) {
        return contentRange.startsWith(QStringLiteral("bytes %1-").arg(have)) ? ResumeAction::Append : ResumeAction::Fail;
    }
    return ResumeAction::Fail;
}
}
