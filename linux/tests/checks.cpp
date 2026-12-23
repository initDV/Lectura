#include "atlas.hpp"
#include "atlas_dialog.hpp"
#include "about_dialog.hpp"
#include "atlas_packs.hpp"
#include "holo_catalog.hpp"
#include <QElapsedTimer>
#include "draft.hpp"
#include "journal.hpp"
#include "tutorial_dialog.hpp"
#include "library_dialog.hpp"
#include "media_dialog.hpp"
#include "model_download.hpp"
#include "mp3.hpp"
#include "model.hpp"
#include "subtitles.hpp"
#include "siwis.hpp"
#include "hd_voices.hpp"
#include "kokoro.hpp"
#include "cerveau.hpp"
#include "cerveau_e5.hpp"
#include "cerveau_client.hpp"
#include "atlas_fingerprint.hpp"
#include <QCryptographicHash>
#include <bzlib.h>
#include <algorithm>
#include <cmath>
#include <stdexcept>
#include "release.hpp"
#include "reading.hpp"
#include "updater.hpp"
#include "stage.hpp"
#include "transport.hpp"
#include "video.hpp"
#include "window.hpp"

#include <QAction>
#include <QCryptographicHash>
#include <QJsonArray>
#include <QPushButton>
#include <QJsonObject>
#include <QMap>
#include <QSysInfo>
#include <QApplication>
#include <QAudioDevice>
#include <QComboBox>
#include <QDialog>
#include <QDir>
#include <QFile>
#include <QFileDialog>
#include <QFileInfo>
#include <QFrame>
#include <QJsonDocument>
#include <QInputDialog>
#include <QLabel>
#include <QSpinBox>
#include <QStackedWidget>
#include <QAbstractButton>
#include <QFontDatabase>
#include <QLineEdit>
#include <QListWidget>
#include <QPainter>
#include <QTextDocument>
#include <QToolButton>
#include <QTcpServer>
#include <QTcpSocket>
#include <QHostAddress>
#include <QProcessEnvironment>
#include <QPlainTextEdit>
#include <QSettings>
#include <QMediaDevices>
#include <QProcess>
#include <QClipboard>
#include <QGuiApplication>
#include <QPushButton>
#include <QSignalSpy>
#include <QSlider>
#include <QStandardPaths>
#include <QTemporaryDir>
#include <QTest>
#include <QTextEdit>
#include <QTimer>
#include <QXmlStreamReader>
#include <QtEndian>
#include <QtConcurrentRun>
#include <cmath>
#include <stdexcept>

using namespace lectura;

namespace {
const QString assets = LECTURA_TEST_ASSETS;
const QString text = "Bonjour ! Bienvenue à Ouagadougou.\n# Pas à pas\n$ lectura --bonjour\nMarche vers moi, puis regarde.\nBravo !";
const QStringList ids = {"aicha", "charlotte", "doriane", "monique", "prisca", "robot_lectura", "robot_rouge"};

Track tone() {
    Track track;
    track.duration = 3000;
    track.pcm = QByteArray(3*Track::rate*Track::frameBytes, '\0');
    auto *samples = track.pcm.data();
    for (int i = Track::rate/2; i < Track::rate*5/2; ++i) {
        const qint16 amplitude = qint16(std::sin(i*.0575958653)*10500);
        qToLittleEndian(amplitude, samples+i*4);
        qToLittleEndian(amplitude, samples+i*4+2);
    }
    track.analyze();
    return track;
}

QString pathAttr(const QByteArray &svg, const QString &id, const QString &attr) {
    QXmlStreamReader r(svg);
    while (!r.atEnd()) {
        r.readNext();
        if (r.isStartElement() && r.attributes().value("id") == id) return r.attributes().value(attr).toString();
    }
    return {};
}
QString sha256Hex(const QString &path) {
    QFile file(path);
    if (!file.open(QIODevice::ReadOnly)) return {};
    return QString::fromLatin1(QCryptographicHash::hash(file.readAll(), QCryptographicHash::Sha256).toHex());
}
QByteArray mediaTool(const QString &executable, const QStringList &args) {
    QProcess p;
    p.start(executable, args);
    if (!p.waitForStarted(5000) || !p.waitForFinished(18000) || p.exitStatus() != QProcess::NormalExit || p.exitCode() != 0)
        fail(executable + " : " + QString::fromUtf8(p.readAllStandardError()).left(400));
    return p.readAllStandardOutput();
}
QJsonObject checkVideo(const QString &path) {
    return QJsonDocument::fromJson(mediaTool("ffprobe", {"-v","error","-show_streams","-show_format","-of","json",path})).object();
}
QString exportFromWorker(const Art &art, const Track &t, const QJsonObject &p, const QString &dest, VideoOptions opts = {},
    const std::atomic_bool *cancel = nullptr, const std::function<void(int)> &progress = {}) {
    return QtConcurrent::run([&] {
        try { exportMp4(assets, art, t, p, dest, opts, cancel, progress); return QString(); }
        catch (const std::exception &e) { return QString::fromUtf8(e.what()); }
    }).result();
}

}

class DesktopChecks : public QObject {
    Q_OBJECT
private Q_SLOTS:
    void initTestCase();
    void projectsAndSilent();
    void projectNormalisation();
    void draftAfterSave();
    void libraryPagingAndDelete();
    void allRigs();
    void importedAudio();
    void offlineVoice();
    void siwisVoice();
    void videoExports();
    void audioControls();
    void windowControls();
    void windowExport();
    void libraryAndSubtitles();
    void audioAndWebm();
    void atlasDirectory();
    void presentationMode();
    void decorLayer();
    void framing();
    void lecturaExchange();
    void appearances();
    void terminalThemes();
    void mediaLibrary();
    void atlasPacks();
    void atlasDialog();
    void atlasDownload();
    void atlasRealPack();
    void kokoroTokensAndStyle();
    void kokoroArchive();
    void kokoroDownloadLocal();
    void kokoroRealSynthesis();
    void cerveauOffByDefault();
    void cerveauParsing();
    void cerveauAbstention();
    void cerveauAtlasFingerprint();
    void cerveauE5Pure();
    void cerveauJournal();
    void cerveauServerAbsent();
    void cerveauServerReply();
    void cerveauParseAnalysis();
    void draftRestore();
    void aboutAndJournal();
    void tutorialSteps();
    void solidBackground();
    void interfaceText();
    void noClippedText();
    void voiceDownload();
    void hdVoiceCatalogue();
    void hdVoiceDownload();
    void releaseParsing();
    void updateDownload();
    void readingLook();
};

void DesktopChecks::initTestCase() {
    QStandardPaths::setTestModeEnabled(true);
    // Les fenêtres de test n’ouvrent pas le didacticiel ; tutorialSteps le teste à part.
    QSettings().setValue(kTutorialSeenKey, true);
    // Le brouillon des fenêtres de test ne doit pas rejoindre le vrai dossier de données.
    static QTemporaryDir draftDir;
    qputenv("LECTURA_TEST_DRAFT", QFile::encodeName(draftDir.filePath("brouillon.json")));
}

void DesktopChecks::projectsAndSilent() {
    QTemporaryDir tmp;
    auto project = newProject(text);
    project["personnageId"] = "moussa";
    project["extension"] = "métadonnée PWA";
    saveProject(tmp.filePath("Épisode.lectura"), project);
    QCOMPARE(openProject(tmp.filePath("Épisode.lectura")), project);
    const auto track = prepare({project, Source::Silent, {}});
    QCOMPARE(track.text, text);
    QVERIFY(track.pcm.isEmpty());
    QVERIFY(track.duration > 3000);
    QVERIFY(track.cues.size() >= 5);
    QCOMPARE(track.cues.front().start, 0);
    QCOMPARE(track.cues.back().end, track.duration);
    for (const auto &cue : track.cues) {
        QCOMPARE(track.text.mid(cue.offset, cue.text.size()), cue.text);
        QCOMPARE(cue.spoken, !cue.text.startsWith('$') && !cue.text.startsWith('#'));
    }
    project["version"] = 2;
    saveProject(tmp.filePath("future.lectura"), project);
    QVERIFY_EXCEPTION_THROWN(openProject(tmp.filePath("future.lectura")), std::runtime_error);
    const std::atomic_bool cancelled(true);
    QVERIFY_EXCEPTION_THROWN(prepare({newProject(text), Source::LocalVoice, {}}, &cancelled), std::runtime_error);
}

// Partie 2 de la parité : valeurs hors bornes et personnage vide normalisés comme Project.fromJson (Android).
void DesktopChecks::projectNormalisation() {
    QTemporaryDir tmp;
    const auto path = tmp.filePath("ancien.lectura");
    QJsonObject raw{{"version", 1}, {"texte", "Bonjour."}, {"personnageId", ""},
        {"terminal", QJsonObject{{"taille", 99}, {"vitesseCps", 0}, {"prompt", "très très long prompt"}}},
        {"reglages", QJsonObject{{"mouvements", "bizarre"}, {"fond", "#0b0f14"}, {"contexteHolo", "x"}}},
        {"audio", QJsonObject{{"voix", QJsonObject{{"vitesse", 9}, {"hauteur", -1}}}}},
        {"segments", QJsonArray{QJsonObject{{"texte", ""}}, QJsonObject{{"texte", "Bonjour."}, {"debutMs", "x"}, {"finMs", 500}}}}};
    saveProject(path, raw);
    const auto p = openProject(path);
    QCOMPARE(p.value("personnageId").toString(), QString("robot_lectura"));
    QCOMPARE(p.value("terminal").toObject().value("taille").toInt(), 40);
    QCOMPARE(p.value("terminal").toObject().value("vitesseCps").toInt(), 5);
    QCOMPARE(int(p.value("terminal").toObject().value("prompt").toString().size()), 12);
    QCOMPARE(p.value("reglages").toObject().value("mouvements").toString(), QString("normal"));
    QCOMPARE(p.value("reglages").toObject().value("fond").toString(), QString("#0d0d12"));
    QCOMPARE(p.value("reglages").toObject().value("contexteHolo").toString(), QString("auto"));
    const auto voix = p.value("audio").toObject().value("voix").toObject();
    QCOMPARE(voix.value("vitesse").toDouble(), 2.0);
    QCOMPARE(voix.value("hauteur").toDouble(), 0.0);
    const auto segments = p.value("segments").toArray();
    QCOMPARE(int(segments.size()), 1);
    QCOMPARE(segments.at(0).toObject().value("id").toInt(), 1);
    QCOMPARE(segments.at(0).toObject().value("debutMs").toInt(), 0);
    QCOMPARE(segments.at(0).toObject().value("finMs").toInt(), 500);
    QCOMPARE(segments.at(0).toObject().value("expression").toString(), QString("auto"));
    // Projet d’une version plus récente : refusé, comme Android.
    raw["version"] = 2;
    saveProject(path, raw);
    QVERIFY_EXCEPTION_THROWN(openProject(path), std::runtime_error);
}

// Partie 2 : après enregistrement, le brouillon disparaît et n’est pas réécrit tant que rien ne change (Android save()).
void DesktopChecks::draftAfterSave() {
    QTemporaryDir tmp;
    const auto file = tmp.filePath("brouillon.json");
    const auto project = newProject("Un brouillon.");
    QString key;
    QVERIFY(draft::store(file, draft::State{project, {}, {}, true}, key));
    QVERIFY(QFile::exists(file));
    draft::saved(file, draft::State{project, tmp.filePath("x.lectura"), {}, false}, key);
    QVERIFY(!QFile::exists(file));
    QVERIFY(!draft::store(file, draft::State{project, tmp.filePath("x.lectura"), {}, false}, key));
    QVERIFY(!QFile::exists(file));
}

// Partie 3 : bibliothèque paginée par 30 (Android), suppression du projet et de son audio voisine.
void DesktopChecks::libraryPagingAndDelete() {
    QTemporaryDir tmp;
    QSettings settings;
    const auto previous = settings.value("library/folder");
    settings.setValue("library/folder", tmp.path());
    for (int i = 0; i < 31; ++i) {
        auto p = newProject("Texte " + QString::number(i));
        p["titre"] = "Projet " + QString::number(100 + i);
        saveProject(tmp.filePath(QString("p%1.lectura").arg(i)), p);
    }
    const auto audio = tmp.filePath("Lectura.audio.wav");
    saveFile(audio, QByteArray("RIFF-audio-de-test"));
    auto withAudio = newProject("Avec audio.");
    withAudio["titre"] = "Avec audio";
    withAudio["audio"] = QJsonObject{{"source", "fichier"}, {"fichierLocal", "Lectura.audio.wav"}};
    saveProject(tmp.filePath("avec-audio.lectura"), withAudio);
    {
        LibraryDialog dialog;
        auto *rows = dialog.findChild<QListWidget *>("libraryRows");
        auto *more = dialog.findChild<QPushButton *>("libraryMore");
        QVERIFY(rows && more);
        QCOMPARE(rows->count(), 30);
        QVERIFY(!more->isHidden());
        more->click();
        QCOMPARE(rows->count(), 32);
        QVERIFY(more->isHidden());
    }
    deleteProject(tmp.filePath("avec-audio.lectura"));
    QVERIFY(!QFile::exists(tmp.filePath("avec-audio.lectura")));
    QVERIFY(!QFile::exists(audio));
    QVERIFY(QFile::exists(tmp.filePath("p0.lectura")));
    if (previous.isValid()) settings.setValue("library/folder", previous);
    else settings.remove("library/folder");
}

void DesktopChecks::allRigs() {
    const auto arts = catalogue(QDir(assets).filePath("characters"));
    QCOMPARE(arts.size(), ids.size());
    const auto project = newProject(text);
    auto track = prepare({project, Source::Silent, {}});
    Motion motion(assets);
    for (qsizetype i = 0; i < arts.size(); ++i) {
        const auto &art = arts.at(i);
        qInfo("Rig Linux : %s", qPrintable(art.name));
        QCOMPARE(art.id, ids.at(i));
        QVERIFY(!art.icon.isNull());
        motion.configure(art, track.animation(project));
        const auto rest = motion.frame(-1, 0, true);
        const auto a = motion.frame(420, .95), b = motion.frame(905, .95);
        QVERIFY(a.chars > 0 && b.chars > a.chars);
        QVERIFY(a.svg != b.svg);
        QCOMPARE(motion.frame(420, .95).svg, a.svg);
        QCOMPARE(motion.frame(track.duration).chars, int(text.size()));
        for (const auto &frame : {rest, a, b}) {
            QVERIFY(!frame.svg.contains("NaN"));
            const auto img = rasterize(frame.svg, {250, 310});
            int count = 0;
            for (int y = 0; y < img.height(); ++y) for (int x = 0; x < img.width(); ++x) if (qAlpha(img.pixel(x,y)) > 16) ++count;
            QVERIFY2(count > 1250, qPrintable(art.name));
        }
        if (art.human()) {
            bool lipsChanged = false;
            for (const auto ms : {250., 350., 420., 505., 580.}) lipsChanged |= motion.frame(ms, .9, true).svg != motion.frame(ms, 0, true).svg;
            QVERIFY(lipsChanged);
            const auto slow = motion.frame(420, 0, true).svg;
            QCOMPARE(motion.frame(420, 0, true, 4560).svg, slow);
        } else {
            const auto open = pathAttr(a.svg, "mouth", "height");
            const auto shut = pathAttr(motion.frame(420, 0).svg, "mouth", "height");
            QVERIFY(open.toDouble() > shut.toDouble());
        }
    }
    QCOMPARE(motion.corridor(263., 15.).value("tiles").toArray().size(), 17);
}

void DesktopChecks::importedAudio() {
    QTemporaryDir tmp;
    const auto fixture = tone();
    const auto wav = tmp.filePath("voix.wav"), mp3 = tmp.filePath("voix locale.mp3");
    saveFile(wav, fixture.wav());
    QVERIFY(fixture.wav().startsWith("RIFF"));
    QCOMPARE(QProcess::execute("ffmpeg", {"-nostdin", "-v", "error", "-i", wav, "-c:a", "libmp3lame", mp3}), 0);
    auto project = newProject("Bonjour.\nVoici mon enregistrement.");
    project["timing"] = "sous-titres";
    project["segments"] = QJsonArray{
        QJsonObject{{"texte","Bonjour."}, {"debutMs",240}, {"finMs",1320}},
        QJsonObject{{"texte","Voici mon enregistrement."}, {"debutMs",1350}, {"finMs",2840}, {"expression","content"}}};
    for (const auto &path : {wav, mp3}) {
        const auto t = prepare({project, Source::File, path});
        QVERIFY(std::abs(t.duration-3000) < 80);
        QCOMPARE(t.cues.at(0).start, 240);
        QCOMPARE(t.cues.at(1).expression, QString("content"));
        QCOMPARE(t.level(110), 0.);
        QVERIFY(t.level(900) > .92);
        QCOMPARE(t.level(2890), 0.);
    }
    saveFile(tmp.filePath("invalide.mp3"), "pas une piste");
    QVERIFY_EXCEPTION_THROWN(prepare({project, Source::File, tmp.filePath("invalide.mp3")}), std::runtime_error);
}

void DesktopChecks::offlineVoice() {
    const auto project = newProject("Bonjour !\n# Cette ligne n’est pas prononcée.\nEst-ce que tu m’entends ?");
    const auto t = prepare({project, Source::LocalVoice, {}});
    QVERIFY(!t.pcm.isEmpty());
    QVERIFY(t.duration > 1800);
    QCOMPARE(t.cues.size(), 3);
    const auto &quiet = t.cues.at(1);
    QVERIFY(!quiet.spoken);
    QCOMPARE(quiet.speechEnd, quiet.start);
    QCOMPARE(t.level((quiet.start+quiet.end)*.5), 0.);
    bool voiced = false;
    for (int at = 0; at < t.cues.at(0).speechEnd; at += 16) voiced |= t.level(at) > .9;
    QVERIFY(voiced);
}

