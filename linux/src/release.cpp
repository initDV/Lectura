#include "release.hpp"

#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QRegularExpression>
#include <QStringList>

#include <stdexcept>

namespace lectura {
namespace {
const QRegularExpression kVersion(QStringLiteral("^(\\d+)\\.(\\d+)\\.(\\d+)-(\\d+)$"));

// Quatre nombres d’une version, ou vide si elle est mal formée.
QVector<qlonglong> numbers(const QString &version) {
    const auto match = kVersion.match(version);
    if (!match.hasMatch()) return {};
    QVector<qlonglong> out;
    for (int i = 1; i <= 4; ++i) out.append(match.captured(i).toLongLong());
    return out;
}
}  // namespace

QString packageVersion() {
    return QStringLiteral(LECTURA_VERSION "-" LECTURA_REVISION);
}

int compareVersions(const QString &a, const QString &b) {
    const auto left = numbers(a), right = numbers(b);
    if (left.isEmpty() || right.isEmpty()) return left.isEmpty() && right.isEmpty() ? 0 : (left.isEmpty() ? -1 : 1);
    for (int i = 0; i < 4; ++i) {
        if (left[i] != right[i]) return left[i] < right[i] ? -1 : 1;
    }
    return 0;
}

QVector<LinuxRelease> parseLinuxReleases(const QByteArray &json, const QString &arch) {
    const auto document = QJsonDocument::fromJson(json);
    if (!document.isArray()) throw std::runtime_error("Réponse de publication illisible.");
    const auto list = document.array();
    QVector<LinuxRelease> out;
    for (const auto &value : list) {
        const auto release = value.toObject();
        if (release.value(QStringLiteral("draft")).toBool()) continue;
        const auto tag = release.value(QStringLiteral("tag_name")).toString();
        static const QString prefix = QStringLiteral("linux-v");
        if (!tag.startsWith(prefix)) continue;
        const auto version = tag.mid(prefix.size());
        if (!kVersion.match(version).hasMatch()) continue;
        const auto debName = QStringLiteral("lectura_%1_%2.deb").arg(version, arch);
        const auto checksumName = debName + QStringLiteral(".sha256");
        LinuxRelease item;
        for (const auto &asset : release.value(QStringLiteral("assets")).toArray()) {
            const auto object = asset.toObject();
            const auto name = object.value(QStringLiteral("name")).toString();
            if (name == debName) {
                item.debUrl = object.value(QStringLiteral("browser_download_url")).toString();
                item.debBytes = qint64(object.value(QStringLiteral("size")).toDouble());
            } else if (name == checksumName) {
                item.checksumUrl = object.value(QStringLiteral("browser_download_url")).toString();
            }
        }
        // Sans le .deb et son empreinte, la version n’est pas proposée.
        if (item.debUrl.isEmpty() || item.checksumUrl.isEmpty() || item.debBytes <= 0) continue;
        item.tag = tag;
        item.version = version;
        item.debName = debName;
        item.prerelease = release.value(QStringLiteral("prerelease")).toBool();
        out.append(item);
    }
    return out;
}

QByteArray parseChecksum(const QByteArray &text, const QString &debName) {
    for (const auto &line : QString::fromUtf8(text).split(QLatin1Char('\n'))) {
        const auto parts = line.simplified().split(QLatin1Char(' '));
        if (parts.size() < 2) continue;
        auto name = parts.last();
        if (name.startsWith(QLatin1Char('*'))) name.remove(0, 1);
        if (name != debName) continue;
        const auto hash = QByteArray::fromHex(parts.first().toLatin1());
        if (hash.size() != 32) break;
        return hash;
    }
    throw std::runtime_error("Empreinte SHA-256 absente pour le paquet publié.");
}
}  // namespace lectura
