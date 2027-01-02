#include "draft.hpp"

#include <QDir>
#include <QProcessEnvironment>
#include <QFile>
#include <QFileInfo>
#include <QJsonDocument>
#include <QSaveFile>
#include <QStandardPaths>

namespace lectura::draft {
namespace {

QJsonObject wrap(const State &state) {
    return {{"version", 1}, {"projet", state.project}, {"chemin", state.projectPath}, {"audio", state.audioPath},
        {"modifie", state.dirty}};
}

QString keyOf(const State &state) {
    return QString::fromUtf8(QJsonDocument(wrap(state)).toJson(QJsonDocument::Compact));
}

bool hasText(const QJsonObject &project) {
    return !project.value(QStringLiteral("texte")).toString().trimmed().isEmpty();
}

}  // namespace

QString defaultPath() {
    const auto override = QProcessEnvironment::systemEnvironment().value(QStringLiteral("LECTURA_TEST_DRAFT"));
    if (!override.isEmpty()) return override;
    return QDir(QStandardPaths::writableLocation(QStandardPaths::AppDataLocation)).filePath(QStringLiteral("brouillon.json"));
}

bool store(const QString &file, const State &state, QString &lastKey) {
    const auto key = keyOf(state);
    if (key == lastKey) return false;
    if (!hasText(state.project)) {
        QFile::remove(file);
        lastKey = key;
        return true;
    }
    QDir().mkpath(QFileInfo(file).absolutePath());
    QSaveFile out(file);
    if (!out.open(QIODevice::WriteOnly)) return false;  // lastKey inchangé : nouvel essai au prochain tour
    out.write(QJsonDocument(wrap(state)).toJson(QJsonDocument::Compact));
    if (!out.commit()) return false;
    lastKey = key;
    return true;
}

std::optional<State> load(const QString &file) {
    QFile in(file);
    if (!in.open(QIODevice::ReadOnly)) return std::nullopt;
    const auto doc = QJsonDocument::fromJson(in.readAll());
    if (!doc.isObject()) return std::nullopt;
    const auto root = doc.object();
    if (root.value(QStringLiteral("version")).toInt() != 1) return std::nullopt;
    State state;
    state.project = root.value(QStringLiteral("projet")).toObject();
    state.projectPath = root.value(QStringLiteral("chemin")).toString();
    state.audioPath = root.value(QStringLiteral("audio")).toString();
    state.dirty = root.value(QStringLiteral("modifie")).toBool(true);
    if (!hasText(state.project)) return std::nullopt;
    return state;
}

void discard(const QString &file) {
    QFile::remove(file);
}

void saved(const QString &file, const State &state, QString &lastKey) {
    QFile::remove(file);
    lastKey = keyOf(state);  // la clé suivante reste celle de l’état enregistré : pas de réécriture avant une modification
}

}  // namespace lectura::draft