void DesktopChecks::siwisVoice() {
    const auto fixture = qEnvironmentVariable("LECTURA_TEST_SIWIS");
    if (fixture.isEmpty()) QSKIP("Fournir LECTURA_TEST_SIWIS pour la synthèse HD.");
    QTemporaryDir tmp;
    const auto model = tmp.filePath("voices/siwis.onnx");
    installSiwis(fixture, model);
    QCOMPARE(QFileInfo(model).size(), siwisModelBytes);
    const auto project = newProject("Bonjour, il est huit heures trente !\n# Pause locale\nTu viens ce soir ?");
    const std::atomic_bool active(false);
    const auto t = prepare({project, Source::Siwis, {}, assets, model}, &active);
    QVERIFY(t.siwis);
    QVERIFY(t.animation(project).value("siwis").toBool());
    QVERIFY(t.duration > 2200 && t.duration < 12000);
    QCOMPARE(t.duration, t.audioDuration());
    QCOMPARE(t.cues.size(), 3);
    QCOMPARE(t.cues.last().end, t.duration);
    for (const auto &c : t.cues) {
        QVERIFY(c.end > c.speechEnd);
        if (!c.spoken) { QCOMPARE(t.level((c.start+c.end)*.5), 0.); continue; }
        QVERIFY(c.speechEnd > c.start + 240);
        bool audible = false;
        for (int pos = c.start; pos < c.speechEnd; pos += 16) audible |= t.level(pos) > .88;
        QVERIFY(audible);
    }
    const auto digestBad = tmp.filePath("mauvaise.onnx");
    QFile corrupt(digestBad);
    QVERIFY(corrupt.open(QIODevice::WriteOnly));
    QVERIFY(corrupt.resize(siwisModelBytes));
    corrupt.close();
    QVERIFY_EXCEPTION_THROWN(installSiwis(digestBad, model), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(prepare({project, Source::Siwis, {}, assets, digestBad}), std::runtime_error);
    const auto output = qEnvironmentVariable("LECTURA_TEST_OUTPUT", tmp.path());
    saveFile(QDir(output).filePath("Siwis-Linux.wav"), t.wav());
    const auto arts = catalogue(QDir(assets).filePath("characters"));
    const auto video = QDir(output).filePath("Lectura-Linux-Siwis.mp4");
    const auto error = exportFromWorker(arts.at(4), t, project, video);
    QVERIFY2(error.isEmpty(), qPrintable(error));
    const auto media = checkVideo(video);
    saveFile(QDir(output).filePath("Lectura-Linux-Siwis.ffprobe.json"), QJsonDocument(media).toJson());
    const auto streams = media.value("streams").toArray();
    QCOMPARE(streams.size(), 2);
    QCOMPARE(streams.at(0).toObject().value("codec_name").toString(), QString("h264"));
    QCOMPARE(streams.at(1).toObject().value("codec_name").toString(), QString("aac"));
    const auto formats = media.value("format").toObject().value("tags").toObject();
    QVERIFY(formats.value("comment").toString().contains("CC BY 4.0"));
    const double v = streams.at(0).toObject().value("duration").toString().toDouble();
    const double a = streams.at(1).toObject().value("duration").toString().toDouble();
    QVERIFY(std::abs(v-a) <= .040);
}

void DesktopChecks::videoExports() {
    QTemporaryDir tmp;
    const auto path = tmp.filePath("Audio original.wav");
    saveFile(path, tone().wav());
    const auto project = newProject("Bonjour ! Marche vers moi.\n# Exemple de terminal");
    const auto t = prepare({project, Source::File, path});
    const auto art = catalogue(QDir(assets).filePath("characters")).at(0);
    const auto landscape = tmp.filePath("Export paysage.mp4");
    int progress = -1;
    bool monotonic = true;
    const auto error = exportFromWorker(art, t, project, landscape, {}, nullptr, [&](int p) { monotonic &= p >= progress; progress = p; });
    QVERIFY2(error.isEmpty(), qPrintable(error));
    QVERIFY(monotonic);
    QCOMPARE(progress, 100);
    const auto s = checkVideo(landscape).value("streams").toArray();
    QCOMPARE(s.size(), 2);
    const auto v = s.at(0).toObject(), a = s.at(1).toObject();
    QCOMPARE(v.value("codec_name").toString(), QString("h264"));
    QCOMPARE(v.value("pix_fmt").toString(), QString("yuv420p"));
    QCOMPARE(v.value("width").toInt(), 1280);
    QCOMPARE(v.value("height").toInt(), 720);
    QCOMPARE(v.value("r_frame_rate").toString(), QString("30/1"));
    QCOMPARE(v.value("nb_frames").toString().toInt(), 90);
    QCOMPARE(a.value("codec_name").toString(), QString("aac"));
    QCOMPARE(a.value("sample_rate").toString().toInt(), 48000);
    // Source mono (voix de test) : une seule voie en sortie.
    QCOMPARE(a.value("channels").toInt(), 1);
    // Débit réel du flux AAC : somme des paquets audio sur la durée (ffprobe ne donne pas de bit_rate fiable pour l’AAC d’un MP4).
    // Cible 96 kb/s comme MediaExport.java. Sur le ton de test, le codeur reste sous la cible (72 kb/s mesurés, DECISIONS) :
    // la borne basse prouve que le réglage agit ; la borne haute écarte un débit par défaut plus élevé.
    const auto packets = QString::fromUtf8(mediaTool("ffprobe", {"-v", "error", "-select_streams", "a:0",
        "-show_entries", "packet=size", "-of", "csv=p=0", landscape})).split('\n', Qt::SkipEmptyParts);
    qint64 audioBytes = 0;
    for (const auto &size : packets) audioBytes += size.trimmed().toLongLong();
    const double audioSeconds = a.value("duration").toString().toDouble();
    QVERIFY(audioSeconds > 1);
    const double kbps = audioBytes * 8. / audioSeconds / 1000.;
    QVERIFY2(kbps > 96 * .6 && kbps < 96 * 1.1, qPrintable(QString("débit AAC mesuré : %1 kb/s").arg(kbps)));
    QVERIFY(std::abs(a.value("duration").toString().toDouble() - v.value("duration").toString().toDouble()) <= .034);
    const auto imageAt = [&](const QString &ms) {
        return QImage::fromData(mediaTool("ffmpeg", {"-nostdin","-v","error","-ss",ms,"-i",landscape,
            "-frames:v","1","-threads","1","-c:v","png","-f","image2pipe","pipe:1"}), "PNG");
    };
    const auto first = imageAt("0"), later = imageAt("1.4");
    QVERIFY(!first.isNull() && !later.isNull());
    QVERIFY(first.copy(240,100,250,510) != later.copy(240,100,250,510));
    QVERIFY(first.copy(760,145,450,438) != later.copy(760,145,450,438));
    const auto audio = prepare({project, Source::File, landscape});
    QVERIFY(audio.level(900) > .8);
    QCOMPARE(audio.level(120), 0.);
    QCOMPARE(audio.level(2820), 0.);

    const auto silentProject = newProject("Oui.");
    const auto silent = prepare({silentProject, Source::Silent, {}});
    const auto portrait = tmp.filePath("portrait.mp4");
    const auto portraitError = exportFromWorker(art, silent, silentProject, portrait, {VideoFormat::Portrait, true});
    QVERIFY2(portraitError.isEmpty(), qPrintable(portraitError));
    const auto p = checkVideo(portrait).value("streams").toArray();
    QCOMPARE(p.size(), 1);
    QCOMPARE(p.at(0).toObject().value("width").toInt(), 720);
    QCOMPARE(p.at(0).toObject().value("height").toInt(), 1280);
    // 1:1 comme Android : carré 720 × 720, personnage à gauche, terminal à droite.
    const auto square = tmp.filePath("carre.mp4");
    const auto squareError = exportFromWorker(art, silent, silentProject, square, {VideoFormat::Square, true});
    QVERIFY2(squareError.isEmpty(), qPrintable(squareError));
    const auto squareStreams = checkVideo(square).value("streams").toArray();
    QCOMPARE(squareStreams.size(), 1);
    QCOMPARE(squareStreams.at(0).toObject().value("width").toInt(), 720);
    QCOMPARE(squareStreams.at(0).toObject().value("height").toInt(), 720);
    QCOMPARE(static_cast<int>(videoFormatFromRatio("1:1")), static_cast<int>(VideoFormat::Square));
    QCOMPARE(static_cast<int>(videoFormatFromRatio("inconnu")), static_cast<int>(VideoFormat::Portrait));
    QCOMPARE(videoRatio(VideoFormat::Landscape), QString("16:9"));

    const auto saved = readFile(landscape, 8000000);
    std::atomic_bool cancel(false);
    const auto cancelled = exportFromWorker(art, t, project, landscape, {}, &cancel, [&](int n) { if (n >= 4) cancel.store(true); });
    QVERIFY(cancelled.contains("annulé"));
    QCOMPARE(readFile(landscape, 8000000), saved);

    const auto blocked = tmp.filePath("Dossier.mp4");
    QVERIFY(QDir().mkdir(blocked));
    const auto notSaved = exportFromWorker(art, silent, silentProject, blocked);
    QVERIFY(notSaved.contains("Impossible d’enregistrer le MP4"));
    QVERIFY(QFileInfo(blocked).isDir());
    QVERIFY(QDir(tmp.path()).entryList({".lectura-video-*"}, QDir::Dirs | QDir::Hidden).isEmpty());
}

void DesktopChecks::audioControls() {
    if (QMediaDevices::defaultAudioOutput().isNull() && !qEnvironmentVariableIsSet("LECTURA_REQUIRE_AUDIO")) QSKIP("Pas de sortie audio.");
    Transport transport;
    bool errored = false;
    connect(&transport, &Transport::audioError, this, [&](const QString &e) { qWarning() << e; errored = true; });
    transport.load(std::make_shared<Track>(tone()));
    transport.play();
    QCOMPARE(transport.state(), Transport::State::Playing);
    QTRY_VERIFY_WITH_TIMEOUT(transport.position() >= 255, 5800);
    transport.pause();
    const double paused = transport.position();
    QTest::qWait(240);
    QCOMPARE(transport.position(), paused);
    transport.seek(1350);
    QCOMPARE(transport.position(), 1350.);
    transport.play();
    QTRY_VERIFY_WITH_TIMEOUT(transport.position() >= 1550, 3800);
    transport.seek(2620);
    QCOMPARE(transport.state(), Transport::State::Playing);
    QTRY_VERIFY_WITH_TIMEOUT((transport.poll(), transport.state() == Transport::State::Finished), 4000);
    QCOMPARE(transport.position(), 3000.);
    // Sortie suivie : changer de sortie (ici une sortie absente, donc la sortie par défaut) garde la lecture et la position.
    transport.seek(400);
    transport.play();
    QTRY_VERIFY_WITH_TIMEOUT(transport.position() >= 500, 3000);
    const double before = transport.position();
    transport.setOutput(QByteArray("absente"));
    QCOMPARE(transport.output(), QByteArray("absente"));
    QCOMPARE(transport.state(), Transport::State::Playing);
    QVERIFY(transport.position() >= before);
    transport.setOutput({});
    transport.refreshOutput();
    QCOMPARE(transport.state(), Transport::State::Playing);
    transport.stop();
    QCOMPARE(transport.position(), 0.);
    QVERIFY(!errored);
}

void DesktopChecks::windowControls() {
    QTemporaryDir tmp;
    auto p = newProject(text); p["titre"] = "Recette Linux"; p["personnageId"] = "moussa";
    p["audio"] = QJsonObject{{"source", "voix"}, {"modeLinux", "muet"}};
    const auto path = tmp.filePath("Test.lectura"); saveProject(path, p);
    Window window(assets); window.openPath(path); window.show();
    QVERIFY(QTest::qWaitForWindowExposed(&window));
    auto *cast = window.findChild<QComboBox *>("cast");
    auto *read = window.findChild<QPushButton *>("playPause");
    auto *stop = window.findChild<QPushButton *>("stop");
    auto *seek = window.findChild<QSlider *>("seek");
    auto *terminal = window.findChild<QTextEdit *>("terminal");
    auto *status = window.findChild<QLabel *>("phase");
    QVERIFY(cast && read && stop && seek && terminal && status);
    QCOMPARE(cast->count(), 7);
    QCOMPARE(cast->currentData().toString(), QString("robot_lectura"));
    QCOMPARE(openProject(path).value("personnageId").toString(), QString("moussa"));
    cast->setCurrentIndex(cast->findData("prisca"));
    QTest::mouseClick(read, Qt::LeftButton);
    QTRY_VERIFY_WITH_TIMEOUT(seek->value() >= 350 && !terminal->toPlainText().isEmpty(), 4000);
    QTest::mouseClick(read, Qt::LeftButton);
    QVERIFY(status->text().contains("EN PAUSE"));
    seek->setValue(seek->maximum());
    QCOMPARE(terminal->toPlainText(), text);
    QTest::mouseClick(stop, Qt::LeftButton);
    QCOMPARE(seek->value(), 0);
    QVERIFY(terminal->toPlainText().isEmpty());
    const auto *content = window.findChild<QWidget *>("sceneContent");
    QVERIFY(content && content->width() > 340);
    QCOMPARE(window.findChild<QWidget *>("characterStage")->accessibleName(), QString("Scène : Prisca"));
    // Panneau de 360 px : à 872 px de large, le centre garde au moins 389 px.
    window.resize(872, 640);
    QTest::qWait(100);
    QVERIFY(content->width() >= 389);
    if (qEnvironmentVariableIsSet("LECTURA_SCREENSHOT")) {
        window.resize(1280, 800);
        seek->setValue(2000);
        QTest::qWait(200);
        QVERIFY(window.grab().save(qEnvironmentVariable("LECTURA_SCREENSHOT"), "PNG"));
    }
}

void DesktopChecks::windowExport() {
    QTemporaryDir tmp;
    auto project = newProject("Un aperçu natif.");
    project["titre"] = "Export depuis le menu";
    project["audio"] = QJsonObject{{"source","voix"}, {"modeLinux","espeak"}};
    const auto input = tmp.filePath("Projet.lectura"), output = tmp.filePath("Scène.mp4");
    saveProject(input, project);
    QCoreApplication::setAttribute(Qt::AA_DontUseNativeDialogs);
    Window window(assets); window.openPath(input); window.show();
    QVERIFY(QTest::qWaitForWindowExposed(&window));
    const auto action = window.findChild<QAction *>("exportMp4");
    const auto seeker = window.findChild<QSlider *>("seek");
    QVERIFY(action && seeker);
    QCOMPARE(seeker->maximum(), 0); // no playback or prepared soundtrack yet
    bool formatSeen = false, saveSeen = false;
    QTimer dialogs;
    int tries = 0;
    connect(&dialogs, &QTimer::timeout, this, [&] {
        ++tries;
        const auto active = QApplication::activeModalWidget();
        if (!active) return;
        if (tries > 80) { if (auto *dialog = qobject_cast<QDialog *>(active)) dialog->reject(); return; }
        if (const auto format = qobject_cast<QInputDialog *>(active)) { formatSeen = true; format->accept(); }
        else if (const auto save = qobject_cast<QFileDialog *>(active)) {
            if (auto *name = save->findChild<QLineEdit *>("fileNameEdit")) {
                name->setText(output); // selectFile() doesn't change the visible, focused editor.
                saveSeen = save->selectedFiles() == QStringList{output};
                if (saveSeen) static_cast<QDialog *>(save)->accept();
            }
        }
    });
    dialogs.start(50);
    action->trigger();
    dialogs.stop();
    QVERIFY(formatSeen && saveSeen);
    QTRY_VERIFY_WITH_TIMEOUT(action->isEnabled(), 12000);
    const auto notice = window.findChild<QLabel *>("notice");
    QVERIFY(notice);
    QVERIFY2(notice->text().contains("Vidéo MP4 enregistrée"), qPrintable(notice->text()));
    QVERIFY(QFileInfo(output).size() > 1000);
    const auto streams = checkVideo(output).value("streams").toArray();
    QCOMPARE(streams.size(), 2);
    QCOMPARE(streams.at(0).toObject().value("codec_name").toString(), QString("h264"));
    QCOMPARE(streams.at(1).toObject().value("codec_name").toString(), QString("aac"));
    QCOMPARE(seeker->maximum(), 0); // Export did not start the player.
}

void DesktopChecks::atlasDirectory() {
    // Normalisation identique à plierRecherche (format.js).
    QCOMPARE(atlasNormalize(QStringLiteral("Œuf, Élève — 2 fois !")), QStringLiteral("oeuf eleve 2 fois"));
    // Un lot, un manifeste : formats, empreintes et nom lié au contenu.
    const QJsonObject fiche{{QStringLiteral("id"), QStringLiteral("a-test")}, {QStringLiteral("nom"), QStringLiteral("Éolienne")},
        {QStringLiteral("description"), QStringLiteral("Moulin à vent")}, {QStringLiteral("classement"), QJsonArray{QStringLiteral("Énergie")}},
        {QStringLiteral("recherche"), atlasNormalize(QStringLiteral("a-test Éolienne Moulin à vent Énergie"))}};
    const QByteArray lot = QJsonDocument(QJsonObject{{QStringLiteral("fiches"), QJsonArray{fiche}}}).toJson(QJsonDocument::Compact);
    const QByteArray lotHash = QCryptographicHash::hash(lot, QCryptographicHash::Sha256).toHex();
    const QJsonObject repertoire{{QStringLiteral("fichier"), QStringLiteral("repertoire-") + QString::fromLatin1(lotHash.left(16)) + QStringLiteral(".json")},
        {QStringLiteral("octets"), qint64(lot.size())}, {QStringLiteral("sha256"), QString::fromLatin1(lotHash)}};
    const QJsonObject lotEntry{{QStringLiteral("n"), 1}, {QStringLiteral("repertoire"), repertoire}};
    const QByteArray index = QJsonDocument(QJsonObject{{QStringLiteral("format"), 1}, {QStringLiteral("total"), 1},
        {QStringLiteral("lots"), QJsonArray{lotEntry}}}).toJson(QJsonDocument::Compact);
    const QString name = QStringLiteral("index-") + QString::fromLatin1(QCryptographicHash::hash(index, QCryptographicHash::Sha256).toHex().left(16)) + QStringLiteral(".json");

    QVector<AtlasLot> lots;
    int total = 0;
    QString error;
    QVERIFY(atlasParseIndex(index, name, &lots, &total, &error));
    QCOMPARE(total, 1);
    QCOMPARE(lots.size(), qsizetype(1));
    QVERIFY(atlasVerify(lot, lots[0].sha256));
    QVERIFY(!atlasVerify(lot + " ", lots[0].sha256));
    QVERIFY(!atlasParseIndex(index, QStringLiteral("index-0000000000000000.json"), &lots, &total, &error));

    QVector<AtlasEntry> entries;
    QVERIFY(atlasParseDirectory(lot, 1, &entries, &error));
    QCOMPARE(entries[0].name, QStringLiteral("Éolienne"));
    QCOMPARE(entries[0].classification, QStringList{QStringLiteral("Énergie")});
    QVERIFY(!atlasParseDirectory(lot, 2, &entries, &error));
    QCOMPARE(atlasSearch(entries, QStringLiteral("eolienne ENERGIE")).size(), qsizetype(1));
    QCOMPARE(atlasSearch(entries, QStringLiteral("éolienne moulin")).size(), qsizetype(1));
    QCOMPARE(atlasSearch(entries, QStringLiteral("solaire")).size(), qsizetype(0));

    QCOMPARE(atlasIndexName(QByteArrayLiteral("export const INDEX_ATLAS = 'index-0123456789abcdef.json';")), QStringLiteral("index-0123456789abcdef.json"));
    QCOMPARE(atlasIndexName(QByteArrayLiteral("export const INDEX_ATLAS = '';")), QString());
}

void DesktopChecks::libraryAndSubtitles() {
    QTemporaryDir tmp;
    const auto folder = tmp.filePath("Projets");
    QDir().mkpath(folder);
    QSettings settings;
    const auto previous = settings.value("library/folder");
    settings.setValue("library/folder", folder);

    // Audio importé, copié à côté du projet : une seule copie tant que la taille ne change pas.
    const auto source = tmp.filePath("voix.wav");
    saveFile(source, tone().wav());
    const auto path = folder + "/Cours 1.lectura";
    auto p = newProject("Premier texte. Deuxième phrase.");
    p["titre"] = "Cours 1";
    const auto kept = storeAudioSidecar(path, source, {});
    QCOMPARE(kept, QString("Cours 1.audio.wav"));
    QCOMPARE(storeAudioSidecar(path, source, kept), kept);
    p["audio"] = QJsonObject{{"source", "fichier"}, {"nomFichier", "voix.wav"}, {"fichierLocal", kept}};
    saveProject(path, p);

    // Duplication : nouveau titre, nouvel identifiant, audio copié, projet d’origine intact.
    const auto copy = duplicateProject(path);
    QCOMPARE(QFileInfo(copy).fileName(), QString("Cours 1 (copie).lectura"));
    const auto copied = openProject(copy);
    QCOMPARE(copied.value("titre").toString(), QString("Cours 1 (copie)"));
    QVERIFY(copied.value("id").toString() != p.value("id").toString());
    QCOMPARE(copied.value("texte").toString(), p.value("texte").toString());
    const auto copiedAudio = copied.value("audio").toObject().value("fichierLocal").toString();
    QCOMPARE(copiedAudio, QString("Cours 1 (copie).audio.wav"));
    QCOMPARE(QFileInfo(folder + "/" + copiedAudio).size(), QFileInfo(source).size());
    QCOMPARE(openProject(path).value("titre").toString(), QString("Cours 1"));

    // Audio absent : la duplication est refusée et ne laisse rien derrière.
    QFile::remove(folder + "/" + kept);
    QVERIFY_EXCEPTION_THROWN(duplicateProject(path), std::runtime_error);
    QCOMPARE(int(QDir(folder).entryList({"*.lectura"}, QDir::Files).size()), 2);

    // Renommage : titre nettoyé, titre vide refusé.
    renameProject(copy, "  Leçon 1  ");
    QCOMPARE(openProject(copy).value("titre").toString(), QString("Leçon 1"));
    QVERIFY_EXCEPTION_THROWN(renameProject(copy, "   "), std::runtime_error);

    // Bibliothèque : liste, recherche sans accents, tri par titre.
    LibraryDialog dialog(nullptr, path);
    auto *rows = dialog.findChild<QListWidget *>("libraryRows");
    auto *search = dialog.findChild<QLineEdit *>("librarySearch");
    auto *order = dialog.findChild<QComboBox *>("libraryOrder");
    QVERIFY(rows && search && order);
    QCOMPARE(rows->count(), 2);
    search->setText("lecon");
    QCOMPARE(rows->count(), 1);
    QVERIFY(rows->item(0)->text().startsWith("Leçon 1"));
    search->setText("introuvable");
    QCOMPARE(rows->count(), 1);
    QVERIFY(rows->item(0)->text().contains("Aucun projet ne correspond"));
    search->clear();
    order->setCurrentIndex(2);
    QCOMPARE(rows->count(), 2);
    QVERIFY(rows->item(0)->text().startsWith("Cours 1\n"));
    dialog.show();
    QVERIFY(QTest::qWaitForWindowExposed(&dialog));
    const auto shots = qEnvironmentVariable("LECTURA_TEST_OUTPUT");
    if (!shots.isEmpty()) QVERIFY(dialog.grab().save(shots + "/bibliotheque.png", "PNG"));
    dialog.close();

    // Sous-titres : import SRT (balises, commande « $ », tri) puis export depuis la piste préparée.
    const auto srt = tmp.filePath("Sous.srt");
    saveFile(srt, QByteArray("1\r\n00:00:01,000 --> 00:00:02,500\r\n<i>Bonjour</i> le monde\r\n\r\n"
                             "2\n00:00:03,000 --> 00:00:04,000\n$ ls\n\n3\n00:00:04,500 --> 00:00:06,000\nFin.\n"));
    {
        Window window(assets);
        window.openPath(srt);
        auto *script = window.findChild<QPlainTextEdit *>("script");
        QVERIFY(script);
        QCOMPARE(script->toPlainText(), QString("Bonjour le monde\n$ ls\nFin."));
    }
    // Une commande « $ » reste dans le texte lu, mais n’est pas écrite dans les sous-titres.
    const auto track = prepare({newProject("Premier texte.\n$ ls -la\nDeuxième phrase."), Source::Silent, {}});
    std::size_t spoken = 0;
    for (const auto &cue : track.cues) spoken += cue.spoken ? 1 : 0;
    QCOMPARE(spoken, std::size_t(2));
    const auto srtBytes = subtitleFile(track, false);
    const auto vttBytes = subtitleFile(track, true);
    QVERIFY(srtBytes.startsWith("1\n00:00:00,"));
    QVERIFY(vttBytes.startsWith("WEBVTT\n\n00:00:00."));
    QVERIFY(!srtBytes.contains("ls -la"));
    QCOMPARE(subtitles::parse(srtBytes.toStdString()).size(), spoken);
    QCOMPARE(subtitles::parse(vttBytes.toStdString()).size(), spoken);

    if (previous.isValid()) settings.setValue("library/folder", previous);
    else settings.remove("library/folder");
}

void DesktopChecks::audioAndWebm() {
    QTemporaryDir tmp;

    // MP3 : LAME 192 kb/s stéréo, 48 kHz, durée de la piste, sans étiquette ni dossier restant.
    const auto mp3 = tmp.filePath("Piste test.mp3");
    exportMp3(tone(), mp3);
    const auto probe = checkVideo(mp3);
    const auto streams = probe.value("streams").toArray();
    QCOMPARE(streams.size(), 1);
    const auto audio = streams.at(0).toObject();
    QCOMPARE(audio.value("codec_name").toString(), QString("mp3"));
    // La voix de test est mono (deux canaux identiques) : 128 kb/s mono, comme Mp3.java.
    QVERIFY(tone().monoContent());
    QCOMPARE(audio.value("channels").toInt(), 1);
    QCOMPARE(audio.value("sample_rate").toString().toInt(), 48000);
    const auto format = probe.value("format").toObject();
    QVERIFY(qAbs(format.value("duration").toString().toDouble() - 3.0) < 0.2);
    QVERIFY(qAbs(format.value("bit_rate").toString().toInt() - 128000) < 16000);
    QCOMPARE(QDir(tmp.path()).entryList(QDir::Files | QDir::Dirs | QDir::Hidden | QDir::NoDotAndDotDot), QStringList{"Piste test.mp3"});

    // Source stéréo (canaux différents) : 192 kb/s stéréo.
    Track stereo = tone();
    for (int i = 0; i < stereo.pcm.size(); i += Track::frameBytes) {
        const auto left = qFromLittleEndian<qint16>(reinterpret_cast<const uchar *>(stereo.pcm.constData() + i));
        qToLittleEndian(qint16(left / 2), stereo.pcm.data() + i + 2);
    }
    QVERIFY(!stereo.monoContent());
    const auto stereoMp3 = tmp.filePath("Stéréo.mp3");
    exportMp3(stereo, stereoMp3);
    const auto stereoProbe = checkVideo(stereoMp3);
    const auto stereoAudio = stereoProbe.value("streams").toArray().at(0).toObject();
    QCOMPARE(stereoAudio.value("channels").toInt(), 2);
    QVERIFY(qAbs(stereoProbe.value("format").toObject().value("bit_rate").toString().toInt() - 192000) < 16000);

    // Piste muette : refus clair, aucun fichier créé.
    Track silent;
    silent.duration = 3000;
    QVERIFY_EXCEPTION_THROWN(exportMp3(silent, tmp.filePath("Muet.mp3")), std::runtime_error);
    QVERIFY(!QFileInfo::exists(tmp.filePath("Muet.mp3")));

    // WebM : même scène et même son que le MP4, conteneur VP9 + Opus.
    const auto original = tmp.filePath("Audio original.wav");
    saveFile(original, tone().wav());
    const auto project = newProject("Bonjour ! Marche vers moi.\n# Exemple de terminal");
    const auto t = prepare({project, Source::File, original});
    const auto art = catalogue(QDir(assets).filePath("characters")).at(0);
    const auto webm = tmp.filePath("Scène.webm");
    VideoOptions options;
    options.webm = true;
    const auto error = exportFromWorker(art, t, project, webm, options);
    QVERIFY2(error.isEmpty(), qPrintable(error));
    const auto video = checkVideo(webm).value("streams").toArray();
    QCOMPARE(video.size(), 2);
    const auto v = video.at(0).toObject(), a = video.at(1).toObject();
    QCOMPARE(v.value("codec_name").toString(), QString("vp9"));
    QCOMPARE(v.value("width").toInt(), 1280);
    QCOMPARE(v.value("height").toInt(), 720);
    QCOMPARE(a.value("codec_name").toString(), QString("opus"));
    QCOMPARE(a.value("sample_rate").toString().toInt(), 48000);
    QCOMPARE(a.value("channels").toInt(), t.monoContent() ? 1 : 2);
}

void DesktopChecks::presentationMode() {
    QTemporaryDir tmp;
    auto p = newProject(text); p["titre"] = "Présentation";
    p["audio"] = QJsonObject{{"source", "voix"}, {"modeLinux", "muet"}};
    const auto path = tmp.filePath("Presentation.lectura"); saveProject(path, p);
    Window window(assets); window.openPath(path); window.show();
    QVERIFY(QTest::qWaitForWindowExposed(&window));
    auto *present = window.findChild<QPushButton *>("presentation");
    auto *rail = window.findChild<QFrame *>("rail");
    auto *panel = window.findChild<QFrame *>("sidePanel");
    auto *stage = window.findChild<Stage *>();
    QVERIFY(present && rail && panel && stage);
    QVERIFY(rail->isVisible() && panel->isVisible());
    // Bouton : la scène reste seule, plein écran ; le bouton revient à « Présenter ».
    present->click();
    QVERIFY(window.presenting());
    QVERIFY(window.windowState().testFlag(Qt::WindowFullScreen));
    QVERIFY(!rail->isVisible() && !panel->isVisible());
    QVERIFY(stage->isVisible());
    QCOMPARE(present->text(), QString("Quitter la présentation"));
    present->click();
    QVERIFY(!window.presenting());
    QVERIFY(rail->isVisible() && panel->isVisible());
    QVERIFY(!window.windowState().testFlag(Qt::WindowFullScreen));
    // F5 entre et sort de la présentation. Les raccourcis de fenêtre exigent une fenêtre active.
    QApplication::setActiveWindow(&window);
    QTest::keyClick(&window, Qt::Key_F5);
    QVERIFY(window.presenting());
    QTest::keyClick(&window, Qt::Key_Escape);
    QVERIFY(!window.presenting());
}

void DesktopChecks::lecturaExchange() {
    // Mêmes exemples que tests/lectura-echange.test.js (Web) : le PC lit les trois, garde ses clés et celles des autres.
    QTemporaryDir tmp;
    const QString dir = LECTURA_TEST_FIXTURES;
    const auto pc = openProject(QDir(dir).filePath("exemple-pc.lectura"));
    QCOMPARE(pc.value("titre").toString(), QString("Exemple PC"));
    QCOMPARE(pc.value("segments").toArray().size(), 2);
    QCOMPARE(pc.value("timing").toString(), QString("sous-titres"));
    QCOMPARE(pc.value("personnageId").toString(), QString("robot_rouge"));
    QCOMPARE(pc.value("terminal").toObject().value("theme").toString(), QString("matrix"));
    QVERIFY(pc.value("texte").toString().contains("# Exemple de terminal"));

    const auto android = openProject(QDir(dir).filePath("exemple-android.lectura"));
    QCOMPARE(android.value("reglages").toObject().value("fond").toString(), QString("#101820"));
    QVERIFY(android.value("reglages").toObject().contains("decisionsHolo"));
    QCOMPARE(android.value("personnageId").toString(), QString("robot_lectura"));
    // Enregistrer puis rouvrir ne change rien, clés inconnues comprises.
    const auto copy = tmp.filePath("copie-android.lectura");
    saveProject(copy, android);
    QVERIFY(openProject(copy) == android);
    // Un projet écrit par le PC garde decor et camera après enregistrement.
    const auto again = tmp.filePath("copie-pc.lectura");
    saveProject(again, pc);
    const auto reopened = openProject(again);
    QVERIFY(reopened.value("decor") == pc.value("decor"));
    QVERIFY(reopened.value("camera") == pc.value("camera"));
    QVERIFY(reopened == pc);
    // Version plus récente que 1 : refus clair, aucun projet ouvert.
    saveFile(tmp.filePath("futur.lectura"), "{\"version\": 2, \"texte\": \"x\"}");
    QVERIFY_EXCEPTION_THROWN(openProject(tmp.filePath("futur.lectura")), std::runtime_error);
}

void DesktopChecks::framing() {
    // Cadrage du projet : taille, zoom et décalages changent la scène ; sans réglage, le personnage reste centré.
    const auto art = catalogue(QDir(assets).filePath("characters")).at(0);
    const auto place = [&](const QJsonObject &camera) {
        auto project = newProject(text);
        project["camera"] = camera;
        const auto track = prepare({project, Source::Silent, {}});
        SceneCanvas canvas(assets);
        canvas.configure(art, track.animation(project));
        return canvas.viewport(QSizeF(640, 360));
    };
    const auto base = place({});
    QVERIFY(!base.isEmpty());
    QVERIFY(std::abs(base.center().x() - 320) < 1e-6);
    QVERIFY(std::abs(place(QJsonObject{{"taille", 100}}).width() - base.width()) < 1e-9);
    // Zoom 50 % : moitié de la taille. Zoom 0 % : ramené à la borne basse, 5 %.
    QVERIFY(std::abs(place(QJsonObject{{"zoom", 50}}).width() - base.width() / 2) < 1e-6);
    QVERIFY(std::abs(place(QJsonObject{{"zoom", 0}}).width() - base.width() * .05) < 1e-6);
    // Décalages extrêmes : collé au bord ; zéro reste centré.
    QVERIFY(std::abs(place(QJsonObject{{"zoom", 50}, {"horizontal", 100}}).right() - 640) < 1e-6);
    QVERIFY(std::abs(place(QJsonObject{{"zoom", 50}, {"horizontal", -100}}).left()) < 1e-6);
    QVERIFY(std::abs(place(QJsonObject{{"zoom", 50}, {"vertical", 100}}).bottom() - 360) < 1e-6);
    QVERIFY(std::abs(place(QJsonObject{{"horizontal", 0}, {"vertical", 0}}).center().y() - 180) < 1e-6);
}

void DesktopChecks::decorLayer() {
    // La couche de perspective est dessinée depuis le projet : le sol change le bas, le mur change le haut.
    const auto art = catalogue(QDir(assets).filePath("characters")).at(0);
    const auto render = [&](const QJsonObject &decor) {
        auto project = newProject(text);
        project["decor"] = decor;
        const auto track = prepare({project, Source::Silent, {}});
        SceneCanvas canvas(assets);
        canvas.configure(art, track.animation(project));
        canvas.frame(1500, .5, false, 0);
        QImage image(320, 480, QImage::Format_ARGB32_Premultiplied);
        image.fill(Qt::black);
        QPainter painter(&image);
        canvas.paint(painter, QSizeF(320, 480));
        painter.end();
        return image;
    };
    const auto base = render({});
    const auto floor = render(QJsonObject{{"sol", "#00ff00"}});
    const auto wall = render(QJsonObject{{"mur", "#ff0000"}});
    QVERIFY(base.pixelColor(4, 470) != floor.pixelColor(4, 470));
    QCOMPARE(base.pixelColor(4, 3), floor.pixelColor(4, 3));
    QVERIFY(base.pixelColor(4, 3) != wall.pixelColor(4, 3));
    QVERIFY(!base.isNull() && base.pixelColor(160, 240) != QColor(Qt::black));
}

void DesktopChecks::terminalThemes() {
    // Rendu : « $ » en couleur d’invite, la commande en couleur de commande, le commentaire, la parole.
    QTextDocument document;
    QTextCursor cursor(&document);
    const auto look = terminalLookFor("matrix");
    const QString text = QStringLiteral("$ ls\n# note\nBonjour");
    appendTranscript(cursor, text, 0, text.size(), look);
    const auto colorAt = [&](int position) {
        QTextCursor probe(&document);
        probe.setPosition(position);
        probe.movePosition(QTextCursor::Right, QTextCursor::KeepAnchor);
        return probe.charFormat().foreground().color();
    };
    QCOMPARE(colorAt(0), QColor("#39ff14"));
    QCOMPARE(colorAt(2), QColor("#d4ffd8"));
    QCOMPARE(colorAt(5), QColor("#4f9a58"));
    QCOMPARE(colorAt(12), QColor("#8dff98"));
    QCOMPARE(terminalThemeIds().size(), 4);
    QCOMPARE(terminalLookFor("inconnu").bg, QColor("#13131a"));

    // Fenêtre : le choix Matrix colore le terminal et la barre sans changer les données du projet.
    QTemporaryDir tmp;
    auto p = newProject(text); p["titre"] = "Terminal";
    p["audio"] = QJsonObject{{"source", "voix"}, {"modeLinux", "muet"}};
    const auto path = tmp.filePath("Terminal.lectura"); saveProject(path, p);
    Window window(assets); window.openPath(path); window.show();
    QVERIFY(QTest::qWaitForWindowExposed(&window));
    auto *box = window.findChild<QComboBox *>("terminalTheme");
    auto *terminalView = window.findChild<QTextEdit *>("terminal");
    QVERIFY(box && terminalView);
    box->setCurrentIndex(box->findData("matrix"));
    QVERIFY(terminalView->styleSheet().contains("#020a03"));
    QVERIFY(window.findChild<QFrame *>("console")->styleSheet().contains("#06150a"));
    QCOMPARE(openProject(path).value("terminal").toObject().value("theme").toString(), QString("sombre"));

    // Police, taille et titre du terminal, comme Android : police JetBrains Mono (fournie) ou système, taille 12–40 px.
    QCOMPARE(clampTerminalSize(5), 12);
    QCOMPARE(clampTerminalSize(99), 40);
    QCOMPARE(terminalFontIds().size(), 2);
    auto *font = window.findChild<QComboBox *>("terminalFont");
    auto *size = window.findChild<QSpinBox *>("terminalSize");
    auto *title = window.findChild<QLineEdit *>("terminalTitle");
    auto *preview = window.findChild<QLabel *>("terminalPreview");
    auto *consoleTitle = window.findChild<QLabel *>("consoleTitle");
    QVERIFY(font && size && title && preview && consoleTitle);
    QVERIFY2(QFontDatabase::hasFamily("JetBrains Mono"), "La police JetBrains Mono doit être chargée depuis les ressources.");
    QCOMPARE(terminalView->font().family(), QString("JetBrains Mono"));
    QCOMPARE(terminalView->font().pixelSize(), 18);
    size->setValue(30);
    QCOMPARE(terminalView->font().pixelSize(), 30);
    font->setCurrentIndex(font->findText("Système"));
    QVERIFY(terminalView->font().family() != QString("JetBrains Mono"));
    QVERIFY(preview->font().pixelSize() == 30 && preview->text().contains("Bonjour, Lectura."));
    // Titre du terminal : global (QSettings), affiché dans la barre du terminal ; saisie utilisateur seulement.
    QSettings().remove("terminal/titre");
    QVERIFY(consoleTitle->isHidden());
    title->setText("Scène du soir");
    QVERIFY(consoleTitle->isHidden());
    title->textEdited("Scène du soir");
    QVERIFY(!consoleTitle->isHidden());
    QCOMPARE(consoleTitle->text(), QString("Scène du soir"));
    QCOMPARE(QSettings().value("terminal/titre").toString(), QString("Scène du soir"));
    QSettings().remove("terminal/titre");
}

void DesktopChecks::mediaLibrary() {
    QTemporaryDir tmp;
    QSettings().remove("exports/recent");
    const auto video = tmp.filePath("Scène.mp4"), sound = tmp.filePath("Voix.mp3");
    saveFile(video, QByteArray("vidéo"));
    saveFile(sound, QByteArray("son"));
    rememberExport(video);
    rememberExport(sound);
    // Un export disparu n’apparaît pas.
    saveFile(tmp.filePath("Fantôme.webm"), QByteArray("x"));
    rememberExport(tmp.filePath("Fantôme.webm"));
    QFile::remove(tmp.filePath("Fantôme.webm"));
    QCOMPARE(rememberedExports().size(), 2);

    MediaDialog dialog;
    QCOMPARE(dialog.rowCount(), 2);
    dialog.setFilter(1);
    QCOMPARE(dialog.rowCount(), 1);
    QCOMPARE(QFileInfo(dialog.pathAt(0)).fileName(), QString("Scène.mp4"));
    dialog.setFilter(2);
    QCOMPARE(dialog.rowCount(), 1);
    QCOMPARE(QFileInfo(dialog.pathAt(0)).fileName(), QString("Voix.mp3"));
    dialog.setFilter(0);
    QCOMPARE(dialog.rowCount(), 2);

    const auto rowOf = [&](const QString &name) {
        for (int row = 0; row < dialog.rowCount(); ++row) {
            if (QFileInfo(dialog.pathAt(row)).fileName() == name) return row;
        }
        return -1;
    };
    // Renommer : le fichier change de nom ; un nom déjà pris donne « (2) », jamais d’écrasement.
    saveFile(tmp.filePath("Autre.mp4"), QByteArray("autre"));
    QVERIFY(dialog.renameRow(rowOf("Scène.mp4"), "Leçon 1"));
    QVERIFY(QFile::exists(tmp.filePath("Leçon 1.mp4")));
    QVERIFY(!QFile::exists(video));
    QVERIFY(dialog.renameRow(rowOf("Leçon 1.mp4"), "Autre"));
    QVERIFY(QFile::exists(tmp.filePath("Autre (2).mp4")));
    QFile kept(tmp.filePath("Autre.mp4"));
    QVERIFY(kept.open(QIODevice::ReadOnly));
    QCOMPARE(kept.readAll(), QByteArray("autre"));
    // Retirer : la ligne disparaît, le fichier reste.
    const int before = dialog.rowCount();
    dialog.forgetRow(rowOf("Autre (2).mp4"));
    QCOMPARE(dialog.rowCount(), before - 1);
    QVERIFY(QFile::exists(tmp.filePath("Autre (2).mp4")));
    QSettings().remove("exports/recent");

    // Fenêtre : le bouton est dans la section Export.
    auto p = newProject(text); p["titre"] = "Médiathèque";
    p["audio"] = QJsonObject{{"source", "voix"}, {"modeLinux", "muet"}};
    const auto path = tmp.filePath("Mediatheque.lectura"); saveProject(path, p);
    Window window(assets); window.openPath(path); window.show();
    QVERIFY(QTest::qWaitForWindowExposed(&window));
    QVERIFY(window.findChild<QPushButton *>("mediaButton") != nullptr);
}

// Serveur HTTP minimal de la recette : index, ZIP avec reprise (206), coupure après N octets, ou refus de la reprise (200).
struct AtlasServer {
    QByteArray index, pack, config;  // config : configuration Piper servie pour « *.onnx.json » (sinon index)
    QMap<QString, QByteArray> files;  // fichiers nommés par chemin (prioritaires sur index et pack)
    qint64 cutAfter = -1;     // première réponse du ZIP seulement : coupée après N octets du corps
    bool honourRange = true;  // false : la réponse ignore « Range » et renvoie 200 complet
    bool refuseRange = false; // true : toute requête « Range » du ZIP reçoit 416, comme un serveur qui refuse la reprise
    bool redirectPack = false;  // true : le ZIP est d’abord redirigé (302) vers un autre chemin, comme GitHub Releases
    QStringList ranges;       // valeurs « Range » reçues, par exemple « 20000- »
    int packResponses = 0;
    QTcpServer server;
    AtlasServer() {
        QObject::connect(&server, &QTcpServer::newConnection, &server, [this] {
            auto *socket = server.nextPendingConnection();
            socket->setParent(&server);
            QObject::connect(socket, &QTcpSocket::readyRead, socket, [this, socket] { serve(socket); });
        });
        server.listen(QHostAddress::LocalHost);
    }
    QString url(const QString &path) const { return QStringLiteral("http://127.0.0.1:%1%2").arg(server.serverPort()).arg(path); }
    void serve(QTcpSocket *socket) {
        const auto request = QString::fromLatin1(socket->readAll());
        if (!request.contains(QStringLiteral("\r\n\r\n"))) return;
        const auto lines = request.split(QStringLiteral("\r\n"));
        const auto path = lines.value(0).section(' ', 1, 1);
        qint64 start = 0;
        bool ranged = false;
        for (const auto &line : lines) {
            if (line.startsWith(QStringLiteral("Range: bytes="), Qt::CaseInsensitive)) {
                const auto spec = line.mid(QStringLiteral("Range: bytes=").size());
                ranges << spec;
                ranged = true;
                if (honourRange) start = spec.section('-', 0, 0).toLongLong();
            }
        }
        QByteArray body, head;
        if (files.contains(path)) {
            body = files.value(path);
            head = "HTTP/1.1 200 OK\r\n";
        } else if (path.endsWith(QStringLiteral(".onnx.json")) && !config.isEmpty()) {
            body = config;
            head = "HTTP/1.1 200 OK\r\n";
        } else if (path.endsWith(QStringLiteral(".json"))) {
            body = index;
            head = "HTTP/1.1 200 OK\r\n";
        } else if (redirectPack && path.startsWith(QStringLiteral("/releases/"))) {
            socket->write(QByteArrayLiteral("HTTP/1.1 302 Found\r\nLocation: ") + url(QStringLiteral("/objects/pack.zip")).toLatin1()
                + QByteArrayLiteral("\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"));
            socket->disconnectFromHost();
            return;
        } else {
            if (ranged && refuseRange) {
                socket->write(QByteArrayLiteral("HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */")
                    + QByteArray::number(qint64(pack.size())) + QByteArrayLiteral("\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"));
                socket->disconnectFromHost();
                return;
            }
            const auto first = packResponses++ == 0;
            qint64 send = pack.size() - start;
            if (start > 0) head = QStringLiteral("HTTP/1.1 206 Partial Content\r\nContent-Range: bytes %1-%2/%3\r\n")
                .arg(start).arg(pack.size() - 1).arg(pack.size()).toLatin1();
            else head = "HTTP/1.1 200 OK\r\n";
            body = pack.mid(start);
            head += QStringLiteral("Content-Length: %1\r\n").arg(send).toLatin1();
            if (first && cutAfter >= 0) {
                socket->write(head + "Connection: close\r\n\r\n" + body.left(cutAfter));
                socket->disconnectFromHost();
                return;
            }
        }
        socket->write(head + QByteArray("Connection: close\r\n\r\n") + body);
        socket->disconnectFromHost();
    }
};

void DesktopChecks::hdVoiceCatalogue() {
    // Liste et catalogue des voix Lectura HD : mêmes voix et mêmes noms que sur Android, entrée vérifiée avant tout téléchargement.
    // Gilles retiré du PC : licence de la base Ryan (CC BY-NC-SA 4.0) à vérifier avant toute réintégration.
    QCOMPARE(hdVoices().size(), 10);
    QCOMPARE(hdVoices().at(0).id, QStringLiteral("siwis"));
    QCOMPARE(hdVoices().at(1).id, QStringLiteral("tom"));
    QCOMPARE(hdVoices().at(2).id, QStringLiteral("kokoro-siwis"));
    QCOMPARE(hdVoices().at(2).name, QStringLiteral("Siwis · F · Kokoro"));
    QCOMPARE(hdVoiceById(QStringLiteral("mls_m3"))->speaker, 5);
    QVERIFY(!hdVoiceById(QStringLiteral("gilles")));
    const auto hash = QString(64, QLatin1Char('a'));
    const auto entry = [](const QString &id, const QString &model, const QString &digest, qint64 bytes) {
        return QJsonObject{{"id", id}, {"nom", id}, {"config", model + ".onnx.json"},
            {"parts", QJsonArray{QJsonObject{{"fichier", model + ".onnx"}, {"taille", double(bytes)}, {"sha256", digest}}}}};
    };
    const auto big = qint64(63000000);
    const auto index = [](const QJsonArray &voices) { return QJsonDocument(QJsonObject{{"voix", voices}}).toJson(); };
    const auto parsed = parseHdIndex(index({entry("tom", "tom", hash, big), entry("mls_f1", "mls", hash, big), entry("inconnue", "x", hash, big)}));
    QCOMPARE(parsed.size(), 2);  // une voix inconnue est ignorée
    QCOMPARE(parsed.at(0).model.bytes, qint64(63000000));
    QCOMPARE(parsed.at(0).model.sha256.size(), 32);
    QCOMPARE(parsed.at(1).model.name, QStringLiteral("mls.onnx"));
    // Refus : sans empreinte, empreinte courte, fichier qui ne correspond pas, taille hors limites, catalogue vide.
    QVERIFY_EXCEPTION_THROWN(parseHdIndex(index({entry("tom", "tom", QString(), big)})), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(parseHdIndex(index({entry("tom", "tom", QString(10, QLatin1Char('a')), big)})), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(parseHdIndex(index({entry("tom", "autre", hash, big)})), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(parseHdIndex(index({entry("tom", "tom", hash, 4096)})), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(parseHdIndex(index({})), std::runtime_error);
    // Configuration : table des phonèmes, taux et réglages d’inférence obligatoires.
    QVERIFY_EXCEPTION_THROWN(readHdConfig("{}"), std::runtime_error);
    QCOMPARE(readHdConfig(R"({"audio":{"sample_rate":22050},"phoneme_id_map":{"_":[0]},"inference":{"noise_scale":0.667}})")
        .value("audio").toObject().value("sample_rate").toInt(), 22050);
}

void DesktopChecks::hdVoiceDownload() {
    // Voix Piper : catalogue, configuration, modèle avec coupure et reprise 206, SHA-256 ; empreinte fausse refusée.
    QTemporaryDir tmp;
    QByteArray model(1536 * 1024, '\0');
    for (int i = 0; i < model.size(); ++i) model[i] = char((i * 17 + i / 13) % 251);
    const auto sha = QCryptographicHash::hash(model, QCryptographicHash::Sha256);
    const auto hex = QString::fromLatin1(sha.toHex());
    const auto entry = [&](const QString &id, const QString &name, const QString &digest) {
        return QJsonObject{{"id", id}, {"nom", id}, {"config", name + ".onnx.json"},
            {"parts", QJsonArray{QJsonObject{{"fichier", name + ".onnx"}, {"taille", double(model.size())}, {"sha256", digest}}}}};
    };
    AtlasServer server;
    server.pack = model;
    server.config = QByteArray(R"({"audio":{"sample_rate":22050},"phoneme_id_map":{"_":[0]},"inference":{"noise_scale":0.667,"length_scale":1,"noise_w":0.8},"num_speakers":6})");
    server.index = QJsonDocument(QJsonObject{{"voix", QJsonArray{entry("mls_f1", "mls", hex), entry("tom", "tom", QString(64, QLatin1Char('0')))}}}).toJson();
    qputenv("no_proxy", "127.0.0.1,localhost");
    qputenv("LECTURA_TEST_HD_BASE", server.url(QStringLiteral("/")).toUtf8());
    const auto mls = hdModelFile(QStringLiteral("mls"));
    QVERIFY(!hdVoiceInstalled(*hdVoiceById(QStringLiteral("mls_f1"))));
    // Première tentative coupée : le partiel reste, rien n’est rangé.
    server.cutAfter = 20000;
    auto *first = new HdVoiceDownload(*hdVoiceById(QStringLiteral("mls_f1")));
    QSignalSpy interrupted(first, &HdVoiceDownload::finished);
    first->start();
    QTRY_COMPARE_WITH_TIMEOUT(interrupted.count(), 1, 15000);
    QVERIFY(!interrupted.at(0).at(0).toBool());
    QVERIFY(!QFile::exists(mls));
    QVERIFY(QFileInfo::exists(mls + QStringLiteral(".part")));
    first->deleteLater();
    // Reprise : Range depuis 20000, SHA-256 vérifié, configuration et modèle rangés.
    server.cutAfter = -1;
    auto *second = new HdVoiceDownload(*hdVoiceById(QStringLiteral("mls_f1")));
    QSignalSpy done(second, &HdVoiceDownload::finished);
    second->start();
    QTRY_COMPARE_WITH_TIMEOUT(done.count(), 1, 15000);
    QVERIFY2(done.at(0).at(0).toBool(), qPrintable(done.at(0).at(1).toString()));
    QCOMPARE(server.ranges.last(), QStringLiteral("20000-"));
    QCOMPARE(sha256Hex(mls), hex);
    QVERIFY(!QFile::exists(mls + QStringLiteral(".part")));
    QVERIFY(hdVoiceInstalled(*hdVoiceById(QStringLiteral("mls_f1"))));
    QCOMPARE(hdSampleRate(*hdVoiceById(QStringLiteral("mls_f1"))), 22050);
    second->deleteLater();
    // Empreinte fausse (catalogue) : rien n’est rangé pour « tom ».
    auto *bad = new HdVoiceDownload(*hdVoiceById(QStringLiteral("tom")));
    QSignalSpy refused(bad, &HdVoiceDownload::finished);
    bad->start();
    QTRY_COMPARE_WITH_TIMEOUT(refused.count(), 1, 15000);
    QVERIFY(!refused.at(0).at(0).toBool());
    QVERIFY(!QFile::exists(hdModelFile(QStringLiteral("tom"))));
    QVERIFY(!hdVoiceInstalled(*hdVoiceById(QStringLiteral("tom"))));
    bad->deleteLater();
    qputenv("LECTURA_TEST_HD_BASE", QByteArray());  // vide : adresse réelle
}

// Lot 1 : préréglages de lisibilité, bornes et nom du préréglage correspondant.
void DesktopChecks::readingLook() {
    QCOMPARE(lectura::readingPresets(), (QStringList{"Confort", "Standard", "Compact"}));
    QCOMPARE(lectura::readingNameFor(lectura::readingPreset("Compact")), QString("Compact"));
    QCOMPARE(lectura::readingNameFor(lectura::readingPreset("Inconnu")), QString("Standard"));
    const auto clamped = lectura::readingClamp({9.0, 99.0, 500, 10});
    QCOMPARE(clamped.letter, 2.0);
    QCOMPARE(clamped.word, 8.0);
    QCOMPARE(clamped.line, 200);
    QCOMPARE(clamped.margin, 60);
    QCOMPARE(lectura::readingNameFor(clamped), QString("Personnalisé"));
}

void DesktopChecks::releaseParsing() {
    // Versions du PC : seules les publications « linux-v… » complètes (brouillon exclu, .deb et .sha256 requis) sont proposées.
    const auto asset = [](const QString &name, qint64 size, const QString &url) {
        return QJsonObject{{"name", name}, {"size", double(size)}, {"browser_download_url", url}};
    };
    const QString base = QStringLiteral("https://example.test/");
    const auto releases = QJsonArray{
        QJsonObject{{"tag_name", "v1.2.3"}, {"draft", false}, {"prerelease", false}, {"assets", QJsonArray{}}},
        QJsonObject{{"tag_name", "linux-v1.2.1-2"}, {"draft", false}, {"prerelease", true}, {"assets", QJsonArray{
            asset("lectura_1.2.1-2_amd64.deb", 1000, base + "a.deb"), asset("lectura_1.2.1-2_amd64.deb.sha256", 90, base + "a.sha")}}},
        QJsonObject{{"tag_name", "linux-v1.2.1-3"}, {"draft", true}, {"prerelease", true}, {"assets", QJsonArray{
            asset("lectura_1.2.1-3_amd64.deb", 1000, base + "b.deb"), asset("lectura_1.2.1-3_amd64.deb.sha256", 90, base + "b.sha")}}},
        QJsonObject{{"tag_name", "linux-v1.2.1-4"}, {"draft", false}, {"prerelease", true}, {"assets", QJsonArray{
            asset("lectura_1.2.1-4_amd64.deb", 1000, base + "c.deb")}}},
    };
    const auto parsed = parseLinuxReleases(QJsonDocument(releases).toJson(), QStringLiteral("amd64"));
    QCOMPARE(parsed.size(), 1);
    QCOMPARE(parsed.at(0).version, QStringLiteral("1.2.1-2"));
    QCOMPARE(parsed.at(0).debName, QStringLiteral("lectura_1.2.1-2_amd64.deb"));
    QCOMPARE(parsed.at(0).debBytes, qint64(1000));
    QVERIFY(parsed.at(0).prerelease);
    QVERIFY(parseLinuxReleases(QJsonDocument(releases).toJson(), QStringLiteral("arm64")).isEmpty());
    QVERIFY_EXCEPTION_THROWN(parseLinuxReleases("{}", QStringLiteral("amd64")), std::runtime_error);
    // Comparaison : la révision compte, 10 est après 9, une version mal formée est la plus ancienne.
    QVERIFY(packageVersion().startsWith(QStringLiteral("1.2.1-")));
    QCOMPARE(compareVersions(QStringLiteral("1.2.1-3"), QStringLiteral("1.2.1-2")), 1);
    QCOMPARE(compareVersions(QStringLiteral("1.2.1-10"), QStringLiteral("1.2.1-9")), 1);
    QCOMPARE(compareVersions(QStringLiteral("1.2.2-1"), QStringLiteral("1.2.1-9")), 1);
    QCOMPARE(compareVersions(QStringLiteral("1.2.1-2"), QStringLiteral("1.2.1-2")), 0);
    QCOMPARE(compareVersions(QStringLiteral("bon"), QStringLiteral("1.2.1-2")), -1);
    // Empreinte : format « sha  nom », astérisque du mode binaire accepté, nom absent refusé.
    const auto hash = QString(64, QLatin1Char('c'));
    QCOMPARE(parseChecksum((hash + "  lectura_1.2.1-2_amd64.deb\n").toLatin1(), QStringLiteral("lectura_1.2.1-2_amd64.deb")).toHex(), hash.toLatin1());
    QCOMPARE(parseChecksum((hash + " *lectura_1.2.1-2_amd64.deb\n").toLatin1(), QStringLiteral("lectura_1.2.1-2_amd64.deb")).size(), 32);
    QVERIFY_EXCEPTION_THROWN(parseChecksum((hash + "  autre.deb\n").toLatin1(), QStringLiteral("lectura_1.2.1-2_amd64.deb")), std::runtime_error);
}

void DesktopChecks::updateDownload() {
    // Mise à jour : recherche sur demande, téléchargement avec SHA-256, installation par pkexec (programme factice ici).
    if (QSysInfo::currentCpuArchitecture() != QStringLiteral("x86_64")) QSKIP("Paquet amd64 seulement.");
    QTemporaryDir tmp;
    QByteArray deb(300 * 1024, '\0');
    for (int i = 0; i < deb.size(); ++i) deb[i] = char((i * 31 + i / 7) % 253);
    // Version plus récente que toute révision réelle du paquet, pour ne pas dépendre de PACKAGE_REVISION.
    const auto name = QStringLiteral("lectura_99.0.0-1_amd64.deb");
    const auto hex = QString::fromLatin1(QCryptographicHash::hash(deb, QCryptographicHash::Sha256).toHex());
    AtlasServer server;
    server.files.insert(QStringLiteral("/download/") + name, deb);
    server.files.insert(QStringLiteral("/download/") + name + QStringLiteral(".sha256"), (hex + QStringLiteral("  ") + name + QStringLiteral("\n")).toUtf8());
    const auto releases = QJsonArray{QJsonObject{{"tag_name", "linux-v99.0.0-1"}, {"draft", false}, {"prerelease", true}, {"assets", QJsonArray{
        QJsonObject{{"name", name}, {"size", double(deb.size())}, {"browser_download_url", server.url(QStringLiteral("/download/") + name)}},
        QJsonObject{{"name", name + QStringLiteral(".sha256")}, {"size", 90}, {"browser_download_url", server.url(QStringLiteral("/download/") + name + QStringLiteral(".sha256"))}}}}}};
    server.files.insert(QStringLiteral("/releases.json"), QJsonDocument(releases).toJson());
    // Programme factice : enregistre ses arguments et réussit.
    const auto args = tmp.filePath("args.txt"), script = tmp.filePath("pkexec.sh");
    { QFile file(script); QVERIFY(file.open(QIODevice::WriteOnly)); file.write("#!/bin/sh\nprintf '%s\\n' \"$@\" > \"" + QFile::encodeName(args) + "\"\nexit 0\n"); }
    QVERIFY(QFile::setPermissions(script, QFileDevice::ReadOwner | QFileDevice::WriteOwner | QFileDevice::ExeOwner));
    qputenv("no_proxy", "127.0.0.1,localhost");
    qputenv("LECTURA_TEST_UPDATE_API", server.url(QStringLiteral("/releases.json")).toUtf8());
    qputenv("LECTURA_TEST_PKEXEC", QFile::encodeName(script));
    Updater updater;
    QSignalSpy checked(&updater, &Updater::checked);
    updater.check();
    QTRY_COMPARE_WITH_TIMEOUT(checked.count(), 1, 15000);
    QVERIFY(checked.at(0).at(0).toBool());
    QVERIFY(checked.at(0).at(1).toString().contains(QStringLiteral("99.0.0-1")));
    // Installation : téléchargement, vérification, pkexec apt-get install -y <paquet>, paquet supprimé.
    QSignalSpy done(&updater, &Updater::finished);
    updater.install();
    QTRY_COMPARE_WITH_TIMEOUT(done.count(), 1, 20000);
    QVERIFY2(done.at(0).at(0).toBool(), qPrintable(done.at(0).at(1).toString()));
    const auto recorded = QString::fromUtf8(readFile(args, 4096)).split(QLatin1Char('\n'));
    QCOMPARE(recorded.value(0), QStringLiteral("apt-get"));
    QCOMPARE(recorded.value(1), QStringLiteral("install"));
    QCOMPARE(recorded.value(2), QStringLiteral("-y"));
    QVERIFY(recorded.value(3).endsWith(QStringLiteral("/updates/") + name));
    QVERIFY(!QFile::exists(recorded.value(3)));
    // Empreinte fausse : rien n’est installé.
    QFile::remove(args);
    server.files.insert(QStringLiteral("/download/") + name + QStringLiteral(".sha256"), (QString(64, QLatin1Char('0')) + QStringLiteral("  ") + name).toUtf8());
    QSignalSpy refused(&updater, &Updater::finished);
    updater.check();
    QTRY_COMPARE_WITH_TIMEOUT(checked.count(), 2, 15000);
    updater.install();
    QTRY_COMPARE_WITH_TIMEOUT(refused.count(), 1, 20000);
    QVERIFY(!refused.at(0).at(0).toBool());
    QVERIFY(!QFile::exists(args));
    QVERIFY(!updater.busy());
    qputenv("LECTURA_TEST_UPDATE_API", QByteArray());
    qputenv("LECTURA_TEST_PKEXEC", QByteArray());
}

void DesktopChecks::atlasPacks() {
    QTemporaryDir tmp;
    const QByteArray zip("contenu du pack");
    const auto sha = QString::fromLatin1(QCryptographicHash::hash(zip, QCryptographicHash::Sha256).toHex());
    const QString url = QStringLiteral("https://github.com/initDV/atlas/releases/download/v0.7.2/001-processeur-0.7.2.zip");
    const auto entry = [&](const QString &slug, const QString &version, const QString &hash, qint64 size) {
        return QJsonObject{{"domain_id", "processeur"}, {"slug", slug}, {"title_fr", "Processeur"}, {"version", version},
            {"url", url}, {"sha256", hash}, {"size_bytes", size}, {"hologram_count", 100}};
    };
    const auto index = [](const QJsonArray &packs, int schema = 1) {
        return QJsonDocument(QJsonObject{{"schema_version", schema}, {"packs", packs}}).toJson();
    };
    QVector<AtlasPack> packs;
    QString error;
    QVERIFY(parseAtlasPacks(index({entry("001-processeur", "0.7.2", sha, zip.size())}), &packs, &error));
    QCOMPARE(packs.size(), 1);
    QCOMPARE(packs.at(0).version, QString("0.7.2"));
    QCOMPARE(packs.at(0).count, 100);
    // Index publié (initDV/atlas v0.7.5) : même forme que la release, avec les champs que l’application ignore (file, icon, catalog, miniatures).
    const QByteArray published = R"JSON({"schema_version": 1, "packs": [
 {"domain_id": "processor", "slug": "001-processeur", "title_fr": "Processeur", "version": "0.7.2",
  "file": "001-processeur-v0.7.2.zip", "url": "https://github.com/initDV/atlas/releases/latest/download/001-processeur-latest.zip",
  "size_bytes": 304970, "sha256": "0e325c5ea63b3c9aa2dc884702db0cd4abddcd6c7890adc44dce114ddc7cf11d", "hologram_count": 100,
  "icon": {"url": "https://github.com/initDV/atlas/releases/latest/download/icon-001-processeur.svg", "size_bytes": 525, "sha256": "d8e59b332c33a2384aee4ab72e9c480f97506c2a6e9fbc81b573884b40ca660b"},
  "catalog": {"url": "https://github.com/initDV/atlas/releases/latest/download/001-processeur-catalog.json", "size_bytes": 17391, "sha256": "372b910fb3d07a574ef7a6ac32437de0fa7bf1198065718cf733724ab0834ac9"},
  "miniatures": {"url": "https://github.com/initDV/atlas/releases/latest/download/miniatures-001-processeur.zip", "size_bytes": 519324, "sha256": "da76ea7ca47bd452310784e28946999dec3e9a034dc77a0edbc7e59092381da4"},
  "access": "free", "price_label": ""},
 {"domain_id": "computer-science", "slug": "003-informatique", "title_fr": "Informatique", "version": "0.2.0",
  "file": "003-informatique-v0.2.0.zip", "url": "https://github.com/initDV/atlas/releases/latest/download/003-informatique-latest.zip",
  "size_bytes": 255479, "sha256": "2809488474e989934223dee9abd7c98f7769367840d921587cee3810ccaff155", "hologram_count": 100,
  "icon": {"url": "https://github.com/initDV/atlas/releases/latest/download/icon-003-informatique.svg", "size_bytes": 519, "sha256": "876066a5fca9d4448468925a3fd56a9893e325007176718e849464d444aca2c3"},
  "catalog": {"url": "https://github.com/initDV/atlas/releases/latest/download/003-informatique-catalog.json", "size_bytes": 15971, "sha256": "77c3f26b62d57f828dde4b32cad453ca8adbaab3783dc1bcfe44059ca0ef219a"},
  "miniatures": {"url": "https://github.com/initDV/atlas/releases/latest/download/miniatures-003-informatique.zip", "size_bytes": 369997, "sha256": "7c34090a8173c0fec8524ea8aea944e05ea6244c8bff7f5167681373d23bfbbf"},
  "access": "free", "price_label": ""}
]})JSON";
    QVector<AtlasPack> published_packs;
    QVERIFY(parseAtlasPacks(published, &published_packs, &error));
    QCOMPARE(published_packs.size(), 2);
    QCOMPARE(published_packs.at(0).domainId, QStringLiteral("processor"));
    QCOMPARE(published_packs.at(1).domainId, QStringLiteral("computer-science"));
    QCOMPARE(published_packs.at(1).size, qint64(255479));
    QVERIFY(published_packs.at(0).url.startsWith(QStringLiteral("https://github.com/initDV/atlas/releases/")));
    // Une entrée invalide refuse l’index entier : empreinte courte, taille nulle, schéma inconnu, slug répété.
    QVERIFY(!parseAtlasPacks(index({entry("001-processeur", "0.7.2", "ABC", 5)}), &packs, &error));
    QVERIFY(!parseAtlasPacks(index({entry("001-processeur", "0.7.2", sha, 0)}), &packs, &error));
    QVERIFY(!parseAtlasPacks(index({entry("001-processeur", "0.7.2", sha, zip.size())}, 2), &packs, &error));
    QVERIFY(!parseAtlasPacks(index({entry("001-processeur", "0.7.2", sha, zip.size()), entry("001-processeur", "0.7.3", sha, zip.size())}), &packs, &error));
    QVERIFY(!error.isEmpty());

    // Versions : comparaison nombre par nombre (0.7.10 est plus récent que 0.7.2).
    QCOMPARE(compareAtlasVersions("0.7.2", "0.7.10"), -1);
    QCOMPARE(compareAtlasVersions("0.10.0", "0.9.9"), 1);
    QCOMPARE(compareAtlasVersions("1.2", "1.2.0"), 0);

    // Installation : vérifiée, puis une seule version par domaine.
    const auto root = tmp.filePath("atlas");
    const auto part = tmp.filePath("telechargement.zip.part");
    saveFile(part, zip);
    QVERIFY(installAtlasPack(root, packs.at(0), part, &error));
    QVERIFY(!QFile::exists(part));
    QCOMPARE(installedAtlasVersion(root, "processeur"), QString("0.7.2"));
    AtlasPack next = packs.at(0);
    next.version = "0.7.3";
    saveFile(part, zip);
    QVERIFY(installAtlasPack(root, next, part, &error));
    QCOMPARE(installedAtlasVersion(root, "processeur"), QString("0.7.3"));
    QVERIFY(!QFile::exists(QDir(root).filePath("processeur/0.7.2.zip")));
    // Empreinte fausse : fichier refusé et supprimé, version installée inchangée.
    AtlasPack bad = next;
    bad.version = "0.7.4";
    bad.sha256 = QString(64, '0');
    saveFile(part, zip);
    QVERIFY(!installAtlasPack(root, bad, part, &error));
    QVERIFY(!QFile::exists(part));
    QCOMPARE(installedAtlasVersion(root, "processeur"), QString("0.7.3"));

    // Reprise : 206 seulement si la plage commence là où le fichier s’arrête ; 200 repart de zéro.
    QVERIFY(resumeAction(206, 5, 100, "bytes 5-99/100") == ResumeAction::Append);
    QVERIFY(resumeAction(206, 5, 100, "bytes 0-99/100") == ResumeAction::Fail);
    QVERIFY(resumeAction(200, 5, 100, "") == ResumeAction::Replace);
    QVERIFY(resumeAction(416, 100, 100, "") == ResumeAction::Complete);
    QVERIFY(resumeAction(416, 50, 100, "") == ResumeAction::Fail);
    QVERIFY(resumeAction(500, 0, 100, "") == ResumeAction::Fail);
}

void DesktopChecks::atlasDownload() {
    // Téléchargement réel par HTTP local : coupure, reprise en 206, empreinte fausse, serveur qui ignore la reprise.
    qputenv("no_proxy", "127.0.0.1,localhost");
    QByteArray pack(64 * 1024, '\0');
    for (int i = 0; i < pack.size(); ++i) pack[i] = char((i * 31 + i / 7) % 251);
    const auto sha = QString::fromLatin1(QCryptographicHash::hash(pack, QCryptographicHash::Sha256).toHex());
    AtlasServer server;
    server.pack = pack;
    qputenv("LECTURA_TEST_ATLAS_INDEX", server.url("/packs-index.json").toUtf8());
    qputenv("LECTURA_TEST_ATLAS_PREFIX", server.url("/releases/").toUtf8());
    const auto publish = [&](const QString &hash) {
        server.index = QJsonDocument(QJsonObject{{"schema_version", 1}, {"packs", QJsonArray{
            QJsonObject{{"domain_id", "processeur"}, {"slug", "001-processeur"}, {"title_fr", "Processeur"}, {"version", "0.7.2"},
                {"url", server.url("/releases/001-processeur-0.7.2.zip")}, {"sha256", hash},
                {"size_bytes", pack.size()}, {"hologram_count", 100}}}}}).toJson();
    };
    const auto button = [](AtlasDialog &dialog, const char *name) { return dialog.findChild<QPushButton *>(name); };
    const auto status = [](AtlasDialog &dialog) { return dialog.findChild<QLabel *>("atlasStatus")->text(); };

    // Cas 1 : coupure après 20 000 octets, puis reprise depuis 20 000.
    publish(sha);
    server.cutAfter = 20000;
    {
        QTemporaryDir tmp;
        const auto root = tmp.filePath("atlas");
        AtlasDialog dialog(root);
        button(dialog, "atlasCheck")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 1, 15000);
        button(dialog, "atlasInstall")->click();
        QTRY_VERIFY_WITH_TIMEOUT(status(dialog).contains("interrompu"), 15000);
        const auto part = QDir(root).filePath("processeur/0.7.2.zip.part");
        QCOMPARE(QFileInfo(part).size(), qint64(20000));
        QVERIFY(installedAtlasVersion(root, "processeur").isEmpty());
        server.cutAfter = -1;
        button(dialog, "atlasInstall")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 0, 15000);
        QCOMPARE(server.ranges.last(), QStringLiteral("20000-"));
        QCOMPARE(installedAtlasVersion(root, "processeur"), QString("0.7.2"));
        const auto installed = QDir(root).filePath("processeur/0.7.2.zip");
        QCOMPARE(sha256Hex(installed), sha);
        QVERIFY(!QFile::exists(part));
    }

    // Cas 2 : le serveur ignore la reprise (200 complet) : le fichier est remplacé, puis installé.
    server.ranges.clear();
    server.packResponses = 0;
    server.honourRange = false;
    server.cutAfter = 20000;
    {
        QTemporaryDir tmp;
        const auto root = tmp.filePath("atlas");
        AtlasDialog dialog(root);
        button(dialog, "atlasCheck")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 1, 15000);
        button(dialog, "atlasInstall")->click();
        QTRY_VERIFY_WITH_TIMEOUT(status(dialog).contains("interrompu"), 15000);
        server.cutAfter = -1;
        button(dialog, "atlasInstall")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 0, 15000);
        QCOMPARE(sha256Hex(QDir(root).filePath("processeur/0.7.2.zip")), sha);
    }
    server.honourRange = true;

    // Cas 5 : coupure, puis le serveur refuse la reprise (416) : une seule nouvelle tentative, depuis zéro, réussit.
    publish(sha);
    server.ranges.clear();
    server.packResponses = 0;
    server.cutAfter = 20000;
    server.refuseRange = true;
    {
        QTemporaryDir tmp;
        const auto root = tmp.filePath("atlas");
        AtlasDialog dialog(root);
        button(dialog, "atlasCheck")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 1, 15000);
        button(dialog, "atlasInstall")->click();
        QTRY_VERIFY_WITH_TIMEOUT(status(dialog).contains("interrompu"), 15000);
        server.cutAfter = -1;
        button(dialog, "atlasInstall")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 0, 15000);
        QCOMPARE(server.ranges.last(), QStringLiteral("20000-"));
        QCOMPARE(sha256Hex(QDir(root).filePath("processeur/0.7.2.zip")), sha);
        QVERIFY(!QFile::exists(QDir(root).filePath("processeur/0.7.2.zip.part")));
    }
    server.refuseRange = false;

    // Cas 3 : empreinte publiée fausse : le pack est refusé, supprimé, rien n’est installé.
    publish(QString(64, 'c'));
    server.packResponses = 0;
    {
        QTemporaryDir tmp;
        const auto root = tmp.filePath("atlas");
        AtlasDialog dialog(root);
        button(dialog, "atlasCheck")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 1, 15000);
        button(dialog, "atlasInstall")->click();
        QTRY_VERIFY_WITH_TIMEOUT(status(dialog).contains("Empreinte incorrecte"), 15000);
        QVERIFY(installedAtlasVersion(root, "processeur").isEmpty());
        QVERIFY(!QFile::exists(QDir(root).filePath("processeur/0.7.2.zip.part")));
        QCOMPARE(dialog.proposals(), 1);
    }

    // Cas 4 : GitHub Releases répond 302 vers le stockage du ZIP : Qt suit la redirection, le pack est installé.
    publish(sha);
    server.packResponses = 0;
    server.redirectPack = true;
    {
        QTemporaryDir tmp;
        const auto root = tmp.filePath("atlas");
        AtlasDialog dialog(root);
        button(dialog, "atlasCheck")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 1, 15000);
        button(dialog, "atlasInstall")->click();
        QTRY_COMPARE_WITH_TIMEOUT(dialog.proposals(), 0, 15000);
        QCOMPARE(installedAtlasVersion(root, "processeur"), QString("0.7.2"));
        QCOMPARE(sha256Hex(QDir(root).filePath("processeur/0.7.2.zip")), sha);
    }
    server.redirectPack = false;
    qputenv("LECTURA_TEST_ATLAS_INDEX", QByteArray());
    qputenv("LECTURA_TEST_ATLAS_PREFIX", QByteArray());
}

