#pragma once
#include <QColor>
#include <QStringList>
#include <QTextCursor>
#include <QTextCharFormat>
#include <QStringView>
#include <algorithm>

namespace lectura {
inline int visiblePrefix(const QString &text, int chars) {
    const int end = std::clamp(chars, 0, int(text.size()));
    return end > 0 && end < text.size() && text.at(end-1).isHighSurrogate() ? end-1 : end;
}

/** Couleurs d’un thème du terminal : fond, barre, texte parlé, invite « $ », commande, commentaire, bordure. */
struct TerminalLook {
    QColor bg, bar, fg, prompt, cmd, com, border;
};
/** Polices du terminal, comme Android : JetBrains Mono (fournie) ou la police à chasse fixe du système. */
inline QStringList terminalFontIds() { return {QStringLiteral("JetBrains Mono"), QStringLiteral("Système")}; }
/** Taille du terminal en pixels, bornée à 12–40 comme Android. */
inline int clampTerminalSize(int px) { return std::clamp(px, 12, 40); }
inline QStringList terminalThemeIds() { return {"sombre", "matrix", "ambre", "ocean"}; }
inline QStringList terminalThemeLabels() { return {QStringLiteral("Sombre"), QStringLiteral("Matrix"), QStringLiteral("Ambre"), QStringLiteral("Océan")}; }
/** Quatre thèmes du terminal, valeurs de src/modules/themes.js (Android et Web). Identifiant inconnu : Sombre. */
inline TerminalLook terminalLookFor(const QString &id) {
    if (id == "matrix") return {QColor("#020a03"), QColor("#06150a"), QColor("#8dff98"), QColor("#39ff14"), QColor("#d4ffd8"), QColor("#4f9a58"), QColor("#12351a")};
    if (id == "ambre") return {QColor("#140d02"), QColor("#231704"), QColor("#ffc66b"), QColor("#ff9f43"), QColor("#ffe2b0"), QColor("#a37a3c"), QColor("#3a2708")};
    if (id == "ocean") return {QColor("#06121f"), QColor("#0b1c2e"), QColor("#d6e8ff"), QColor("#4f8cff"), QColor("#a9c8ff"), QColor("#6f87a6"), QColor("#16304d")};
    return {QColor("#13131a"), QColor("#13131a"), QColor("#b0b0b8"), QColor("#9b45e0"), QColor("#c08cf5"), QColor("#8a8a98"), QColor("#2a2a35")};
}

/** Ajoute le texte visible : « $ » en couleur d’invite, le reste de la commande en couleur de commande,
 *  les commentaires « # » en couleur de commentaire, la parole en couleur de texte. */
inline void appendTranscript(QTextCursor &cursor, const QString &text, int from, int end, const TerminalLook &look) {
    for (int at = from; at < end;) {
        const int line = at == 0 ? 0 : int(text.lastIndexOf('\n', at-1))+1;
        const int nl = int(text.indexOf('\n', at));
        const int after = nl < 0 ? end : std::min(end, nl+1);
        const auto prefix = QStringView(text).mid(line, std::min(2, int(text.size())-line));
        const bool command = prefix == u"$ ", comment = prefix == u"# ";
        const int cut = command && at < line+2 ? std::min(line+2, after) : at;
        if (cut > at) {
            QTextCharFormat prompt;
            prompt.setForeground(look.prompt);
            cursor.insertText(text.mid(at, cut-at), prompt);
        }
        if (after > cut) {
            QTextCharFormat style;
            style.setForeground(comment ? look.com : command ? look.cmd : look.fg);
            cursor.insertText(text.mid(cut, after-cut), style);
        }
        at = after;
    }
}
}
