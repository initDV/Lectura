#include "transport.hpp"

#include <QAudioDevice>
#include <QAudioFormat>
#include <QMediaDevices>
#include <algorithm>
#include <cmath>

namespace lectura {
namespace {
QAudioFormat trackFormat() {
    QAudioFormat format;
    format.setSampleRate(Track::rate);
    format.setChannelCount(Track::channels);
    format.setSampleFormat(QAudioFormat::Int16);
    return format;
}
}  // namespace

QAudioFormat chooseOutputFormat(const QAudioDevice &device) {
    if (device.isNull()) return {};
    if (device.isFormatSupported(trackFormat())) return trackFormat();
    const int preferred = device.preferredFormat().sampleRate();
    for (const int rate : {preferred, 48000, 44100, 32000, 16000, 8000}) {
        if (rate <= 0) continue;
        for (const int channels : {2, 1}) {
            for (const auto sample : {QAudioFormat::Int16, QAudioFormat::Float}) {
                QAudioFormat format;
                format.setSampleRate(rate); format.setChannelCount(channels); format.setSampleFormat(sample);
                if (device.isFormatSupported(format)) return format;
            }
        }
    }
    return {};
}

QByteArray convertTrackPcm(const QByteArray &pcm, const QAudioFormat &format) {
    const qint64 inFrames = pcm.size() / (Track::channels * 2);
    if (inFrames <= 0 || !format.isValid()) return {};
    if (format.sampleRate() == Track::rate && format.channelCount() == Track::channels && format.sampleFormat() == QAudioFormat::Int16) return pcm;
    const double step = double(Track::rate) / format.sampleRate();  // images d’entrée par image de sortie
    const auto outFrames = qint64(std::floor(double(inFrames) / step));
    const int channels = format.channelCount();
    const bool floating = format.sampleFormat() == QAudioFormat::Float;
    QByteArray out(outFrames * channels * (floating ? 4 : 2), Qt::Uninitialized);
    const auto *src = reinterpret_cast<const qint16 *>(pcm.constData());
    auto *dst16 = reinterpret_cast<qint16 *>(out.data());
    auto *dstFloat = reinterpret_cast<float *>(out.data());
    for (qint64 i = 0; i < outFrames; ++i) {
        const double position = i * step;
        const auto k = qint64(position);
        const auto next = std::min(k + 1, inFrames - 1);
        const double frac = position - double(k);
        float values[2];
        for (int c = 0; c < 2; ++c) {
            const double a = src[k * 2 + c], b = src[next * 2 + c];
            values[c] = float((a + (b - a) * frac) / 32768.0);
        }
        for (int c = 0; c < channels; ++c) {
            const float value = channels == 1 ? (values[0] + values[1]) / 2.f : values[std::min(c, 1)];
            if (floating) dstFloat[i * channels + c] = value;
            else dst16[i * channels + c] = qint16(std::clamp(std::lround(value * 32767.0), -32768L, 32767L));
        }
    }
    return out;
}

Transport::Transport(QObject *parent) : QObject(parent) {
    // Un écouteur Bluetooth connecté pendant la lecture : la voix passe dessus, à la même position.
    connect(&devices, &QMediaDevices::audioOutputsChanged, this, [this] { refreshOutput(); });
}

QAudioDevice Transport::device() const {
    if (!outputId.isEmpty()) {
        for (const auto &candidate : QMediaDevices::audioOutputs()) if (candidate.id() == outputId) return candidate;
    }
    return QMediaDevices::defaultAudioOutput();
}

void Transport::setOutput(const QByteArray &id) {
    outputId = id;
    refreshOutput();
}

void Transport::refreshOutput() {
    if (state_ != State::Playing || !track_ || track_->pcm.isEmpty()) return;
    if (device().id() == sinkId) return;
    const double at = position();
    release();
    base = at;
    state_ = State::Paused;
    play();
}
Transport::~Transport() { release(); }

QString Transport::outputName() const {
    return device().isNull() ? QStringLiteral("aucune sortie") : device().description();
}

void Transport::release() {
    sinkSummary_.clear();
    if (sink) { sink->reset(); sink.reset(); }
    pcm.close();
    pcm.setData({});
    clock.invalidate();
    draining.invalidate();
}

void Transport::load(std::shared_ptr<const Track> track) {
    release();
    track_ = std::move(track);
    base = 0;
    state_ = track_ ? State::Ready : State::Empty;
    Q_EMIT changed();
}

void Transport::play() {
    if (!track_ || state_ == State::Playing) return;
    if (state_ == State::Finished || base >= track_->duration) base = 0;
    state_ = State::Playing;
    if (!track_->pcm.isEmpty()) {
        const auto target = device();
        // Le périphérique n’accepte pas toujours 48 kHz stéréo (écouteurs Bluetooth en mode téléphone, par exemple) :
        // la piste est alors convertie au format que la sortie accepte.
        const auto format = chooseOutputFormat(target);
        if (!format.isValid()) {
            state_ = State::Paused;
            Q_EMIT changed();
            Q_EMIT audioError("Aucune sortie audio compatible avec la voix. Choisis une autre sortie, « Suivre le système » ou « Sans son ».");
            return;
        }
        pcm.setData(convertTrackPcm(track_->pcm, format));
        pcm.open(QIODevice::ReadOnly);
        const qint64 frame = std::llround(base * format.sampleRate() / 1000.);
        pcm.seek(std::min(frame * format.bytesPerFrame(), pcm.size()));
        sink = std::make_unique<QAudioSink>(target, format);
        sink->setBufferSize(format.bytesForDuration(64000));
        sink->setVolume(volume_);
        sink->start(&pcm);
        sinkId = target.id();
        sinkSummary_ = QStringLiteral("%1 · %2 Hz · %3")
            .arg(target.description()).arg(format.sampleRate())
            .arg(format.channelCount() == 1 ? QStringLiteral("mono") : QStringLiteral("stéréo"));
    }
    route.start();
    clock.start();
    Q_EMIT changed();
    poll();
}

void Transport::pause() {
    if (state_ != State::Playing) return;
    base = position();
    release();
    state_ = State::Paused;
    Q_EMIT changed();
}

void Transport::stop() {
    release();
    base = 0;
    state_ = track_ ? State::Ready : State::Empty;
    Q_EMIT changed();
}

void Transport::seek(double ms) {
    if (!track_) return;
    const bool playing = state_ == State::Playing;
    release();
    base = std::clamp(ms, 0., double(track_->duration));
    state_ = base == track_->duration ? State::Finished : State::Paused;
    if (playing && state_ != State::Finished) play();
    else Q_EMIT changed();
}

void Transport::setVolume(double value) {
    volume_ = std::clamp(value, 0., 1.);
    if (sink) sink->setVolume(volume_);
}

double Transport::position() const {
    if (!track_) return 0;
    if (state_ != State::Playing) return base;
    const double elapsed = sink ? sink->processedUSecs() / 1000. : double(clock.elapsed());
    return std::clamp(base + elapsed, 0., double(track_->duration));
}

void Transport::finish() {
    base = track_->duration;
    release();
    state_ = State::Finished;
    Q_EMIT changed();
}

void Transport::poll() {
    if (state_ != State::Playing) return;
    // Sortie par défaut suivie : si le système change de sortie sans changer la liste, on suit (une fois par seconde).
    if (outputId.isEmpty() && route.isValid() && route.elapsed() >= 1000) {
        route.restart();
        if (QMediaDevices::defaultAudioOutput().id() != sinkId) { refreshOutput(); return; }
    }
    if (sink) {
        const auto status = sink->state();
        if (status == QAudio::StoppedState) {
            pause();
            Q_EMIT audioError("La sortie audio s’est arrêtée. Vérifie le périphérique de lecture et réessaie.");
            return;
        }
        // A backend may round down its clock at EOF; let its last buffer drain.
        if (status == QAudio::IdleState && pcm.atEnd()) {
            if (!draining.isValid()) draining.start();
            if (draining.elapsed() >= 85) { finish(); return; }
        } else draining.invalidate();
    }
    if (position() >= track_->duration) finish();
}
}