void DesktopChecks::atlasRealPack() {
    // Test réel contre GitHub, lancé à la main par la CI (entrée atlas_reel) : index publié, sept packs installés et lus.
    if (qEnvironmentVariable("LECTURA_TEST_ATLAS_REAL") != QStringLiteral("1")) QSKIP("Test réel désactivé (LECTURA_TEST_ATLAS_REAL=1).");
    qunsetenv("LECTURA_TEST_ATLAS_INDEX");
    qunsetenv("LECTURA_TEST_ATLAS_PREFIX");
    QTemporaryDir tmp;
    const auto root = tmp.filePath("atlas");
    AtlasDialog dialog(root);
    dialog.findChild<QPushButton *>("atlasCheck")->click();
    QTRY_VERIFY_WITH_TIMEOUT(dialog.proposals() > 0, 60000);
    const int total = dialog.proposals();
    QVERIFY2(total > 0, "Aucune proposition publiée.");
    for (int done = 0; done < total; ++done) {
        // Un seul téléchargement à la fois : on lance la ligne suivante quand la précédente est installée.
        QPushButton *next = nullptr;
        for (auto *button : dialog.findChildren<QPushButton *>("atlasInstall")) {
            if (!button->parentWidget()->isHidden()) { next = button; break; }
        }
        QVERIFY2(next, "Plus de ligne à installer alors que des propositions restent.");
        next->click();
        QElapsedTimer timer;
        timer.start();
        const auto failed = [&] {
            const auto text = dialog.findChild<QLabel *>("atlasStatus")->text();
            return text.contains(QStringLiteral("refusé")) || text.contains(QStringLiteral("interrompu"));
        };
        while (dialog.proposals() > total - done - 1 && timer.elapsed() < 240000 && !failed()) QTest::qWait(200);
        QVERIFY2(dialog.proposals() == total - done - 1,
                 qPrintable("Installation incomplète : " + dialog.findChild<QLabel *>("atlasStatus")->text()));
    }
    const auto domains = QDir(root).entryList(QDir::Dirs | QDir::NoDotAndDotDot, QDir::Name);
    QCOMPARE(int(domains.size()), total);
    for (const auto &domain : domains) QVERIFY2(!installedAtlasVersion(root, domain).isEmpty(), qPrintable(domain));
    // Les dessins se lisent : catalogue non vide et SVG du premier dessin.
    const auto holograms = installedHolograms(root);
    QVERIFY2(!holograms.empty(), "Aucun dessin lu dans les packs installés.");
    QVERIFY(!installedHologramSvg(root, holograms.front().id).isEmpty());
    qInfo() << "Atlas réel :" << domains.size() << "domaines," << holograms.size() << "dessins lus";
}

