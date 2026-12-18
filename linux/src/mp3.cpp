#include "mp3.hpp"

#include <QElapsedTimer>
#include <QFileInfo>
#include <QProcess>
#include <QStandardPaths>
#include <QTemporaryDir>

namespace lectura {

void exportMp3(const Track &track, const QString &destination) {
    if (track.pcm.isEmpty()) fail("Cette scène n’a pas de piste sonore à exporter.");
    const auto ffmpeg = QStandardPaths::findExecutable("ffmpeg");
    if (ffmpeg.isEmpty()) fail("FFmpeg est introuvable. Installe le paquet ffmpeg.");
    const QFileInfo target(destination);
    QTemporaryDir work(target.absolutePath() + "/.lectura-mp3-XXXXXX");
    if (!work.isValid()) fail("Impossible d’écrire dans le dossier de destination.");
    const auto wav = work.filePath("son.wav"), mp3 = work.filePath("son.mp3");
    saveFile(wav, track.wav());

    // Comme Mp3.java : 128 kb/s pour une source mono, 192 kb/s pour une source stéréo.
    const bool mono = track.monoContent();
    QProcess encoder;
    encoder.setStandardOutputFile(QProcess::nullDevice());
    encoder.start(ffmpeg, {"-hide_banner", "-nostdin", "-v", "error", "-y", "-i", wav, "-map", "0:a:0",
        "-c:a", "libmp3lame", "-b:a", mono ? "128k" : "192k", "-ac", mono ? "1" : "2",
        "-compression_level", "3", "-id3v2_version", "0", "-write_xing", "0", mp3});
    if (!encoder.waitForStarted(5000)) fail("FFmpeg n’a pas pu démarrer.");
    QElapsedTimer waiting;
    waiting.start();
    while (!encoder.waitForFinished(150)) {
        if (waiting.elapsed() > 120000) {
            encoder.kill();
            encoder.waitForFinished(3500);
            fail("FFmpeg met trop de temps à produire le MP3.");
        }
    }
    const auto log = QString::fromUtf8(encoder.readAllStandardError());
    if (encoder.exitStatus() != QProcess::NormalExit || encoder.exitCode() != 0 || QFileInfo(mp3).size() == 0) {
        if (log.contains("libmp3lame")) fail("Cette version de FFmpeg n’a pas l’encodeur MP3 (libmp3lame).");
        fail("L’export MP3 a échoué : " + log.trimmed().left(300));
    }
    saveFile(destination, readFile(mp3, 256LL * 1024 * 1024));
}

}  // namespace lectura
