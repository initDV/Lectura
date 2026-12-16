#pragma once

#include "model.hpp"
#include <QAudioDevice>
#include <QAudioSink>
#include <QMediaDevices>
#include <QBuffer>
#include <QElapsedTimer>
#include <memory>

namespace lectura {
class Transport final : public QObject {
    Q_OBJECT
public:
    enum class State { Empty, Ready, Playing, Paused, Finished };
    explicit Transport(QObject *parent = nullptr);
    ~Transport() override;
    void load(std::shared_ptr<const Track> track);
    void play();
    void pause();
    void stop();
    void seek(double ms);
    /** Volume de la voix, de 0 (muet) à 1. Garde la valeur pendant la lecture. */
    void setVolume(double value);
    double volume() const { return volume_; }
    void poll();
    double position() const;
    State state() const { return state_; }
    std::shared_ptr<const Track> track() const { return track_; }
    /** Sortie choisie (identifiant Qt du périphérique). Vide : suivre la sortie par défaut du système. */
    void setOutput(const QByteArray &id);
    QByteArray output() const { return outputId; }
    /** Reprend à la même position si la sortie utilisée n’est plus la bonne (écouteurs connectés, sortie changée). */
    void refreshOutput();
Q_SIGNALS:
    void changed();
    void audioError(const QString &message);
private:
    void release();
    QAudioDevice device() const;
    void finish();
    std::shared_ptr<const Track> track_;
    QBuffer pcm;
    std::unique_ptr<QAudioSink> sink;
    QElapsedTimer clock;
    QElapsedTimer draining;
    State state_ = State::Empty;
    double base = 0;
    double volume_ = 1.0;
    QByteArray outputId, sinkId;
    QMediaDevices devices;
    QElapsedTimer route;
};
}