void DesktopChecks::voiceDownload() {
    // Téléchargement d’une voix : coupure, reprise en 206, vérification SHA-256, rangement ; empreinte fausse refusée.
    QTemporaryDir tmp;
    QByteArray model(64 * 1024, '\0');
    for (int i = 0; i < model.size(); ++i) model[i] = char((i * 17 + i / 13) % 251);
    const auto sha = QCryptographicHash::hash(model, QCryptographicHash::Sha256);
    AtlasServer server;
    server.pack = model;
    const auto url = server.url(QStringLiteral("/siwis.onnx"));
    const auto part = tmp.filePath("voix/siwis.onnx.part"), dest = tmp.filePath("voix/siwis.onnx");
    server.cutAfter = 20000;
    ModelDownload first(url, part, dest, model.size(), sha);
    QSignalSpy interrupted(&first, &ModelDownload::finished);
    first.start();
    QTRY_COMPARE_WITH_TIMEOUT(interrupted.count(), 1, 15000);
    QVERIFY(!interrupted.at(0).at(0).toBool());
    QCOMPARE(QFileInfo(part).size(), qint64(20000));
    QVERIFY(!QFile::exists(dest));
    server.cutAfter = -1;
    ModelDownload second(url, part, dest, model.size(), sha);
    QSignalSpy done(&second, &ModelDownload::finished);
    second.start();
    QTRY_COMPARE_WITH_TIMEOUT(done.count(), 1, 15000);
    QVERIFY2(done.at(0).at(0).toBool(), qPrintable(done.at(0).at(1).toString()));
    QCOMPARE(server.ranges.last(), QStringLiteral("20000-"));
    QCOMPARE(sha256Hex(dest), QString::fromLatin1(sha.toHex()));
    QVERIFY(!QFile::exists(part));
    // Empreinte fausse : rien n’est rangé, le partiel est supprimé.
    const auto badPart = tmp.filePath("bad.part"), badDest = tmp.filePath("bad.onnx");
    ModelDownload bad(url, badPart, badDest, model.size(), QByteArray(32, '\x01'));
    QSignalSpy refused(&bad, &ModelDownload::finished);
    bad.start();
    QTRY_COMPARE_WITH_TIMEOUT(refused.count(), 1, 15000);
    QVERIFY(!refused.at(0).at(0).toBool());
    QVERIFY(!QFile::exists(badDest));
    QVERIFY(!QFile::exists(badPart));
}

