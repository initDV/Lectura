#pragma once
#include "stage.hpp"
#include <functional>

namespace lectura {
/** Trois formats comme Android : 16:9 (paysage), 1:1 (carré), 9:16 (vertical). */
enum class VideoFormat { Landscape, Square, Portrait };
inline VideoFormat videoFormatFromRatio(const QString &ratio) {
    if (ratio == QStringLiteral("16:9")) return VideoFormat::Landscape;
    if (ratio == QStringLiteral("1:1")) return VideoFormat::Square;
    return VideoFormat::Portrait;  // défaut Android : 9:16
}
inline QString videoRatio(VideoFormat format) {
    return format == VideoFormat::Landscape ? QStringLiteral("16:9") : format == VideoFormat::Square ? QStringLiteral("1:1") : QStringLiteral("9:16");
}
struct VideoOptions {
    VideoFormat format = VideoFormat::Landscape;
    bool reduced = false;
    // WebM (VP9 + Opus) au lieu de MP4 (H.264 + AAC) : même image, même son, même plan.
    bool webm = false;
};
// Receives a prepared track so the render, terminal and soundtrack share its timeline.
// Called on a worker; commits to destination only when a valid MP4 was fully encoded.
void exportMp4(const QString &assets, const Art &art, const Track &track, const QJsonObject &project,
    const QString &destination, const VideoOptions &options, const std::atomic_bool *cancel = nullptr,
    const std::function<void(int)> &progress = {});
}
