#pragma once

#include <QByteArray>
#include <QJsonArray>
#include <QJsonObject>
#include <QString>
#include <QVector>
#include <atomic>
#include <memory>

namespace lectura {
[[noreturn]] void fail(const QString &message);
QByteArray readFile(const QString &path, qint64 maximum);
void saveFile(const QString &path, const QByteArray &bytes);
QJsonObject newProject(const QString &text = {});
QJsonObject openProject(const QString &path);
void saveProject(const QString &path, const QJsonObject &project);

struct Cue {
    QString text, expression = "auto";
    qsizetype offset = 0;
    int start = 0, end = 0, speechEnd = 0;
    bool spoken = true;
};
QVector<Cue> splitText(const QString &text);

struct Track {
    static constexpr int rate = 48000, channels = 2, frameBytes = 4, maxMs = 300000;
    QString text;
    QVector<Cue> cues;
    QByteArray pcm;
    int duration = 0;
    bool siwis = false;
    QVector<float> rms;
    double threshold = .002, crest = .03;
    int audioDuration() const;
    void analyze();
    double level(double ms) const;
    QByteArray wav() const;
    // Vrai si les deux canaux sont identiques partout (voix mono), comme la source mono d’Android.
    bool monoContent() const;
    QJsonObject animation(const QJsonObject &project) const;
};

enum class Source { Silent, File, LocalVoice, Siwis };
struct Request {
    QJsonObject project;
    Source source = Source::Silent;
    QString audioFile;
    QString assets = {}, siwisModel = {};
    // Nombre de phrases prêtes, mis à jour pendant la préparation (facultatif).
    std::shared_ptr<std::atomic_int> progress;
    // Voix Lectura HD choisie : configuration du modèle, locuteur (-1 : un seul) et taux. Vide pour Siwis (embarquée).
    QJsonObject hdConfig = {};
    int hdSpeaker = -1;
    int hdRate = 22050;
    // Voix Kokoro : dossier du modèle (archive extraite). Vide pour Siwis et Piper.
    QString kokoroDirectory;
};
Track prepare(const Request &request, const std::atomic_bool *cancel = nullptr);
// Sous-titres SRT ou VTT de la piste préparée : répliques parlées, aux temps de parole (même règle que Android).
QByteArray subtitleFile(const Track &track, bool vtt);
}