void DesktopChecks::atlasDialog() {
    QTemporaryDir tmp;
    const auto root = tmp.filePath("atlas");
    QDir().mkpath(root + "/processeur");
    saveFile(root + "/processeur/0.7.2.zip", QByteArray("x"));
    AtlasDialog dialog(root);
    QVERIFY(dialog.findChild<QLabel *>("atlasInstalled")->text().contains("processeur 0.7.2"));
    // Hors réseau tant que l’utilisateur ne clique pas : aucune proposition sans index.
    QCOMPARE(dialog.proposals(), 0);
    // Index publié (lu ici sans réseau) : une mise à jour et un domaine absent.
    const QByteArray index = QJsonDocument(QJsonObject{{"schema_version", 1}, {"packs", QJsonArray{
        QJsonObject{{"domain_id", "processeur"}, {"slug", "001-processeur"}, {"title_fr", "Processeur"}, {"version", "0.7.3"},
            {"url", "https://github.com/initDV/atlas/releases/download/v0.7.3/001.zip"}, {"sha256", QString(64, 'a')},
            {"size_bytes", 1000}, {"hologram_count", 100}},
        QJsonObject{{"domain_id", "informatique"}, {"slug", "003-informatique"}, {"title_fr", "Informatique"}, {"version", "0.2.0"},
            {"url", "https://github.com/initDV/atlas/releases/download/v0.2.0/003.zip"}, {"sha256", QString(64, 'b')},
            {"size_bytes", 2000}, {"hologram_count", 50}}}}}).toJson();
    dialog.showIndex(index);
    QCOMPARE(dialog.proposals(), 2);
    QCOMPARE(dialog.findChildren<QPushButton *>("atlasInstall").size(), 2);
    // « Plus tard » retire la proposition sans rien installer.
    dialog.findChildren<QPushButton *>("atlasLater").first()->click();
    QCOMPARE(dialog.proposals(), 1);
    QCOMPARE(installedAtlasVersion(root, "processeur"), QString("0.7.2"));
    QVERIFY(!QFile::exists(root + "/informatique/0.2.0.zip"));
    // Un index invalide ne propose rien et le dit.
    dialog.showIndex(QByteArray("{}"));
    QCOMPARE(dialog.proposals(), 0);
    QVERIFY(dialog.findChild<QLabel *>("atlasStatus")->text().contains("schéma"));
    const auto shots = qEnvironmentVariable("LECTURA_TEST_OUTPUT");
    if (!shots.isEmpty()) {
        dialog.showIndex(index);
        QVERIFY(dialog.grab().save(shots + "/atlas.png", "PNG"));
    }
}

