#include "reading.hpp"

#include <algorithm>

namespace lectura {
QStringList readingPresets() { return {QStringLiteral("Confort"), QStringLiteral("Standard"), QStringLiteral("Compact")}; }

ReadingLook readingPreset(const QString &name) {
    if (name == QStringLiteral("Confort")) return {0.6, 4.0, 150, 140};
    if (name == QStringLiteral("Compact")) return {0.0, 0.0, 115, 70};
    return {0.3, 2.0, 130, 100};
}

ReadingLook readingClamp(ReadingLook look) {
    look.letter = std::clamp(look.letter, 0.0, 2.0);
    look.word = std::clamp(look.word, 0.0, 8.0);
    look.line = std::clamp(look.line, 100, 200);
    look.margin = std::clamp(look.margin, 60, 160);
    return look;
}

QString readingNameFor(const ReadingLook &look) {
    for (const auto &name : readingPresets()) {
        const auto preset = readingPreset(name);
        if (preset.letter == look.letter && preset.word == look.word && preset.line == look.line && preset.margin == look.margin) return name;
    }
    return QStringLiteral("Personnalisé");
}
}  // namespace lectura
