#include "holo_catalog.hpp"

#include "atlas_packs.hpp"
#include "zipread.hpp"

#include <QDir>
#include <QFile>
#include <QJsonDocument>
#include <QJsonObject>
#include <QRegularExpression>

#include <set>

namespace lectura {

std::vector<holo::TriggerEntry> installedHolograms(const QString &root) {
    std::vector<holo::TriggerEntry> out;
    std::set<QString> seen;
    const QRegularExpression idPattern(QStringLiteral("^[a-z0-9]+(?:-[a-z0-9]+)*$"));
    const QString prefix = QStringLiteral("holograms/");
    for (const QString &domain : QDir(root).entryList(QDir::Dirs | QDir::NoDotAndDotDot, QDir::Name)) {
        const QString version = installedAtlasVersion(root, domain);
        if (version.isEmpty()) continue;
        const zip::Archive archive(QDir(atlasDomainDir(root, domain)).filePath(version + QStringLiteral(".zip")));
        if (!archive.ok()) continue;
        const QStringList names = archive.names();
        for (const QString &name : names) {
            if (!name.startsWith(prefix) || !name.endsWith(QStringLiteral(".json"))) continue;
            const QString id = name.mid(prefix.size(), name.size() - prefix.size() - 5);
            if (!idPattern.match(id).hasMatch() || !names.contains(prefix + id + QStringLiteral(".svg"))) continue;
            const QByteArray bytes = archive.entry(name, 64 * 1024);
            const QJsonObject o = QJsonDocument::fromJson(bytes).object();
            if (o.value(QStringLiteral("id")).toString() != id) continue;
            QStringList triggers;
            for (const QJsonValue &t : o.value(QStringLiteral("triggers")).toArray()) triggers << t.toString();
            QString title = o.value(QStringLiteral("title_fr")).toString();
            if (title.isEmpty()) title = id;
            if (!seen.insert(id).second) continue;
            out.push_back(holo::makeEntry(id, title, triggers));
        }
    }
    return out;
}

QByteArray installedHologramSvg(const QString &root, const QString &id) {
    const QString json = QStringLiteral("holograms/") + id + QStringLiteral(".json");
    const QString svg = QStringLiteral("holograms/") + id + QStringLiteral(".svg");
    for (const QString &domain : QDir(root).entryList(QDir::Dirs | QDir::NoDotAndDotDot, QDir::Name)) {
        const QString version = installedAtlasVersion(root, domain);
        if (version.isEmpty()) continue;
        const zip::Archive archive(QDir(atlasDomainDir(root, domain)).filePath(version + QStringLiteral(".zip")));
        if (!archive.ok()) continue;
        const QStringList names = archive.names();
        if (!names.contains(json) || !names.contains(svg)) continue;
        // Même limite que la lecture des dessins de l’Atlas (512 Kio).
        const QByteArray bytes = archive.entry(svg, 512 * 1024);
        if (!bytes.isEmpty()) return bytes;
    }
    return {};
}

holo::Gate emotionGate(const QString &assets, bool *loaded) {
    QFile file(QDir(assets).filePath(QStringLiteral("data/sentiments_fr.json")));
    QJsonObject sentiments;
    if (file.open(QIODevice::ReadOnly)) sentiments = QJsonDocument::fromJson(file.readAll()).object();
    const bool ok = sentiments.contains(QStringLiteral("emotions"));
    if (loaded) *loaded = ok;
    if (!ok) return [](const QString &) { return false; };
    return holo::lexiconGate(sentiments);
}

}  // namespace lectura