void DesktopChecks::appearances() {
    // Mêmes onze apparences, dans le même ordre que l'écran Application d'Android (Screens.THEME_IDS).
    const QStringList android{"noir-rouge", "actuel", "eminence-clair", "eminence-sombre", "pastel", "papier",
        "minimaliste", "ocean", "foret", "retro", "safran"};
    QCOMPARE(themeIds(), android);
    QCOMPARE(themeLabels().size(), android.size());
}

void DesktopChecks::draftRestore() {
    // Règles du module : écriture seulement si l’état change, texte vide = pas de brouillon, fichier abîmé ignoré.
    QTemporaryDir tmp;
    const auto file = tmp.filePath("brouillon.json");
    QString key;
    draft::State state{newProject(""), {}, {}, false};
    QVERIFY(draft::store(file, state, key));  // premier état : rien à écrire, le texte est vide
    QVERIFY(!QFile::exists(file));
    QVERIFY(!draft::store(file, state, key));  // même état : rien de réécrit
    const auto audio = tmp.filePath("voix.wav");
    saveFile(audio, tone().wav());
    auto text = newProject("Bonjour, Lectura.");
    text["titre"] = "Brouillon";
    state = draft::State{text, tmp.filePath("projet.lectura"), audio, true};
    QVERIFY(draft::store(file, state, key));
    QVERIFY(QFile::exists(file));
    QVERIFY(!draft::store(file, state, key));
    const auto loaded = draft::load(file);
    QVERIFY(loaded.has_value());
    QCOMPARE(loaded->project.value("texte").toString(), QString("Bonjour, Lectura."));
    QCOMPARE(loaded->project.value("titre").toString(), QString("Brouillon"));
    QCOMPARE(loaded->projectPath, state.projectPath);
    QCOMPARE(loaded->audioPath, audio);
    QVERIFY(loaded->dirty);
    // Enregistré : l’état « modifié » suit, même si le contenu n’a pas bougé.
    state.dirty = false;
    QVERIFY(draft::store(file, state, key));
    QVERIFY(!draft::load(file)->dirty);
    // Texte effacé : le brouillon disparaît, comme sur Android.
    state.project["texte"] = "   ";
    QVERIFY(draft::store(file, state, key));
    QVERIFY(!QFile::exists(file));
    QVERIFY(!draft::load(file).has_value());
    // Fichier abîmé : ignoré sans plantage.
    saveFile(file, "{pas du json");
    QVERIFY(!draft::load(file).has_value());
    draft::discard(file);
    QVERIFY(!QFile::exists(file));

    // Fenêtre : le brouillon est repris au lancement, et une saisie est écrite toute seule après 5 s.
    auto kept = newProject("Brouillon a reprendre.");
    QString unused;
    draft::store(draft::defaultPath(), draft::State{kept, {}, {}, true}, unused);
    Window window(assets);
    const auto editorWith = [](QWidget *root, const QString &value) -> QPlainTextEdit * {
        for (auto *editor : root->findChildren<QPlainTextEdit *>()) if (editor->toPlainText() == value) return editor;
        return nullptr;
    };
    auto *editor = editorWith(&window, "Brouillon a reprendre.");
    QVERIFY2(editor, "le texte du brouillon n’est pas repris au lancement");
    QVERIFY(window.windowTitle().contains("*"));
    editor->setPlainText("Saisie suivie par le brouillon.");
    QTest::qWait(5300);
    const auto written = draft::load(draft::defaultPath());
    QVERIFY(written.has_value());
    QCOMPARE(written->project.value("texte").toString(), QString("Saisie suivie par le brouillon."));
}

void DesktopChecks::aboutAndJournal() {
    journal::Journal errors;
    AboutDialog dialog(&errors, nullptr, nullptr);
    dialog.resize(640, 820);
    dialog.show();
    QCOMPARE(dialog.journalView()->toPlainText(), QString::fromUtf8("Aucune erreur enregistrée."));
    errors.add("2026-12-16T10:00:00Z", "Premier problème");
    errors.add("2026-12-16T10:01:00Z", "Second problème");
    dialog.refresh();
    const auto shown = dialog.journalView()->toPlainText();
    QVERIFY(shown.contains("Premier problème") && shown.contains("Second problème"));
    QVERIFY(shown.indexOf("Second problème") < shown.indexOf("Premier problème"));  // la plus récente d’abord
    const auto shots = qEnvironmentVariable("LECTURA_TEST_OUTPUT");
    if (!shots.isEmpty()) dialog.grab().save(QDir(shots).filePath("apropos.png"), "PNG");
    const auto button = [&](const QString &label) -> QPushButton * {
        for (auto *candidate : dialog.findChildren<QPushButton *>()) if (candidate->text() == label) return candidate;
        return nullptr;
    };
    auto *copy = button(QString::fromUtf8("Copier le rapport d’erreur"));
    QVERIFY(copy);
    copy->click();
    const auto report = QGuiApplication::clipboard()->text();
    QVERIFY(report.startsWith("Lectura "));
    QVERIFY(report.contains("Second problème"));
    auto *clear = button(QString::fromUtf8("Vider le journal"));
    QVERIFY(clear);
    clear->click();
    QCOMPARE(errors.size(), std::size_t(0));
    QCOMPARE(dialog.journalView()->toPlainText(), QString::fromUtf8("Aucune erreur enregistrée."));
    QSignalSpy tutorialAsked(&dialog, &AboutDialog::tutorialRequested);
    auto *again = button(QString::fromUtf8("Revoir le tutoriel"));
    QVERIFY(again);
    again->click();
    QCOMPARE(tutorialAsked.count(), 1);
    // Une erreur affichée dans la fenêtre entre dans le journal.
    Window window(assets);
    const auto before = window.errorJournal().size();
    window.openPath(QDir::temp().filePath("lectura-absent-pour-le-test.lectura"));
    QVERIFY(window.errorJournal().size() > before);
}

void DesktopChecks::tutorialSteps() {
    const auto button = [](QWidget *root, const QString &label) -> QPushButton * {
        for (auto *candidate : root->findChildren<QPushButton *>()) if (candidate->text() == label) return candidate;
        return nullptr;
    };
    // Module : trois étapes ; « Suivant » avance, « Commencer » à la troisième ferme le didacticiel.
    TutorialDialog tutorial;
    tutorial.show();
    QCOMPARE(tutorial.step(), 1);
    QVERIFY(TutorialDialog::title(1).contains(QString::fromUtf8("Écris")));
    const auto shots = qEnvironmentVariable("LECTURA_TEST_OUTPUT");
    if (!shots.isEmpty()) tutorial.grab().save(QDir(shots).filePath("tutoriel.png"), "PNG");
    auto *next = button(&tutorial, QString::fromUtf8("Suivant"));
    QVERIFY(next);
    next->click();
    QCOMPARE(tutorial.step(), 2);
    QVERIFY(TutorialDialog::body(2).contains("eSpeak"));
    next->click();
    QCOMPARE(tutorial.step(), 3);
    QCOMPARE(next->text(), QString::fromUtf8("Commencer"));
    QSignalSpy closed(&tutorial, &QDialog::finished);
    next->click();
    QCOMPARE(closed.count(), 1);
    QCOMPARE(tutorial.result(), int(QDialog::Accepted));
    // Fenêtre : ouvert une seule fois à la première ouverture ; « Passer » marque le didacticiel comme vu.
    QSettings().setValue(kTutorialSeenKey, false);
    Window window(assets);
    window.show();
    QTest::qWait(50);
    auto *opened = window.findChild<TutorialDialog *>();
    QVERIFY(opened);
    auto *skip = button(opened, QString::fromUtf8("Passer"));
    QVERIFY(skip);
    skip->click();
    QVERIFY(QSettings().value(kTutorialSeenKey).toBool());
    QSettings().setValue(kTutorialSeenKey, true);
}

void DesktopChecks::noClippedText() {
    // Diagnostic du texte coupé : sur chaque page du studio (fenêtres 900 et 1280 px), aucun libellé ni bouton visible
    // n’est plus étroit que son texte. Les libellés à retour de ligne sont exclus (ils se rangent en hauteur).
    QTemporaryDir tmp;
    auto p = newProject("Bonjour.");
    p["personnageId"] = "aicha";
    const auto path = tmp.filePath("Coupe.lectura");
    saveProject(path, p);
    // Deux largeurs : la plus étroite utilisable (panneau de 360 px) et une fenêtre courante.
    QStringList clipped;
    // Quatre largeurs du studio : 900 (minimum), 1280, 1920 et 2560 px.
    for (const QSize size : {QSize(900, 700), QSize(1280, 800), QSize(1920, 1080), QSize(2560, 1440)}) {
        Window window(assets);
        window.openPath(path);
        window.resize(size);
        window.show();
        QVERIFY(QTest::qWaitForWindowExposed(&window));
        auto *rail = window.findChild<QFrame *>("rail");
        auto *pages = window.findChild<QStackedWidget *>("panel");
        QVERIFY(rail && pages);
        const auto tabs = rail->findChildren<QToolButton *>();
        QVERIFY(tabs.size() >= 8);
        for (auto *tab : tabs) {
            tab->click();
            QTest::qWait(20);
            const QWidget *page = pages->currentWidget();
            QVERIFY(page);
            for (auto *widget : page->findChildren<QWidget *>()) {
                if (!widget->isVisible() || widget->width() <= 0) continue;
                auto *label = qobject_cast<QLabel *>(widget);
                auto *button = qobject_cast<QAbstractButton *>(widget);
                if (label && (label->wordWrap() || label->text().isEmpty())) continue;
                if (!label && !button) continue;
                const QString text = label ? label->text() : button->text();
                if (text.isEmpty()) continue;
                if (widget->sizeHint().width() > widget->width() + 1)
                    clipped << QStringLiteral("%1 px [%2] %3 : %4 px utiles pour %5 px").arg(QString::number(size.width()), tab->text(), widget->objectName(), QString::number(widget->width()), QString::number(widget->sizeHint().width())) + QStringLiteral(" « ") + text.left(40) + QStringLiteral(" »");
            }
        }
        // Capture de la page Projet à cette largeur, pour la CI (artefact) ; sans variable, rien n’est écrit.
        if (qEnvironmentVariableIsSet("LECTURA_CAPTURE_DIR")) {
            tabs.first()->click();
            QTest::qWait(50);
            window.grab().save(qEnvironmentVariable("LECTURA_CAPTURE_DIR") + QStringLiteral("/lectura-%1x%2.png").arg(size.width()).arg(size.height()));
        }
    }
    QCOMPARE(clipped, QStringList());
}

void DesktopChecks::interfaceText() {
    // Interface PC : nom sous chaque icône, raccourcis lisibles, « Aïcha », terminal à droite sur toutes les pages.
    QTemporaryDir tmp;
    auto p = newProject("Bonjour.");
    p["personnageId"] = "aicha";
    const auto path = tmp.filePath("Interface.lectura");
    saveProject(path, p);
    Window window(assets);
    window.openPath(path);
    window.show();
    QVERIFY(QTest::qWaitForWindowExposed(&window));
    auto *rail = window.findChild<QFrame *>("rail");
    QVERIFY(rail);
    QStringList names;
    const auto tabs = rail->findChildren<QToolButton *>();
    for (auto *tab : tabs) names << tab->text();
    QCOMPARE(names, (QStringList{"Projet", "Persos", "Décors", "Texte", "Caméra", "Export", "Réglages", "Cerveau", "Appli", "HOLO"}));
    // Cerveau entre Réglages et Appli (ordre Android) : il ouvre le panneau HOLO/Cerveau ; Appli ouvre le menu Appli.
    auto *pages = window.findChild<QStackedWidget *>("panel");
    QVERIFY(pages);
    auto pageHas = [pages](const QString &title) {
        for (auto *label : pages->currentWidget()->findChildren<QLabel *>())
            if (label->text() == title) return true;
        return false;
    };
    for (auto *tab : tabs) {
        if (tab->text() == "Cerveau") { tab->click(); QTest::qWait(20); QVERIFY(pageHas("09  /  HOLO")); }
        if (tab->text() == "Appli") { tab->click(); QTest::qWait(20); QVERIFY(pageHas("Application")); QVERIFY(pageHas("Aide")); }
    }
    bool keysShown = false, doubled = false;
    for (auto *label : window.findChildren<QLabel *>()) {
        if (!label->text().contains("Alt+")) continue;
        keysShown |= label->text().contains("Alt+← / Alt+→") || label->text().contains("Alt+Gauche / Alt+Droite");
        doubled |= label->text().contains("Alt++");
    }
    QVERIFY(keysShown);
    // Un seul chemin pour la voix Siwis : pas de doublon « Gérer … » dans les boutons ni le menu.
    for (auto *button : window.findChildren<QPushButton *>()) QVERIFY(!button->text().contains(QStringLiteral("Gérer")));
    for (auto *action : window.findChildren<QAction *>()) QVERIFY(!action->text().contains(QStringLiteral("Gérer")));
    QVERIFY(window.findChild<QPushButton *>("siwisDownload"));
    // Barre du bas comme Android : Lire, Arrêter, −5 s, temps, +5 s, volume, Exporter (de gauche à droite).
    QVERIFY(!window.findChild<QPushButton *>("mute"));
    auto *volumeSlider = window.findChild<QSlider *>("volume");
    QVERIFY(volumeSlider && volumeSlider->maximum() == 100);
    const auto left = [&window](const QWidget *w) { return w->mapTo(&window, QPoint(0, 0)).x(); };
    auto *play = window.findChild<QPushButton *>("playPause"), *halt = window.findChild<QPushButton *>("stop");
    auto *back = window.findChild<QPushButton *>("seekBack"), *forward = window.findChild<QPushButton *>("seekForward");
    QWidget *exportButton = window.findChild<QPushButton *>("deckExport");
    QWidget *time = window.findChild<QLabel *>("timecode");
    QVERIFY(play && halt && back && forward && exportButton && time);
    QVERIFY(left(play) < left(halt) && left(halt) < left(back) && left(back) < left(time) && left(time) < left(forward)
        && left(forward) < left(volumeSlider) && left(volumeSlider) < left(exportButton));
    auto *outputs = window.findChild<QComboBox *>("audioOutput");
    QVERIFY(outputs && outputs->count() >= 1 && outputs->itemText(0).startsWith(QStringLiteral("Suivre le système")));  // suffixe « (actuellement : … ) » ajouté au lot 1
    QVERIFY(!doubled);
    bool aicha = false;
    for (auto *label : window.findChildren<QLabel *>()) aicha |= label->text() == QStringLiteral("Aïcha");
    QVERIFY2(aicha, "Le personnage par défaut doit s’afficher « Aïcha » en haut de l’aperçu.");
    auto *console = window.findChild<QFrame *>("console");
    QVERIFY(console);
    for (int i = 0; i < tabs.size(); ++i) {
        tabs.at(i)->click();
        QTest::qWait(20);
        QVERIFY2(console->isVisible(), qPrintable(QString("terminal masqué sur la page %1").arg(names.at(i))));
    }
    const auto shots = qEnvironmentVariable("LECTURA_TEST_OUTPUT");
    if (!shots.isEmpty()) QVERIFY(window.grab().save(QDir(shots).filePath("interface.png"), "PNG"));
}

