#pragma once

#include "model.hpp"
#include <QAudioDevice>
#include <QAudioSink>
#include <QMediaDevices>
#include <QBuffer>
#include <QElapsedTimer>
#include <memory>

namespace lectura {
/**
 * Format de sortie accepté par le périphérique : d’abord le format de la piste (48 kHz stéréo 16 bits), sinon l’un des
 * formats courants (fréquence préférée du périphérique, 48 ou 44,1 kHz, mono ou stéréo, entier 16 bits ou flottant).
 * Retourne un format invalide si aucun ne convient.
 */
QAudioFormat chooseOutputFormat(const QAudioDevice &device);
/** Convertit la piste (48 kHz stéréo 16 bits) au format de sortie : rééchantillonnage linéaire, mixage mono. */
QByteArray convertTrackPcm(const QByteArray &pcm, const QAudioFormat &format);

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
    /** Nom du périphérique qui sera utilisé (choix, ou sortie par défaut du système). */
    QString outputName() const;
    /** Pendant la lecture : périphérique, fréquence et canaux réellement ouverts. Vide sinon. */
    QString sinkSummary() const { return sinkSummary_; }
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
    QString sinkSummary_;
    QMediaDevices devices;
    QElapsedTimer route;
};
}