void DesktopChecks::solidBackground() {
    // Le fond du projet se dessine ; le fond uni retire le décor et garde cette couleur partout.
    const auto art = catalogue(QDir(assets).filePath("characters")).at(0);
    const auto render = [&](const QString &fond, bool solid) {
        auto project = newProject(text);
        auto reglages = project.value("reglages").toObject();
        reglages["fond"] = fond; reglages["fondUni"] = solid; project["reglages"] = reglages;
        const auto track = prepare({project, Source::Silent, {}});
        SceneCanvas canvas(assets);
        canvas.configure(art, track.animation(project));
        canvas.frame(1500, .5, false, 0);
        QImage image(320, 480, QImage::Format_ARGB32_Premultiplied);
        image.fill(Qt::black);
        QPainter painter(&image);
        canvas.paint(painter, QSizeF(320, 480));
        painter.end();
        return image;
    };
    const QColor green("#00ff00");
    const auto solid = render("#00ff00", true);
    const auto kept = render("#00ff00", false);
    QCOMPARE(solid.pixelColor(4, 3), green);
    QCOMPARE(solid.pixelColor(4, 470), green);
    QCOMPARE(solid.pixelColor(4, 240), green);
    QVERIFY(kept.pixelColor(4, 3) != green);  // avec décor, le fond du projet n’apparaît pas dans les coins
    QVERIFY(solid.pixelColor(160, 240) != green);  // le personnage reste dessiné
}


void DesktopChecks::kokoroTokensAndStyle() {
    // tokens.txt : « symbole id » ; la ligne « ␠ id » désigne l’espace ; doublon et ligne sans id refusés.
    const QByteArray text = QByteArrayLiteral("; 1\n: 2\n, 3\n. 4\n! 5\n? 6\n- 7\na 8\ne 9\no 10\n 11\n\xc9\xb2 12\n");
    const auto map = parseKokoroTokens(text);
    QCOMPARE(int(map.size()), 12);
    QCOMPARE(map.value(QStringLiteral(";")), 1);
    QCOMPARE(map.value(QStringLiteral(" ")), 11);
    QCOMPARE(map.value(QString::fromUtf8("\xc9\xb2")), 12);
    QVERIFY_EXCEPTION_THROWN(parseKokoroTokens(text + QByteArrayLiteral("a 13\n")), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(parseKokoroTokens(text + QByteArrayLiteral("bonjour\n")), std::runtime_error);

    // voices.bin : 54 voix × 510 lignes × 256 flottants ; la ligne suit la longueur de la séquence (bornée).
    QByteArray voices(qsizetype(kokoroSpeakers) * kokoroRows * kokoroStyleDim * 4, '\0');
    auto *floats = reinterpret_cast<float *>(voices.data());
    for (qsizetype i = 0; i < voices.size() / 4; ++i) floats[i] = float(i);
    const auto style = kokoroStyle(voices, kokoroSid, 12);
    QCOMPARE(int(style.size()), kokoroStyleDim);
    QCOMPARE(style.at(0), float((kokoroSid * kokoroRows + 12) * kokoroStyleDim));
    QCOMPARE(kokoroStyle(voices, kokoroSid, 900).at(0), float((kokoroSid * kokoroRows + kokoroRows - 1) * kokoroStyleDim));
    QVERIFY_EXCEPTION_THROWN(kokoroStyle(voices.left(100), kokoroSid, 12), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(kokoroStyle(voices, kokoroSpeakers, 12), std::runtime_error);
}

void DesktopChecks::kokoroArchive() {
    // Archive tar.bz2 synthétique : même dossier racine que l’officielle, tailles réduites pour le test.
    const auto entry = [](const QByteArray &name, const QByteArray &content) {
        QByteArray header(512, '\0');
        header.replace(0, name.size(), name);
        header.replace(124, 11, QByteArray::number(content.size(), 8).rightJustified(11, '0'));
        header[156] = '0';
        return header + content + QByteArray((512 - content.size() % 512) % 512, '\0');
    };
    const QByteArray root = QByteArrayLiteral("kokoro-int8-multi-lang-v1_0/");
    const QVector<KokoroFile> files = {{QStringLiteral("model.int8.onnx"), 5}, {QStringLiteral("voices.bin"), 8},
        {QStringLiteral("tokens.txt"), 4}, {QStringLiteral("LICENSE"), 3}, {QStringLiteral("README.md"), 2}};
    const QMap<QString, QByteArray> contents = {{QStringLiteral("model.int8.onnx"), "model"}, {QStringLiteral("voices.bin"), "12345678"},
        {QStringLiteral("tokens.txt"), "abcd"}, {QStringLiteral("LICENSE"), "MIT"}, {QStringLiteral("README.md"), "hi"}};
    const auto archiveOf = [&](const QMap<QString, QByteArray> &parts) {
        QByteArray tar;
        tar += entry(root, QByteArray());  // répertoire racine (taille nulle, non régulier ou vide : ignoré)
        for (auto it = parts.constBegin(); it != parts.constEnd(); ++it) tar += entry(root + it.key().toUtf8(), it.value());
        tar += QByteArray(1024, '\0');
        QByteArray packed(int(tar.size() * 1.01) + 600, '\0');
        unsigned length = unsigned(packed.size());
        if (BZ2_bzBuffToBuffCompress(packed.data(), &length, tar.data(), unsigned(tar.size()), 9, 0, 30) != BZ_OK) return QByteArray();
        return packed.left(int(length));
    };
    QTemporaryDir tmp;
    const auto write = [&](const QString &name, const QByteArray &bytes) {
        QFile file(tmp.filePath(name));
        file.open(QIODevice::WriteOnly);
        file.write(bytes);  // une écriture ratée donne une archive absente : l’extraction le signale
        return file.fileName();
    };

    // Cas 1 : archive complète : fichiers rangés, rien de partiel.
    const auto good = write(QStringLiteral("good.tar.bz2"), archiveOf(contents));
    const auto target = tmp.filePath(QStringLiteral("voices/kokoro"));
    QString error;
    QVERIFY2(extractKokoroArchive(good, target, files, &error), qPrintable(error));
    for (const auto &file : files) {
        QFile check(QDir(target).filePath(file.name));
        QVERIFY(check.open(QIODevice::ReadOnly));
        QCOMPARE(check.readAll(), contents.value(file.name));
    }
    QVERIFY(QDir(target).entryList({QStringLiteral("*.part")}, QDir::Files).isEmpty());

    // Cas 2 : un fichier manque : refus, aucun fichier rangé.
    auto partial = contents;
    partial.remove(QStringLiteral("README.md"));
    const auto missing = write(QStringLiteral("missing.tar.bz2"), archiveOf(partial));
    const auto second = tmp.filePath(QStringLiteral("second"));
    QVERIFY(!extractKokoroArchive(missing, second, files, &error));
    QVERIFY(error.contains(QStringLiteral("incomplète")));
    QVERIFY(QDir(second).entryList(QDir::Files).isEmpty());

    // Cas 3 : taille inattendue (fichier plus grand que prévu) : refus, rien n’est rangé.
    auto grown = contents;
    grown[QStringLiteral("tokens.txt")] = "abcdefgh";
    const auto big = write(QStringLiteral("big.tar.bz2"), archiveOf(grown));
    const auto third = tmp.filePath(QStringLiteral("third"));
    QVERIFY(!extractKokoroArchive(big, third, files, &error));
    QVERIFY(QDir(third).entryList(QDir::Files).isEmpty());

    // Cas 4 : archive tronquée : refus, rien n’est rangé.
    auto whole = archiveOf(contents);
    const auto cut = write(QStringLiteral("cut.tar.bz2"), whole.left(whole.size() / 2));
    const auto fourth = tmp.filePath(QStringLiteral("fourth"));
    QVERIFY(!extractKokoroArchive(cut, fourth, files, &error));
    QVERIFY(QDir(fourth).entryList(QDir::Files).isEmpty());
}

void DesktopChecks::kokoroDownloadLocal() {
    // Téléchargement contre le serveur de la recette : empreinte vérifiée, extraction, fichiers installés.
    const QVector<KokoroFile> files = {{QStringLiteral("model.int8.onnx"), 5}, {QStringLiteral("voices.bin"), 8},
        {QStringLiteral("tokens.txt"), 4}, {QStringLiteral("LICENSE"), 3}, {QStringLiteral("README.md"), 2}};
    const QByteArray root = QByteArrayLiteral("kokoro-int8-multi-lang-v1_0/");
    const auto entry = [&](const QString &name, const QByteArray &content) {
        QByteArray header(512, '\0');
        const auto full = root + name.toUtf8();
        header.replace(0, full.size(), full);
        header.replace(124, 11, QByteArray::number(content.size(), 8).rightJustified(11, '0'));
        header[156] = '0';
        return header + content + QByteArray((512 - content.size() % 512) % 512, '\0');
    };
    QByteArray tar;
    tar += entry(QStringLiteral("model.int8.onnx"), "model");
    tar += entry(QStringLiteral("voices.bin"), "12345678");
    tar += entry(QStringLiteral("tokens.txt"), "abcd");
    tar += entry(QStringLiteral("LICENSE"), "MIT");
    tar += entry(QStringLiteral("README.md"), "hi");
    tar += QByteArray(1024, '\0');
    QByteArray packed(int(tar.size() * 1.01) + 600, '\0');
    unsigned length = unsigned(packed.size());
    QVERIFY(BZ2_bzBuffToBuffCompress(packed.data(), &length, tar.data(), unsigned(tar.size()), 9, 0, 30) == BZ_OK);
    packed.resize(int(length));
    const auto sha = QCryptographicHash::hash(packed, QCryptographicHash::Sha256);

    AtlasServer server;
    server.pack = packed;
    QTemporaryDir tmp;
    const auto directory = tmp.filePath(QStringLiteral("voices/kokoro"));
    auto *download = new KokoroDownload(server.url(QStringLiteral("/objects/kokoro.tar.bz2")), packed.size(), sha, files, directory);
    QSignalSpy finished(download, &KokoroDownload::finished);
    download->start();
    QTRY_COMPARE_WITH_TIMEOUT(finished.count(), 1, 30000);
    QVERIFY2(finished.at(0).at(0).toBool(), qPrintable(finished.at(0).at(1).toString()));
    QCOMPARE(QFileInfo(QDir(directory).filePath(QStringLiteral("voices.bin"))).size(), qint64(8));
    QVERIFY(!QFile::exists(QDir(directory).filePath(QStringLiteral("kokoro-int8-multi-lang-v1_0.tar.bz2"))));
    download->deleteLater();

    // Empreinte fausse : refus, aucun fichier installé.
    AtlasServer other;
    other.pack = packed;
    QTemporaryDir bad;
    const auto badDirectory = bad.filePath(QStringLiteral("voices/kokoro"));
    auto *refused = new KokoroDownload(other.url(QStringLiteral("/objects/kokoro.tar.bz2")), packed.size(), QByteArray(32, 'c'), files, badDirectory);
    QSignalSpy rejected(refused, &KokoroDownload::finished);
    refused->start();
    QTRY_COMPARE_WITH_TIMEOUT(rejected.count(), 1, 30000);
    QVERIFY(!rejected.at(0).at(0).toBool());
    QVERIFY(QDir(badDirectory).entryList(QDir::Files).isEmpty());
    refused->deleteLater();
}

void DesktopChecks::kokoroRealSynthesis() {
    // Test réel contre GitHub (manuel : LECTURA_TEST_KOKORO=1, entrée kokoro_reel de la CI).
    if (qEnvironmentVariable("LECTURA_TEST_KOKORO") != QStringLiteral("1")) QSKIP("Test réel désactivé (LECTURA_TEST_KOKORO=1).");
    // Dossier réel de la voix (kokoroDirectory) : le test de CI repart d’un répertoire neuf.
    auto *download = KokoroDownload::official();
    QSignalSpy finished(download, &KokoroDownload::finished);
    download->start();
    QTRY_COMPARE_WITH_TIMEOUT(finished.count(), 1, 900000);
    QVERIFY2(finished.at(0).at(0).toBool(), qPrintable(finished.at(0).at(1).toString()));
    download->deleteLater();
    QVERIFY(kokoroInstalled());

    KokoroVoice voice(QString::fromLatin1(LECTURA_TEST_ASSETS), kokoroDirectory());
    const auto pcm = voice.synthesize(QStringLiteral("Bonjour, ceci est un test de la voix Kokoro."), 1.0);
    QVERIFY(!pcm.isEmpty());
    const double seconds = pcm.size() / double(kokoroRate);
    double peak = 0;
    for (const float sample : pcm) peak = std::max(peak, double(std::abs(sample)));
    QVERIFY2(seconds > 1.0 && seconds < 15.0, qPrintable(QStringLiteral("Durée Kokoro : %1 s").arg(seconds)));
    QVERIFY2(peak > 0.01, "Signal Kokoro silencieux.");
    qInfo() << "Kokoro réel :" << pcm.size() << "échantillons," << seconds << "s, crête" << peak;
    // Phrase longue (plus de 510 symboles) : coupée sur un espace, les deux moitiés recollées.
    const auto longText = QStringLiteral("Bonjour, ceci est un test de la voix Kokoro. ").repeated(20);
    const auto longPcm = voice.synthesize(longText, 1.0);
    const double longSeconds = longPcm.size() / double(kokoroRate);
    QVERIFY2(longSeconds > 30.0, qPrintable(QStringLiteral("Phrase longue Kokoro trop courte : %1 s").arg(longSeconds)));
    qInfo() << "Kokoro long :" << longSeconds << "s";
    QVERIFY(hdVoiceIsKokoro(*hdVoiceById(QStringLiteral("kokoro-siwis"))));
}

void DesktopChecks::cerveauOffByDefault() {
    // Éteint : le moteur n’est jamais appelé et rien n’est proposé (non-régression : aucun texte envoyé).
    QSettings().remove(QString::fromLatin1(lectura::cerveau::kSettingEnabled));
    QVERIFY(!cerveau::enabledSetting());
    int calls = 0;
    const cerveau::Backend counting = [&](const QString &, const QString &, const QString &) {
        ++calls;
        return QByteArray("{}");
    };
    QVERIFY(!cerveau::consult(cerveau::enabledSetting(), QStringLiteral("Bonjour."), QStringLiteral("auto"), QString(), counting).has_value());
    QCOMPARE(calls, 0);
    // Serveur local : éteint, aucune requête ne part.
    lectura::cerveau::LocalClient client;
    QVERIFY(client.analyze(QStringLiteral("Bonjour."), QStringLiteral("auto"), QString()).isEmpty());
    QCOMPARE(client.requestsStarted(), 0);
    cerveau::setEnabled(true);
    QVERIFY(cerveau::enabledSetting());
    cerveau::setEnabled(false);
    QVERIFY(!cerveau::enabledSetting());
    QSettings().remove(QString::fromLatin1(lectura::cerveau::kSettingEnabled));
}

void DesktopChecks::cerveauParsing() {
    using namespace lectura::cerveau;
    const auto json = [](const QString &text) { return text.toUtf8(); };
    const QString tech = QStringLiteral("technique"), sha = QStringLiteral("abc123");

    // NON explicite, trois propositions au plus.
    const auto non = parse(json(R"({"contract_version":"1","status":"ready","triage":"NON","reason_code":"simple_mention",
        "proof_refs":["p1"],"atlas_sha256":"abc123","proposals":[
        {"card_id":"a","title":"A","score":0.9},{"card_id":"b","title":"B","score":0.8},
        {"card_id":"c","title":"C","score":0.7},{"card_id":"d","title":"D","score":0.6}]})"), tech, sha);
    QCOMPARE(non.triage, QStringLiteral("NON"));
    QCOMPARE(non.reasonCode, QStringLiteral("simple_mention"));
    QCOMPARE(int(non.proposals.size()), 3);

    // BACKLOG : même empreinte Atlas, contexte technique, preuve jointe.
    const auto backlog = parse(json(R"({"contract_version":"1","status":"rebuilt","triage":"BACKLOG_CATALOGUE",
        "proof_refs":["audit-1"],"atlas_sha256":"abc123","proposals":[]})"), tech, sha);
    QCOMPARE(backlog.triage, QStringLiteral("BACKLOG_CATALOGUE"));

    // Garde-fous : empreinte périmée, contexte non technique, preuve absente → à vérifier.
    const auto stale = parse(json(R"({"contract_version":"1","status":"ready","triage":"BACKLOG_CATALOGUE",
        "proof_refs":["audit-1"],"atlas_sha256":"ancienne"})"), tech, sha);
    QCOMPARE(stale.triage, QStringLiteral("à vérifier"));
    QCOMPARE(stale.reasonCode, QStringLiteral("stale_atlas_proof"));
    const auto story = parse(json(R"({"contract_version":"1","status":"ready","triage":"BACKLOG_CATALOGUE",
        "proof_refs":["audit-1"],"atlas_sha256":"abc123"})"), QStringLiteral("recit"), sha);
    QCOMPARE(story.triage, QStringLiteral("à vérifier"));
    QCOMPARE(story.reasonCode, QStringLiteral("context_not_technical"));
    const auto auto_ = parse(json(R"({"contract_version":"1","status":"ready","triage":"BACKLOG_CATALOGUE",
        "proof_refs":["audit-1"],"atlas_sha256":"abc123"})"), QStringLiteral("auto"), sha);
    QCOMPARE(auto_.triage, QStringLiteral("à vérifier"));
    // Empreinte Atlas courante inconnue : aucun BACKLOG.
    const auto unknown = parse(json(R"({"contract_version":"1","status":"ready","triage":"BACKLOG_CATALOGUE",
        "proof_refs":["audit-1"],"atlas_sha256":"abc123"})"), tech, QString());
    QCOMPARE(unknown.triage, QStringLiteral("à vérifier"));
    QCOMPARE(unknown.reasonCode, QStringLiteral("stale_atlas_proof"));
    const auto noProof = parse(json(R"({"contract_version":"1","status":"ready","triage":"NON","reason_code":"simple_mention"})"), tech, sha);
    QCOMPARE(noProof.triage, QStringLiteral("à vérifier"));
    QCOMPARE(noProof.reasonCode, QStringLiteral("no_explicit_signal"));

    // Index absent côté Cerveau : aucune proposition reprise.
    const auto absent = parse(json(R"({"contract_version":"1","status":"à vérifier","reason_code":"index_absent",
        "proposals":[{"card_id":"a","title":"A","score":0.9}]})"), tech, sha);
    QCOMPARE(absent.triage, QStringLiteral("à vérifier"));
    QVERIFY(absent.proposals.empty());
    QCOMPARE(absent.reasonCode, QStringLiteral("index_absent"));

    // Scores hors bornes ou sans identifiant : ignorés.
    const auto bounded = parse(json(R"({"contract_version":"1","status":"ready","triage":"à vérifier",
        "proposals":[{"card_id":"a","score":1.5},{"card_id":"","score":0.5},{"card_id":"ok","score":0.4}]})"), tech, sha);
    QCOMPARE(int(bounded.proposals.size()), 1);
    QCOMPARE(bounded.proposals[0].cardId, QStringLiteral("ok"));
}

void DesktopChecks::cerveauAbstention() {
    using namespace lectura::cerveau;
    // Contrat inconnu, JSON cassé, statut ou triage inconnus : abstention, jamais de placement.
    QCOMPARE(parse(QByteArray(R"({"contract_version":"2","status":"ready","triage":"NON"})"), QStringLiteral("technique"), QString()).reasonCode,
             QStringLiteral("contract_unsupported"));
    QCOMPARE(parse(QByteArray("{pas du json"), QStringLiteral("technique"), QString()).reasonCode, QStringLiteral("bad_response"));
    QCOMPARE(parse(QByteArray(R"({"contract_version":"1","status":"peut-être","triage":"NON"})"), QStringLiteral("technique"), QString()).reasonCode,
             QStringLiteral("bad_response"));
    QCOMPARE(parse(QByteArray(R"({"contract_version":"1","status":"ready","triage":"OUI"})"), QStringLiteral("technique"), QString()).reasonCode,
             QStringLiteral("bad_response"));

    // Sans réglage de moteur : motif « poids absents », puis « moteur absent » si le fichier existe.
    qputenv("CERVEAU_E5_MODEL_PATH", "");
    const auto noModel = consult(true, QStringLiteral("Bonjour."), QStringLiteral("auto"), QString());
    QVERIFY(noModel.has_value());
    QCOMPARE(noModel->triage, QStringLiteral("à vérifier"));
    QCOMPARE(noModel->reasonCode, QStringLiteral("model_absent"));
    QVERIFY(noModel->line.contains(QStringLiteral("Le placement de Lectura est inchangé")));
    qputenv("CERVEAU_E5_MODEL_PATH", QFileInfo(QStringLiteral(__FILE__)).absoluteFilePath().toUtf8());
    QCOMPARE(consult(true, QStringLiteral("Bonjour."), QStringLiteral("auto"), QString())->reasonCode, QStringLiteral("tokenizer_absent"));
    qputenv("CERVEAU_E5_TOKENIZER_PATH", QFileInfo(QStringLiteral(__FILE__)).absoluteFilePath().toUtf8());
    QCOMPARE(consult(true, QStringLiteral("Bonjour."), QStringLiteral("auto"), QString())->reasonCode, QStringLiteral("index_absent"));
    qunsetenv("CERVEAU_E5_MODEL_PATH");
    qunsetenv("CERVEAU_E5_TOKENIZER_PATH");

    // Moteur en erreur : abstention, le texte d’erreur n’est pas repris.
    const auto failing = consult(true, QStringLiteral("Bonjour."), QStringLiteral("technique"), QString(),
                                 [](const QString &, const QString &, const QString &) -> QByteArray {
                                     throw std::runtime_error("panne");
                                 });
    QCOMPARE(failing->reasonCode, QStringLiteral("backend_error"));
    QCOMPARE(failing->triage, QStringLiteral("à vérifier"));
}

void DesktopChecks::cerveauAtlasFingerprint() {
    // Référence de la règle slug/nom + packs-index.json (AtlasEmpreinte.java, empreinte_atlas.py), sur les fixtures
    // alpha/ et beta/ (domaines 001-alpha et 002-beta, une archive chacun) et packs/packs-index.json. Vérifiée à la
    // fois sur les JSON des dossiers et sur le contenu des ZIP.
    const QString reference = QStringLiteral("f5b184d0724a3a9abc1b1a4e808afb2f09019941277c752659d01ef84e644260");
    const QString fixtures = QFileInfo(QStringLiteral(__FILE__)).absolutePath() + QStringLiteral("/fixtures/atlas-empreinte");
    const QStringList sources = {"alpha/fiche-un.json", "alpha/manifest.json", "beta/fiche-deux.json", "beta/manifest.json"};
    const QStringList names = {"001-alpha/fiche-un.json", "001-alpha/manifest.json", "002-beta/fiche-deux.json", "002-beta/manifest.json"};
    std::vector<lectura::atlasid::JsonFile> files;
    for (qsizetype i = 0; i < sources.size(); ++i) {
        QFile file(fixtures + QLatin1Char('/') + sources.at(i));
        QVERIFY(file.open(QIODevice::ReadOnly));
        files.push_back({names.at(i), file.readAll()});
    }
    QFile index(fixtures + QStringLiteral("/packs/packs-index.json"));
    QVERIFY(index.open(QIODevice::ReadOnly));
    files.push_back({QStringLiteral("packs-index.json"), index.readAll()});
    QCOMPARE(lectura::atlasid::contentSha256(files), reference);
    // Les packs installés (dossier = domain_id, JSON nommés par slug) et leur index donnent la même empreinte.
    QCOMPARE(lectura::atlasid::installedSha256(fixtures + QStringLiteral("/packs")), reference);
    // Sans index installé : pas d’empreinte.
    QTemporaryDir empty;
    QCOMPARE(lectura::atlasid::installedSha256(empty.path()), QString());
    // Index présent, deux archives dans un domaine : ambigu, donc pas d’empreinte.
    QVERIFY(QFile::copy(fixtures + QStringLiteral("/packs/packs-index.json"), empty.path() + QStringLiteral("/packs-index.json")));
    QDir().mkpath(empty.path() + QStringLiteral("/alpha"));
    QVERIFY(QFile::copy(fixtures + QStringLiteral("/packs/alpha/1.0.zip"), empty.path() + QStringLiteral("/alpha/1.0.zip")));
    QVERIFY(QFile::copy(fixtures + QStringLiteral("/packs/alpha/1.0.zip"), empty.path() + QStringLiteral("/alpha/2.0.zip")));
    QCOMPARE(lectura::atlasid::installedSha256(empty.path()), QString());
}

void DesktopChecks::cerveauE5Pure() {
    using namespace lectura::cerveau::e5;
    QCOMPARE(prefixed(Role::Query, QStringLiteral("texte")), QStringLiteral("query: texte"));
    QCOMPARE(prefixed(Role::Passage, QStringLiteral("texte")), QStringLiteral("passage: texte"));
    // Deux jetons (1 puis 3), masque complet : moyenne 2, puis normalisation : 1 / racine(384).
    std::vector<float> hidden(2 * kDimension);
    for (int d = 0; d < kDimension; ++d) { hidden[size_t(d)] = 1.f; hidden[size_t(kDimension + d)] = 3.f; }
    const auto both = meanPoolAndNormalize(hidden, 2, kDimension, {1, 1});
    QCOMPARE(both.size(), size_t(kDimension));
    QVERIFY(std::fabs(both[0] - 1.0 / std::sqrt(384.0)) < 1e-6);
    // Masque : seul le premier jeton compte, puis seul le second.
    QVERIFY(std::fabs(meanPoolAndNormalize(hidden, 2, kDimension, {1, 0})[5] - 1.0 / std::sqrt(384.0)) < 1e-6);
    QVERIFY(std::fabs(meanPoolAndNormalize(hidden, 2, kDimension, {0, 1})[5] - 1.0 / std::sqrt(384.0)) < 1e-6);
    // Dimension, masque ou vecteur nul : refus.
    QVERIFY_EXCEPTION_THROWN(meanPoolAndNormalize(hidden, 2, 10, {1, 1}), std::runtime_error);
    QVERIFY_EXCEPTION_THROWN(meanPoolAndNormalize(std::vector<float>(2 * kDimension, 0.f), 2, kDimension, {1, 1}), std::runtime_error);
    // Empreintes épinglées : un fichier qui n’est pas le poids est refusé avant tout chargement.
    QVERIFY(fileSha256(QStringLiteral("/chemin/inexistant")).isEmpty());
    QVERIFY(!loadTokenizer(QStringLiteral(__FILE__)).has_value());
    try {
        Encoder encoder(QStringLiteral(__FILE__), QStringLiteral(__FILE__), QStringLiteral("/chemin/inexistant"));
        QFAIL("un faux poids doit être refusé");
    } catch (const std::runtime_error &error) {
        QCOMPARE(QString::fromLatin1(error.what()), QStringLiteral("model_sha_mismatch"));
    }
    try {
        Encoder encoder(QStringLiteral("/chemin/inexistant"), QStringLiteral(__FILE__), QStringLiteral("/chemin/inexistant"));
        QFAIL("un poids absent doit être signalé");
    } catch (const std::runtime_error &error) {
        QCOMPARE(QString::fromLatin1(error.what()), QStringLiteral("model_absent"));
    }
}

void DesktopChecks::cerveauJournal() {
    using lectura::cerveau::Advice;
    const QString path = lectura::cerveau::journalPath();
    QFile::remove(path);
    // Éteint : rien n’est écrit.
    lectura::cerveau::setJournalEnabled(false);
    Advice advice = lectura::cerveau::abstain(QStringLiteral("model_absent"));
    lectura::cerveau::appendJournal(QStringLiteral("Bonjour."), QStringLiteral("auto"), QString(), advice);
    QVERIFY(!QFileInfo::exists(path));
    // Allumé : une ligne JSON avec les versions et la décision.
    lectura::cerveau::setJournalEnabled(true);
    lectura::cerveau::appendJournal(QStringLiteral("Bonjour."), QStringLiteral("auto"), QStringLiteral("abc"), advice);
    QFile file(path);
    QVERIFY(file.open(QIODevice::ReadOnly));
    const auto row = QJsonDocument::fromJson(file.readLine()).object();
    QCOMPARE(row.value(QStringLiteral("phrase")).toString(), QStringLiteral("Bonjour."));
    QCOMPARE(row.value(QStringLiteral("atlas_sha256")).toString(), QStringLiteral("abc"));
    QCOMPARE(row.value(QStringLiteral("reason_code")).toString(), QStringLiteral("model_absent"));
    QCOMPARE(row.value(QStringLiteral("triage")).toString(), QStringLiteral("à vérifier"));
    lectura::cerveau::setJournalEnabled(false);
    QFile::remove(path);
    QSettings().remove(QString::fromLatin1(lectura::cerveau::kSettingJournal));
}

void DesktopChecks::cerveauParseAnalysis() {
    using namespace lectura::cerveau;
    QString error;
    QVERIFY(parseAnalysis(QByteArray("{pas du json"), QStringLiteral("abc"), &error).empty());
    QCOMPARE(error, QStringLiteral("bad_response"));
    QVERIFY(parseAnalysis(QByteArray(R"({"results":[]})"), QStringLiteral("abc"), &error).empty());
    QCOMPARE(error, QStringLiteral("no_lines"));

    // Index absent côté serveur : aucune proposition, même si top3 est présent.
    const auto absent = parseAnalysis(QByteArray(R"({"results":[{"line":1,"text":"Un.","top3":[{"id":"a","title":"A","score":0.9}],
        "index_state":"à vérifier","atlas_sha256":"abc","reason":"encodeur indisponible"}]})"), QStringLiteral("abc"), &error);
    QCOMPARE(int(absent.size()), 1);
    QCOMPARE(absent[0].advice.reasonCode, QStringLiteral("index_absent"));
    QVERIFY(!absent[0].advice.proposals.size());
    QVERIFY(absent[0].advice.proposals.empty());

    // Empreinte Atlas vide côté Lectura : pas de proposition ; score hors bornes ignoré ; trois fiches au plus.
    const auto mismatch = parseAnalysis(QByteArray(R"({"results":[{"line":1,"text":"Un.","top3":[{"id":"a","title":"A","score":0.9}],
        "index_state":"valide","atlas_sha256":"abc"}]})"), QString(), &error);
    QCOMPARE(mismatch[0].advice.reasonCode, QStringLiteral("atlas_mismatch"));
    const auto bounded = parseAnalysis(QByteArray(R"({"results":[{"line":1,"text":"Un.","top3":[
        {"id":"a","title":"A","score":1.5},{"id":"b","title":"B","score":0.9},{"id":"c","title":"C","score":0.8},
        {"id":"d","title":"D","score":0.7},{"id":"e","title":"E","score":0.6}],"index_state":"valide","atlas_sha256":"abc",
        "model_sha256":"m","tokenizer_version":"t"}]})"), QStringLiteral("abc"), &error);
    QCOMPARE(bounded[0].advice.status, QStringLiteral("ready"));
    QCOMPARE(int(bounded[0].advice.proposals.size()), 3);
    QCOMPARE(bounded[0].advice.proposals[0].cardId, QStringLiteral("b"));  // « a » a un score hors bornes : rejetée
    QCOMPARE(bounded[0].advice.modelSha256, QStringLiteral("m"));
    QVERIFY(summarize(bounded, QString()).contains(QStringLiteral("1 phrase(s), 1 avec des fiches")));
    QVERIFY(summarize({}, QStringLiteral("server_absent")).contains(QStringLiteral("serveur local")));
}

void DesktopChecks::cerveauServerAbsent() {
    // Un port libre puis fermé : personne n’écoute, la retombée doit être propre.
    QTcpServer probe;
    QVERIFY(probe.listen(QHostAddress::LocalHost, 0));
    const int port = probe.serverPort();
    probe.close();
    qputenv("CERVEAU_SERVEUR_PORT", QByteArray::number(port));
    QSettings().setValue(QString::fromLatin1(lectura::cerveau::kSettingEnabled), true);
    lectura::cerveau::LocalClient client;
    QSignalSpy spy(&client, &lectura::cerveau::LocalClient::finished);
    QVERIFY(!client.analyze(QStringLiteral("Bonjour."), QStringLiteral("auto"), QStringLiteral("abc")).isEmpty());
    QVERIFY(spy.wait(10000));
    QCOMPARE(spy.first().at(1).toString(), QStringLiteral("server_absent"));
    QVERIFY(client.lines().empty());
    QSettings().remove(QString::fromLatin1(lectura::cerveau::kSettingEnabled));
    qunsetenv("CERVEAU_SERVEUR_PORT");
}

void DesktopChecks::cerveauServerReply() {
    // Faux serveur sur la boucle locale : vérifie la requête (hôte, chemin, texte) et la réponse lue.
    QTcpServer server;
    QVERIFY(server.listen(QHostAddress::LocalHost, 0));
    const int port = server.serverPort();
    qputenv("CERVEAU_SERVEUR_PORT", QByteArray::number(port));
    QSettings().setValue(QString::fromLatin1(lectura::cerveau::kSettingEnabled), true);
    const QByteArray answer = R"({"results":[
        {"line":1,"text":"Bonjour.","top3":[{"id":"a","title":"A","score":0.9},{"id":"b","title":"B","score":0.8},
          {"id":"c","title":"C","score":0.7},{"id":"d","title":"D","score":0.6}],
          "index_state":"valide","atlas_sha256":"abc","model_sha256":"m","tokenizer_version":"t","decision":"à vérifier","reason":"x"},
        {"line":2,"text":"Autre.","top3":[{"id":"e","title":"E","score":0.5}],"index_state":"valide","atlas_sha256":"ancienne"}]})";
    QByteArray request;
    bool answered = false;
    QObject::connect(&server, &QTcpServer::newConnection, &server, [&] {
        QTcpSocket *socket = server.nextPendingConnection();
        socket->setParent(&server);
        QObject::connect(socket, &QTcpSocket::readyRead, socket, [&, socket] {
            request += socket->readAll();
            const int split = request.indexOf("\r\n\r\n");
            if (split < 0 || answered) return;
            const QByteArray head = request.left(split).toLower();
            const int at = head.indexOf("content-length:");
            const int end = at < 0 ? -1 : head.indexOf("\r\n", at);
            const int length = at < 0 ? 0 : head.mid(at + 15, end < 0 ? -1 : end - at - 15).trimmed().toInt();
            if (request.size() < split + 4 + length) return;
            answered = true;
            socket->write("HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: "
                          + QByteArray::number(answer.size()) + "\r\nConnection: close\r\n\r\n" + answer);
            socket->disconnectFromHost();
        });
    });

    lectura::cerveau::LocalClient client;
    QSignalSpy spy(&client, &lectura::cerveau::LocalClient::finished);
    client.analyze(QStringLiteral("Bonjour."), QStringLiteral("auto"), QStringLiteral("abc"));
    QVERIFY(spy.wait(10000));
    QCOMPARE(spy.first().at(1).toString(), QString());
    QCOMPARE(client.lines().size(), size_t(2));
    QCOMPARE(client.lines()[0].advice.status, QStringLiteral("ready"));
    QCOMPARE(client.lines()[0].advice.proposals.size(), size_t(3));
    QCOMPARE(client.lines()[1].advice.reasonCode, QStringLiteral("atlas_mismatch"));
    QCOMPARE(client.requestsStarted(), 1);

    const int headEnd = request.indexOf("\r\n\r\n");
    const QByteArray head = request.left(headEnd);
    QVERIFY(head.startsWith("POST /api/analyze HTTP/1.1"));
    QVERIFY(head.contains("Host: 127.0.0.1:" + QByteArray::number(port)));
    QVERIFY(request.mid(headEnd + 4).contains("\"text\":\"Bonjour.\""));

    QSettings().remove(QString::fromLatin1(lectura::cerveau::kSettingEnabled));
    qunsetenv("CERVEAU_SERVEUR_PORT");
}

QTEST_MAIN(DesktopChecks)
#include "checks.moc"
