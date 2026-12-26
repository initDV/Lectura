#include "window.hpp"
#include "atlas.hpp"
#include "siwis.hpp"
#include "kokoro.hpp"
#include "cerveau.hpp"
#include "atlas_fingerprint.hpp"

#include <stdexcept>
#include "transcript.hpp"
#include "video.hpp"
#include "library_dialog.hpp"
#include "atlas_dialog.hpp"
#include "media_dialog.hpp"
#include "about_dialog.hpp"
#include <QTextBlockFormat>
#include <QSpinBox>
#include <QTextCursor>
#include <QTextDocument>
#include "release.hpp"
#include "draft.hpp"
#include "journal.hpp"
#include "tutorial_dialog.hpp"
#include "holo_catalog.hpp"
#include "holo_panel.hpp"
#include "holo_show.hpp"
#include "mp3.hpp"
#include "subtitles.hpp"

#include <QAction>
#include <QApplication>
#include <QButtonGroup>
#include <QGridLayout>
#include <QCheckBox>
#include <QCloseEvent>
#include <QComboBox>
#include <QDateTime>
#include <QDesktopServices>
#include <QDir>
#include <QFileDialog>
#include <QFile>
#include <QFileInfo>
#include <QFontDatabase>
#include <QFrame>
#include <QHBoxLayout>
#include <QIcon>
#include <QInputDialog>
#include <QLabel>
#include <QLineEdit>
#include <QMenu>
#include <QMessageBox>
#include <QPlainTextEdit>
#include <QProgressDialog>
#include <QPalette>
#include <QPushButton>
#include <QProgressBar>
#include <QMediaDevices>
#include <QSignalBlocker>
#include <QToolButton>
#include <QFontMetrics>
#include <QRegularExpression>
#include <QHash>
#include <QFile>
#include <QColorDialog>
#include <QDoubleSpinBox>
#include <QSpinBox>
#include <QPainter>
#include <QEvent>
#include <QElapsedTimer>
#include <QSettings>
#include <QShortcut>
#include <QSignalBlocker>
#include <QSlider>
#include <QScrollArea>
#include <QSplitter>
#include <QStackedWidget>
#include <QStandardPaths>
#include <QTextEdit>
#include <QUrl>
#include <QVBoxLayout>
#include <QtConcurrentRun>
#include <algorithm>
#include <cmath>

namespace lectura {
namespace {
// Jetons d’un thème, dans l’ordre de tokenNames (valeurs de src/ui/styles/themes.css).
struct ThemeTokens { const char *id; const char *label; const char *values[22]; };
const char *const tokenNames[22] = {"bg", "surface", "surface2", "border", "text", "textStrong", "muted", "mutedText",
    "accent", "accentText", "accent2", "danger", "ok", "warn", "focus", "termBg", "termBord", "radius", "radiusLg",
    "violet", "violetFill", "termBar"};
#include "themes.inc"
const ThemeTokens &themeFor(const QString &id) {
    for (const auto &theme : themeTable) if (id == QString::fromUtf8(theme.id)) return theme;
    return themeTable[0];
}
}

QStringList themeIds() { QStringList out; for (const auto &theme : themeTable) out << QString::fromUtf8(theme.id); return out; }
QStringList themeLabels() { QStringList out; for (const auto &theme : themeTable) out << QString::fromUtf8(theme.label); return out; }

namespace {
// Lot 1 : polices, lisibilité et format, partagés par l’interface, le terminal et l’export.
QStringList fontChoices() {
    return {QStringLiteral("Système"), QStringLiteral("JetBrains Mono"), QStringLiteral("Inter"),
            QStringLiteral("Lora"), QStringLiteral("Nunito"), QStringLiteral("Atkinson Hyperlegible")};
}
int interfaceSize() { return std::clamp(QSettings().value(QStringLiteral("interface/taille"), 13).toInt(), 10, 22); }
ReadingLook savedReading() {
    const auto standard = readingPreset(QStringLiteral("Standard"));
    QSettings settings;
    ReadingLook look;
    look.letter = settings.value(QStringLiteral("lecture/interlettrage"), standard.letter).toDouble();
    look.word = settings.value(QStringLiteral("lecture/mots"), standard.word).toDouble();
    look.line = settings.value(QStringLiteral("lecture/lignes"), standard.line).toInt();
    look.margin = settings.value(QStringLiteral("lecture/marges"), standard.margin).toInt();
    return readingClamp(look);
}
// Format de la vidéo : même réglage que l’export (export/format). L’ancien « export/portrait » reste lu.
QString savedVideoRatio() {
    if (QSettings().contains(QStringLiteral("export/format"))) return QSettings().value(QStringLiteral("export/format")).toString();
    if (QSettings().contains(QStringLiteral("export/portrait")))
        return QSettings().value(QStringLiteral("export/portrait")).toBool() ? QStringLiteral("9:16") : QStringLiteral("16:9");
    return QStringLiteral("9:16");
}
// Hauteur de ligne en pourcentage, appliquée à tous les blocs d’un document.
void setLineHeight(QTextDocument *document, int percent) {
    QTextCursor cursor(document);
    cursor.select(QTextCursor::Document);
    QTextBlockFormat format;
    format.setLineHeight(percent, QTextBlockFormat::ProportionalHeight);
    cursor.mergeBlockFormat(format);
}
}  // namespace

// Polices libres (OFL) de assets/fonts, chargées une seule fois, avant le thème.
void registerFonts(const QString &assets) {
    static bool loaded = false;
    if (loaded) return;
    loaded = true;
    QFontDatabase::addApplicationFont(QDir(assets).filePath(QStringLiteral("jetbrains-mono.ttf")));
    const QDir fonts(QDir(assets).filePath(QStringLiteral("fonts")));
    for (const auto &file : fonts.entryList({QStringLiteral("*.ttf")}, QDir::Files)) QFontDatabase::addApplicationFont(fonts.filePath(file));
}

void applyTheme(const QString &assets, const QString &id) {
    const auto &theme = themeFor(id);
    QHash<QString, const char *> tokens;
    for (int i = 0; i < 22; ++i) tokens.insert(QString::fromLatin1(tokenNames[i]), theme.values[i]);
    QFile file(QDir(assets).filePath("theme.qss"));
    const QString model = file.open(QIODevice::ReadOnly) ? QString::fromUtf8(file.readAll()) : QString();
    // Chaque jeton @nom est remplacé ; un nom inconnu reste tel quel.
    static const QRegularExpression token(QStringLiteral("@([A-Za-z0-9]+)"));
    QString sheet;
    qsizetype last = 0;
    auto matches = token.globalMatch(model);
    while (matches.hasNext()) {
        const auto match = matches.next();
        sheet += model.mid(last, match.capturedStart() - last);
        const char *value = tokens.value(match.captured(1), nullptr);
        sheet += value ? QString::fromLatin1(value) : match.captured(0);
        last = match.capturedEnd();
    }
    sheet += model.mid(last);
    // Taille de l’interface : les tailles « font-size » du thème sont mises à l’échelle depuis 13 px.
    const double scale = interfaceSize() / 13.0;
    QString scaled;
    qsizetype cut = 0;
    static const QRegularExpression fontSize(QStringLiteral("font-size:\\s*(\\d+)px"));
    auto sizes = fontSize.globalMatch(sheet);
    while (sizes.hasNext()) {
        const auto size = sizes.next();
        scaled += sheet.mid(cut, size.capturedStart() - cut);
        scaled += QStringLiteral("font-size: %1px").arg(std::lround(size.captured(1).toDouble() * scale));
        cut = size.capturedEnd();
    }
    scaled += sheet.mid(cut);
    sheet = scaled;
    QPalette palette;
    palette.setColor(QPalette::Window, QColor(tokens.value("surface")));
    palette.setColor(QPalette::WindowText, QColor(tokens.value("text")));
    palette.setColor(QPalette::Base, QColor(tokens.value("surface")));
    palette.setColor(QPalette::AlternateBase, QColor(tokens.value("surface2")));
    palette.setColor(QPalette::Text, QColor(tokens.value("text")));
    palette.setColor(QPalette::Button, QColor(tokens.value("surface2")));
    palette.setColor(QPalette::ButtonText, QColor(tokens.value("textStrong")));
    palette.setColor(QPalette::PlaceholderText, QColor(tokens.value("mutedText")));
    palette.setColor(QPalette::Highlight, QColor(tokens.value("accent")));
    palette.setColor(QPalette::HighlightedText, QColor(tokens.value("accentText")));
    QApplication::setPalette(palette);
    // Police de l’interface (réglage) et interlettrage des textes ; la taille est celle du réglage.
    const auto family = QSettings().value(QStringLiteral("interface/police"), QStringLiteral("Système")).toString();
    QFont font = QApplication::font();
    if (family != QStringLiteral("Système") && QFontDatabase::hasFamily(family)) font = QFont(family);
    font.setPixelSize(interfaceSize());
    const auto look = savedReading();
    font.setLetterSpacing(QFont::AbsoluteSpacing, look.letter);
    font.setWordSpacing(look.word);
    QApplication::setFont(font);
    qApp->setStyleSheet(sheet);
}

namespace {
constexpr int maxText = 12000;
// Décor du studio : clés du projet, libellés et valeurs par défaut (comme src/modules/aicha/decor.js).
const QStringList decorKeys = {"mur", "sol", "horizon", "neon"};
const QStringList decorNames = {"Mur", "Sol", "Horizon", "Néon"};
// Décor de scène : réglage de l’application, comme sur Android (db.settings.decor), pas du projet.
// Seules les couleurs modifiées sont gardées ; le projet en reçoit une copie à l’ouverture et à chaque changement.
QJsonObject appDecor() {
    QSettings settings;
    QJsonObject decor;
    settings.beginGroup(QStringLiteral("decor"));
    for (const auto &key : decorKeys)
        if (settings.contains(key)) decor[key] = settings.value(key).toString();
    settings.endGroup();
    return decor;
}
void useAppDecor(QJsonObject &project) {
    const auto decor = appDecor();
    if (decor.isEmpty()) project.remove(QStringLiteral("decor"));
    else project[QStringLiteral("decor")] = decor;
}
const QStringList decorDefaults = {"#28324d", "#211a33", "#5ba5c9", "#c67fa6"};
// Fond du projet (reglages.fond) par défaut, comme Android (Project.java).
const QString defaultFond = QStringLiteral("#0d0d12");
long seconds(double ms) { return long(std::max(0., ms) / 1000.); }
QString time(double ms) {
    const auto s = seconds(ms);
    return QString("%1:%2").arg(s/60, 2, 10, QLatin1Char('0')).arg(s%60, 2, 10, QLatin1Char('0'));
}
// Icône d’une section : tracé de src/ui/icons.js, dessiné par librsvg dans la couleur donnée.
QPixmap sectionPixmap(const QString &path, const QColor &color) {
    const auto svg = QStringLiteral("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%1' "
                                    "stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><path d='%2'/></svg>")
                         .arg(color.name(), path);
    return QPixmap::fromImage(rasterize(svg.toUtf8(), QSize(48, 48)));
}
QLabel *label(const QString &text, const char *name = "") {
    auto *out = new QLabel(text); out->setObjectName(QLatin1String(name)); out->setTextFormat(Qt::PlainText); return out;
}
QPushButton *button(const QString &text, const char *name = "") {
    auto *out = new QPushButton(text); out->setObjectName(QLatin1String(name)); out->setCursor(Qt::PointingHandCursor); return out;
}
QFrame *card() { auto *out = new QFrame; out->setProperty("card", true); return out; }
QString documentPath() {
    const auto docs = QStandardPaths::writableLocation(QStandardPaths::DocumentsLocation);
    return docs.isEmpty() || !QDir(docs).exists() ? QDir::homePath() : docs;
}
QString suggestedName(const QJsonObject &p, const QString &ext) {
    auto name = p.value("titre").toString().simplified().left(100);
    name.replace('/', '-').replace('\\', '-');
    return (name.isEmpty() ? QString("Lectura") : name) + ext;
}
QString ensureExtension(QString path, const QString &extension) {
    if (!path.endsWith(extension, Qt::CaseInsensitive)) path.append(extension);
    return path;
}
}

// Chargement : une tuile par phrase. Les tuiles s’allument au fil de la préparation réelle.
class TileLoader final : public QWidget {
public:
    explicit TileLoader(QWidget *parent = nullptr) : QWidget(parent) {
        setMinimumHeight(150);
        breath.setInterval(40);
        connect(&breath, &QTimer::timeout, this, [this] { phase = std::fmod(phase + 0.04, 1.0); update(); });
    }
    void start(int sentences) { total = std::max(0, sentences); done = 0; phase = 0; breath.start(); update(); }
    void setDone(int count) { done = std::clamp(count, 0, total); update(); }
    void stop() { breath.stop(); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const int count = std::max(1, total);
        const int cols = std::min(count, std::max(10, (count + 15) / 16));
        const int rows = (count + cols - 1) / cols;
        const double baseGap = 5, baseTile = 14, maxHeight = 240, labelHeight = 26;
        const double byWidth = (width() - (cols - 1) * baseGap) / cols;
        const double byHeight = (maxHeight - (rows - 1) * baseGap) / rows;
        const double tile = std::max(3.0, std::min({baseTile, byWidth, byHeight}));
        const double gap = std::min(baseGap, tile * 0.36);
        const double gridWidth = cols * tile + (cols - 1) * gap, gridHeight = rows * tile + (rows - 1) * gap;
        const double left = std::max(0.0, (width() - gridWidth) / 2);
        const double top = std::max(0.0, (height() - labelHeight - gridHeight) / 2);
        const double pi = std::acos(-1.0);
        const double breathing = 0.55 + 0.45 * std::fabs(std::sin(phase * pi));
        const QColor accent("#d7202f"), idle("#2c2c31");
        const int lit = std::min(done, count);
        p.setPen(Qt::NoPen);
        for (int i = 0; i < count; ++i) {
            const int row = i / cols, col = i % cols;
            QColor color = i < lit ? accent : idle;
            if (i == lit && lit < total) color.setAlphaF(breathing);
            p.setBrush(color);
            p.drawRoundedRect(QRectF(left + col * (tile + gap), top + row * (tile + gap), tile, tile), tile * 0.28, tile * 0.28);
        }
        // Pas de « terminé » tant que la préparation continue : la carte disparaît à la fin.
        QFont f = font(); f.setPointSize(10); p.setFont(f);
        p.setPen(QColor("#8d8d95"));
        const QString text = total == 0 ? QStringLiteral("Préparation…")
            : QStringLiteral("Phrase %1 sur %2").arg(std::min(done + 1, total)).arg(total);
        p.drawText(QRectF(0, height() - labelHeight, width(), labelHeight), Qt::AlignCenter, text);
    }
private:
    int total = 0, done = 0;
    double phase = 0;
    QTimer breath;
};

// Ouverture : « Lectura » s’écrit lettre par lettre, un trait rouge s’étend, puis le voile se dissout.
// Durée fixe de 5 s : le clic ne l’interrompt pas (les clics ne passent pas à la fenêtre dessous).
class IntroLayer final : public QWidget {
public:
    static constexpr int total = 5000, fade = 700, step = 190, letter = 420, sweepStart = 80, sweep = 600;
    explicit IntroLayer(QWidget *parent) : QWidget(parent) {
        setAttribute(Qt::WA_NoMousePropagation);
        setGeometry(parent->rect());
        parent->installEventFilter(this);
        clock.start();
        frame.setInterval(16);
        connect(&frame, &QTimer::timeout, this, [this] {
            if (clock.elapsed() >= total) { frame.stop(); deleteLater(); return; }
            update();
        });
        frame.start();
        show(); raise();
    }
    ~IntroLayer() override { if (parentWidget()) parentWidget()->removeEventFilter(this); }
protected:
    bool eventFilter(QObject *watched, QEvent *event) override {
        if (watched == parentWidget() && event->type() == QEvent::Resize) setGeometry(parentWidget()->rect());
        return QWidget::eventFilter(watched, event);
    }
    void paintEvent(QPaintEvent *) override {
        const double t = double(clock.elapsed());
        const double alpha = t < total - fade ? 1.0 : std::max(0.0, (total - t) / fade);
        QPainter p(this);
        p.setOpacity(alpha);
        p.fillRect(rect(), QColor("#0b0b0c"));
        QFont f = font(); f.setPointSize(44); f.setBold(true); p.setFont(f);
        const QFontMetrics metrics(f);
        const QString word = QStringLiteral("Lectura");
        int wordWidth = 0;
        for (const QChar c : word) wordWidth += metrics.horizontalAdvance(c);
        double x = (width() - wordWidth) / 2.0;
        const double baseline = height() / 2.0 - 4;
        for (int i = 0; i < word.size(); ++i) {
            const double k = std::clamp((t - i * step) / letter, 0.0, 1.0), ease = 1 - (1 - k) * (1 - k);
            p.setPen(QColor(255, 255, 255, int(255 * ease)));
            p.drawText(QPointF(x, baseline + (1 - ease) * 14), QString(word.at(i)));
            x += metrics.horizontalAdvance(word.at(i));
        }
        const double writeEnd = (word.size() - 1) * step + letter;
        const double s = std::clamp((t - (writeEnd - sweepStart)) / sweep, 0.0, 1.0);
        const double lineWidth = 96 * s * s * (3 - 2 * s);
        p.setPen(Qt::NoPen);
        p.setBrush(QColor("#d7202f"));
        p.drawRoundedRect(QRectF(width() / 2.0 - lineWidth / 2, baseline + 18, lineWidth, 3), 1.5, 1.5);
    }
private:
    QElapsedTimer clock;
    QTimer frame;
};

Window::Window(const QString &assets) : assetPath(assets), characters(catalogue(QDir(assets).filePath("characters"))) {
    // Police du terminal (JetBrains Mono, OFL) : chargée une seule fois, comme sur Android.
    registerFonts(assets);
    ui(assets);
    draftFile = draft::defaultPath();
    if (const auto kept = draft::load(draftFile)) {
        // Brouillon repris comme sur Android : texte, personnage, réglages ; le chemin et l’état « modifié » sont gardés.
        readProject(kept->project, kept->projectPath);
        if (QFileInfo(kept->audioPath).isFile()) audioPath = kept->audioPath;
        dirty = kept->dirty;
        updateTitle();
        notify("Brouillon retrouvé : le projet est repris tel qu’il était.");
    } else {
        readProject(newProject(), {});  // Comme Android : éditeur vide sans brouillon (l’exemple vient du tutoriel)
    }
    connect(&draftTimer, &QTimer::timeout, this, &Window::autosave);
    draftTimer.start(5000);
    const QSettings settings;
    restoreGeometry(settings.value("window/geometry").toByteArray());
    connect(&job, &QFutureWatcher<Prepared>::finished, this, &Window::prepared);
    connect(&player, &Transport::changed, this, [this] { controls(); refresh(); });
    connect(&player, &Transport::audioError, this, [this](const QString &error) { notify(error, true); });
    connect(&encoder, &QFutureWatcher<Exported>::finished, this, &Window::videoFinished);
    connect(&timer, &QTimer::timeout, this, [this] {
        player.poll(); refresh(); videoProgress();
        if (preparing && progress) loader->setDone(progress->load());
    });
    timer.start(40);
}
Window::~Window() {
    if (cancel) cancel->store(true);
    if (cancelVideo) cancelVideo->store(true);
    job.waitForFinished();
    encoder.waitForFinished();
}

namespace {
// Colonne de contenu d’une page du panneau (même marge que les pages Android).
QVBoxLayout *column(QWidget *owner) {
    auto *layout = new QVBoxLayout(owner);
    layout->setContentsMargins(16, 14, 16, 14); layout->setSpacing(10); layout->setAlignment(Qt::AlignTop);
    return layout;
}
// Page défilante, pour les sections dont le contenu peut dépasser la hauteur de la fenêtre.
QScrollArea *scrolled(QWidget *owner) {
    auto *scroll = new QScrollArea;
    scroll->setWidgetResizable(true); scroll->setFrameShape(QFrame::NoFrame);
    scroll->setHorizontalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
    scroll->setWidget(owner);
    return scroll;
}
QLabel *note(const QString &text) { auto *out = label(text, "notice"); out->setWordWrap(true); return out; }
}

void Window::ui(const QString &assets) {
    resize(1280, 800);
    setMinimumSize(900, 640);  // largeur minimale du studio : 900 px (jusqu’à 2560 px sans texte coupé)
    auto *root = new QWidget;
    setCentralWidget(root);
    auto *main = new QVBoxLayout(root);
    main->setContentsMargins(0, 0, 0, 0); main->setSpacing(0);

    // En-tête : marque et fichiers.
    auto *headerBar = new QFrame; headerBar->setObjectName("header");
    chrome << headerBar;
    auto *header = new QHBoxLayout(headerBar);
    header->setContentsMargins(14, 8, 14, 8); header->setSpacing(10);
    auto *mark = new QLabel;
    mark->setPixmap(QIcon(QDir(assets).filePath("lectura.png")).pixmap(34, 34));
    mark->setFixedSize(38, 38); mark->setAlignment(Qt::AlignCenter);
    header->addWidget(mark);
    header->addWidget(label("Lectura", "brand"));
    header->addWidget(label("STUDIO DE LECTURE · LINUX", "eyebrow"), 0, Qt::AlignVCenter);
    header->addStretch();
    auto *make = button("Nouveau"), *libraryButton = button("Bibliothèque…", "libraryButton"), *open = button("Ouvrir…"),
        *write = button("Enregistrer"), *more = button("Plus ▾");
    for (auto *control : {make, libraryButton, open, write, more}) header->addWidget(control);
    main->addWidget(headerBar);

    auto *body = new QHBoxLayout; body->setContentsMargins(0, 0, 0, 0); body->setSpacing(0);
    main->addLayout(body, 1);

    // Colonne des sections, dans le même ordre que le studio Android.
    // Même ordre que la barre Android : … Réglages (Plus), Cerveau, Appli, HOLO.
    const QStringList names = {"Projet", "Persos", "Décors", "Texte", "Caméra", "Export", "Réglages", "Cerveau", "Appli", "HOLO"};
    // Page affichée par onglet : Cerveau et HOLO partagent le panneau HOLO/Cerveau existant.
    const QVector<int> pageFor = {0, 1, 2, 3, 4, 5, 6, 8, 7, 8};
    // Icônes de section (src/ui/icons.js) : nom complet en info-bulle et pour les lecteurs d’écran.
    const QStringList glyphs = {
        QStringLiteral("M3 6h6l2 2h10v11H3z"),
        QStringLiteral("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z M8 14c1 1.5 2.5 2 4 2s3-.5 4-2 M9 9.5v.5 M15 9.5v.5"),
        QStringLiteral("m12 3 9 5-9 5-9-5z M3 12l9 5 9-5 M3 16l9 5 9-5"),
        QStringLiteral("M3 5h18v14H3z M7 10c-.6-.7-2-.8-2 .5s1.4 1.2 2 1.8 M13 10c-.6-.7-2-.8-2 .5s1.4 1.2 2 1.8 M16 10h3 M16 13h3"),
        QStringLiteral("M3 8h4l2-3h6l2 3h4v11H3z M12 17a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z"),
        QStringLiteral("M12 4v11 M7 11l5 5 5-5 M4 20h16"),
        QStringLiteral("M4 6h10 M18 6h2 M4 12h4 M12 12h8 M4 18h12 M16 4v4 M10 10v4 M18 16v4"),
        QStringLiteral("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z M12 11v6 M12 7.5v.5"),
        QStringLiteral("M9 4a3 3 0 0 0-3 3v1a3 3 0 0 0-2 5 3 3 0 0 0 2 5 3 3 0 0 0 3 3 M15 4a3 3 0 0 1 3 3v1a3 3 0 0 1 2 5 3 3 0 0 1-2 5 3 3 0 0 1-3 3 M12 4v16"),
        QStringLiteral("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z M12 11v6 M12 7.5v.5"),
        QStringLiteral("M12 3v6 M12 15v6 M3 12h6 M15 12h6"),
    };
    auto *rail = new QFrame; rail->setObjectName("rail");
    // Largeur d’entrée d’après le plus long nom dans la police réelle : un libellé n’est plus coupé (74 px au minimum).
    int tabWidth = 74;
    for (const auto &name : names) tabWidth = std::max(tabWidth, rail->fontMetrics().horizontalAdvance(name) + 22);
    rail->setFixedWidth(tabWidth + 16);
    chrome << rail;
    auto *railLayout = new QVBoxLayout(rail);
    railLayout->setContentsMargins(8, 10, 8, 10); railLayout->setSpacing(6);
    auto *sections = new QButtonGroup(rail);
    QVector<QToolButton *> railTabs;
    for (int i = 0; i < names.size(); ++i) {
        // Icône avec le nom dessous, comme la barre Android.
        auto *tab = new QToolButton;
        tab->setCheckable(true); tab->setCursor(Qt::PointingHandCursor);
        tab->setProperty("rail", true); tab->setFixedSize(tabWidth, 62); tab->setIconSize(QSize(24, 24));
        tab->setToolButtonStyle(Qt::ToolButtonTextUnderIcon); tab->setText(names[i]);
        tab->setAccessibleName(names[i]);
        tab->setToolTip(i < 9 ? QStringLiteral("%1 (Ctrl+%2)").arg(names[i]).arg(i + 1) : names[i]);
        sections->addButton(tab, i);
        railLayout->addWidget(tab);
        railTabs.append(tab);
    }
    railLayout->addStretch();
    // Couleur au repos et couleur de la section active : suivent le thème choisi.
    const auto paintRail = [railTabs, glyphs](const QString &themeId) {
        const auto &theme = themeFor(themeId);
        const QColor idle(theme.values[7]), active(theme.values[5]);
        for (int i = 0; i < railTabs.size(); ++i) {
            QIcon icon;
            icon.addPixmap(sectionPixmap(glyphs[i], idle), QIcon::Normal, QIcon::Off);
            icon.addPixmap(sectionPixmap(glyphs[i], active), QIcon::Normal, QIcon::On);
            railTabs[i]->setIcon(icon);
        }
    };
    paintRail(QSettings().value("appearance/theme", "noir-rouge").toString());
    body->addWidget(rail);

    // Centre : scène, terminal et barre de lecture.
    auto *center = new QVBoxLayout; center->setContentsMargins(12, 12, 12, 10); center->setSpacing(10);
    auto *sceneHead = new QHBoxLayout;
    sceneHead->addWidget(label("APERÇU", "eyebrow")); sceneHead->addStretch();
    presentButton = button("Présenter", "presentation");
    presentButton->setAccessibleName("Présentation plein écran");
    sceneHead->addWidget(presentButton);
    character = label({}, "chip"); sceneHead->addWidget(character, 0, Qt::AlignVCenter);
    center->addLayout(sceneHead);
    content = new QWidget; content->setObjectName("sceneContent");
    auto *canvas = new QHBoxLayout(content); canvas->setContentsMargins(0, 0, 0, 0); canvas->setSpacing(10);
    stage = new Stage(assets); canvas->addWidget(stage, 6);
    console = new QFrame; console->setObjectName("console"); console->setMinimumWidth(190);
    auto *log = new QVBoxLayout(console);
    log->setContentsMargins(12, 10, 12, 9); log->setSpacing(6);
    auto *bar = new QHBoxLayout;
    bar->addWidget(label("●", "liveDot")); bar->addWidget(label("TERMINAL", "eyebrow"));
    consoleTitle = label(QString(), "hint"); consoleTitle->setObjectName("consoleTitle"); consoleTitle->setVisible(false);
    bar->addWidget(consoleTitle); bar->addStretch();
    bar->addWidget(label("LECTURA / 01", "hint")); log->addLayout(bar);
    terminal = new QTextEdit; terminal->setObjectName("terminal"); terminal->setReadOnly(true); terminal->setAcceptRichText(false);
    terminal->setFont(QFontDatabase::systemFont(QFontDatabase::FixedFont)); terminal->setAccessibleName("Terminal de lecture");
    terminal->setPlaceholderText("Le texte s’affichera ici au rythme de la lecture.");
    log->addWidget(terminal, 1); canvas->addWidget(console, 4);
    chrome << console;
    center->addWidget(content, 1);
    loader = new TileLoader; loader->hide(); center->addWidget(loader, 1);

    auto *deck = new QFrame; deck->setObjectName("deck");
    auto *transport = new QVBoxLayout(deck); transport->setContentsMargins(14, 10, 14, 10); transport->setSpacing(8);
    auto *seekLine = new QHBoxLayout; seekLine->setSpacing(9);
    seek = new QSlider(Qt::Horizontal); seek->setObjectName("seek"); seek->setAccessibleName("Position de lecture");
    seek->setRange(0, 0); seek->setSingleStep(1000); seek->setPageStep(5000);
    seekLine->addWidget(seek, 1);
    transport->addLayout(seekLine);
    auto *controlsLine = new QHBoxLayout; controlsLine->setSpacing(7);
    auto *back = button("−5 s", "seekBack"), *forward = button("+5 s", "seekForward");
    read = button("▶  Lire", "playPause"); read->setProperty("primary", true); read->setMinimumWidth(108);
    read->setToolTip("Lancer, mettre en pause ou reprendre (Ctrl+Entrée)");
    stop = button("Arrêter", "stop");
    timecode = label("00:00 / 00:00", "timecode");
    // Volume de la voix ; Ctrl+M coupe ou rétablit le son. Gardé entre les lancements.
    volume = new QSlider(Qt::Horizontal); volume->setObjectName("volume"); volume->setAccessibleName("Volume de la voix");
    volume->setRange(0, 100); volume->setFixedWidth(120); volume->setToolTip("Volume de la voix");
    volume->setValue(std::clamp(QSettings().value("audio/volume", 100).toInt(), 0, 100));
    player.setVolume(volume->value() / 100.0);
    // Même ordre que la barre Android : Lire, Arrêter, −5 s, temps, +5 s, volume, Exporter.
    controlsLine->addWidget(read); controlsLine->addWidget(stop); controlsLine->addWidget(back);
    controlsLine->addWidget(timecode); controlsLine->addWidget(forward); controlsLine->addWidget(volume);
    auto *deckExport = button("Exporter", "deckExport");
    controlsLine->addStretch();
    controlsLine->addWidget(deckExport);
    phase = label("●  EN ATTENTE", "phase"); controlsLine->addWidget(phase);
    transport->addLayout(controlsLine);
    center->addWidget(deck);
    body->addLayout(center, 1);

    // Panneau de droite : une page par section.
    pages = new QStackedWidget; pages->setObjectName("panel");

    auto *projetPage = new QWidget; auto *projet = column(projetPage);
    projet->addWidget(label("01  /  PROJET", "eyebrow"));
    projet->addWidget(label("Ton texte", "heading"));
    title = new QLineEdit; title->setPlaceholderText("Titre du projet"); title->setMaxLength(200); title->setAccessibleName("Titre du projet");
    projet->addWidget(title);
    // Rendu, visible en un clic : format vidéo (même réglage que l’export), vitesse de la voix, volume.
    projet->addWidget(label("Format de la vidéo", "caption"));
    projectFormat = new QComboBox; projectFormat->setObjectName("projectFormat"); projectFormat->setAccessibleName("Format de la vidéo");
    projectFormat->addItem("YouTube · 16:9 · 1280 × 720", videoRatio(VideoFormat::Landscape));
    projectFormat->addItem("Carré · 1:1 · 720 × 720", videoRatio(VideoFormat::Square));
    projectFormat->addItem("TikTok · 9:16 · 720 × 1280", videoRatio(VideoFormat::Portrait));
    projectFormat->setCurrentIndex(std::max(0, projectFormat->findData(savedVideoRatio())));
    connect(projectFormat, &QComboBox::currentIndexChanged, this, [this] { QSettings().setValue("export/format", projectFormat->currentData().toString()); });
    projet->addWidget(projectFormat);
    auto *speedHead = new QHBoxLayout;
    speedHead->addWidget(label("Vitesse de la voix", "caption")); speedHead->addStretch();
    projectSpeedValue = label(QString(), "hint"); speedHead->addWidget(projectSpeedValue);
    projet->addLayout(speedHead);
    projectSpeed = new QSlider(Qt::Horizontal); projectSpeed->setObjectName("projectSpeed"); projectSpeed->setAccessibleName("Vitesse de la voix");
    projectSpeed->setRange(50, 200); projectSpeed->setSingleStep(5); projectSpeed->setPageStep(10); projectSpeed->setValue(115);
    projectSpeed->setToolTip("De 0,50 à 2,00 ; 1,15 par défaut");
    projet->addWidget(projectSpeed);
    connect(projectSpeed, &QSlider::valueChanged, this, [this] { refreshSpeed(); if (!projectSpeed->isSliderDown()) applySpeed(); });
    connect(projectSpeed, &QSlider::sliderReleased, this, [this] { applySpeed(); });
    refreshSpeed();
    projet->addWidget(label("Volume de la voix", "caption"));
    projectVolume = new QSlider(Qt::Horizontal); projectVolume->setObjectName("projectVolume"); projectVolume->setAccessibleName("Volume de la voix, dans Projet");
    projectVolume->setRange(0, 100); projectVolume->setValue(volume->value());
    projet->addWidget(projectVolume);
    connect(volume, &QSlider::valueChanged, this, [this](int value) { QSignalBlocker blocker(projectVolume); projectVolume->setValue(value); });
    connect(projectVolume, &QSlider::valueChanged, this, [this](int value) { volume->setValue(value); });
    script = new QPlainTextEdit; script->setObjectName("script"); script->setAccessibleName("Texte à lire");
    script->setPlaceholderText("Colle ou écris le texte à lire ici…"); script->setFixedHeight(92);  // environ quatre lignes ; « Agrandir » donne la place d’un long texte
    projet->addWidget(script);
    auto *hints = new QHBoxLayout;
    hints->addWidget(label("$ commande · # commentaire", "hint")); hints->addStretch();
    count = label("0", "hint"); count->setToolTip("Caractères · maximum 12 000"); hints->addWidget(count);
    projet->addLayout(hints);
    auto *edits = new QHBoxLayout; edits->setSpacing(7);
    auto *paste = button("Coller"), *clear = button("Effacer");
    expandText = button("Agrandir la zone de texte", "expandText"); expandText->setCheckable(true);
    connect(expandText, &QPushButton::toggled, this, [this](bool on) {
        script->setFixedHeight(on ? 340 : 92);
        expandText->setText(on ? QStringLiteral("Réduire la zone de texte") : QStringLiteral("Agrandir la zone de texte"));
    });
    edits->addWidget(paste); edits->addWidget(clear); edits->addWidget(expandText); edits->addStretch();
    projet->addLayout(edits);
    pages->addWidget(scrolled(projetPage));

    auto *personPage = new QWidget; auto *perso = column(personPage);
    perso->addWidget(label("02  /  PERSOS", "eyebrow"));
    perso->addWidget(label("Personnage", "heading"));
    perso->addWidget(note("Choisis le personnage qui lit ton texte. Le Robot Lectura peut aussi faire un pas de côté, montrer un horaire, s’incliner sur une question et saluer à la fin."));
    // Cartes des personnages, comme sur Android. La liste reste la valeur réelle (cachée) : les autres réglages la lisent.
    cast = new QComboBox; cast->setObjectName("cast"); cast->setAccessibleName("Personnage"); cast->setIconSize(QSize(24,24));
    for (const auto &art : characters) cast->addItem(QPixmap::fromImage(art.icon), art.name, art.id);
    auto *castGrid = new QGridLayout; castGrid->setSpacing(10);
    auto *castCards = new QButtonGroup(personPage);
    castCards->setExclusive(true);
    constexpr int castColumns = 3;
    for (int i = 0; i < characters.size(); ++i) {
        const auto &art = characters.at(i);
        auto *card = new QToolButton;
        card->setCheckable(true); card->setCursor(Qt::PointingHandCursor); card->setObjectName("castCard");
        card->setIcon(QIcon(QPixmap::fromImage(art.icon))); card->setIconSize(QSize(52, 52));
        card->setToolButtonStyle(Qt::ToolButtonTextUnderIcon); card->setText(art.name);
        card->setAccessibleName(art.name); card->setMinimumSize(96, 92);
        castCards->addButton(card, i);
        castGrid->addWidget(card, i / castColumns, i % castColumns);
    }
    perso->addLayout(castGrid);
    perso->addWidget(cast);
    cast->hide();
    connect(castCards, &QButtonGroup::idClicked, this, [this](int index) { cast->setCurrentIndex(index); });
    connect(cast, &QComboBox::currentIndexChanged, this, [castCards](int index) {
        if (auto *card = castCards->button(index)) card->setChecked(true);
    });
    if (auto *first = castCards->button(cast->currentIndex())) first->setChecked(true);
    // Mouvements : libellés Android (« Mouvements du personnage » : Calmes, Normaux, Vifs).
    perso->addWidget(label("Mouvements du personnage", "caption"));
    motion = new QComboBox; motion->setAccessibleName("Mouvements du personnage");
    motion->addItem("Normaux", "normal"); motion->addItem("Calmes", "calme"); motion->addItem("Vifs", "vif");
    perso->addWidget(motion);
    // Émotions du robot : case « automatiques » et explication, comme la carte Android.
    perso->addWidget(label("Émotions du robot", "caption"));
    emotions = new QCheckBox("Émotions automatiques d’après les mots du texte");
    perso->addWidget(emotions);
    perso->addWidget(note("Le robot réagit quand il prononce un mot chargé d’émotion : « bravo », « attention », « oups », « bonjour », « j’en ai marre »… Les yeux, les sourcils, la bouche, la tête et les bras bougent ensemble, et deux émotions proches se mélangent."));
    perso->addStretch();
    pages->addWidget(scrolled(personPage));

    auto *decorPage = new QWidget; auto *decor = column(decorPage);
    decor->addWidget(label("03  /  DÉCORS", "eyebrow"));
    decor->addWidget(label("Décor de scène", "heading"));
    for (int i = 0; i < 4; ++i) {
        decor->addWidget(label(decorNames[i], "caption"));
        decorButtons[i] = button(QString());
        decorButtons[i]->setAccessibleName("Couleur du décor : " + decorNames[i]);
        decor->addWidget(decorButtons[i]);
        connect(decorButtons[i], &QPushButton::clicked, this, [this, i] {
            QColor current(appDecor().value(decorKeys[i]).toString());
            if (!current.isValid()) current = QColor(decorDefaults[i]);
            const QColor picked = QColorDialog::getColor(current, this, "Couleur : " + decorNames[i]);
            if (!picked.isValid()) return;
            QSettings().setValue(QStringLiteral("decor/") + decorKeys[i], picked.name());
            useAppDecor(project);
            changed(false); setScene(); looks();
        });
    }
    auto *decorReset = button("Réinitialiser");
    decor->addWidget(decorReset);
    decor->addWidget(note("Les couleurs valent pour tous les projets et sont utilisées pour l’aperçu, la capture et la vidéo."));
    // Fond de la scène (Android : « Fond uni » et « Couleur de fond de la scène »). Le réglage est dans le projet (D32).
    decor->addWidget(label("Fond de la scène", "heading"));
    solidBackground = new QCheckBox("Fond uni, sans décor");
    solidBackground->setObjectName("solidBackground");
    decor->addWidget(solidBackground);
    fondButton = button(QString());
    fondButton->setAccessibleName("Couleur de fond de la scène");
    decor->addWidget(fondButton);
    connect(solidBackground, &QCheckBox::toggled, this, [this](bool on) {
        if (loading) return;
        auto reglages = project.value("reglages").toObject();
        reglages["fondUni"] = on; project["reglages"] = reglages;
        changed(false); setScene(); looks();
    });
    connect(fondButton, &QPushButton::clicked, this, [this] {
        QColor current(project.value("reglages").toObject().value("fond").toString());
        if (!current.isValid()) current = QColor(defaultFond);
        const QColor picked = QColorDialog::getColor(current, this, "Couleur de fond de la scène");
        if (!picked.isValid()) return;
        auto reglages = project.value("reglages").toObject();
        reglages["fond"] = picked.name(); project["reglages"] = reglages;
        changed(false); setScene(); looks();
    });
    decor->addStretch();
    connect(decorReset, &QPushButton::clicked, this, [this] {
        QSettings().remove(QStringLiteral("decor"));
        useAppDecor(project);
        changed(false); setScene(); looks();
    });
    pages->addWidget(scrolled(decorPage));

    auto *textPage = new QWidget; auto *texte = column(textPage);
    texte->addWidget(label("04  /  TEXTE", "eyebrow"));
    texte->addWidget(label("Importer un texte", "heading"));
    texte->addWidget(note("Le texte s’affiche dans le terminal au rythme de la lecture. Un fichier .txt remplace le projet ouvert."));
    auto *importText = button("Importer un fichier texte…");
    texte->addWidget(importText);
    auto *importSubs = button("Importer des sous-titres (SRT, VTT)…", "importSubtitles");
    auto *exportSubs = button("Exporter les sous-titres (SRT, VTT)…", "exportSubtitles");
    texte->addWidget(importSubs);
    texte->addWidget(exportSubs);
    texte->addWidget(label("Titre du terminal", "caption"));
    terminalTitleEdit = new QLineEdit; terminalTitleEdit->setObjectName("terminalTitle"); terminalTitleEdit->setMaxLength(60);
    terminalTitleEdit->setAccessibleName("Titre du terminal"); terminalTitleEdit->setPlaceholderText("Aucun titre");
    texte->addWidget(terminalTitleEdit);
    texte->addWidget(label("Police du terminal", "caption"));
    terminalFontBox = new QComboBox; terminalFontBox->setObjectName("terminalFont"); terminalFontBox->setAccessibleName("Police du terminal");
    terminalFontBox->addItems(fontChoices());
    texte->addWidget(terminalFontBox);
    texte->addWidget(label("Taille du terminal", "caption"));
    terminalSizeBox = new QSpinBox; terminalSizeBox->setObjectName("terminalSize"); terminalSizeBox->setRange(12, 40); terminalSizeBox->setSuffix(" px");
    terminalSizeBox->setAccessibleName("Taille du terminal");
    texte->addWidget(terminalSizeBox);
    texte->addWidget(label("Vitesse du terminal", "caption"));
    cps = new QSpinBox; cps->setRange(5, 120); cps->setSuffix(" car/s"); cps->setAccessibleName("Vitesse du terminal");
    texte->addWidget(cps);
    texte->addWidget(label("Thème du terminal", "caption"));
    terminalThemeBox = new QComboBox; terminalThemeBox->setObjectName("terminalTheme"); terminalThemeBox->setAccessibleName("Thème du terminal");
    {
        const auto ids = terminalThemeIds(), names = terminalThemeLabels();
        for (int i = 0; i < ids.size(); ++i) terminalThemeBox->addItem(names.at(i), ids.at(i));
    }
    texte->addWidget(terminalThemeBox);
    terminalPreview = label(QString(), "terminalPreview"); terminalPreview->setObjectName("terminalPreview");
    terminalPreview->setTextFormat(Qt::RichText); terminalPreview->setWordWrap(true); terminalPreview->setAccessibleName("Aperçu du terminal");
    texte->addWidget(label("Aperçu", "caption"));
    texte->addWidget(terminalPreview);
    // Réglages du terminal dans le projet (comme Android) ; le titre est global, comme sur Android.
    const auto saveTerminal = [this](const QString &key, const QJsonValue &value) {
        auto terminalSettings = project.value("terminal").toObject();
        terminalSettings[key] = value;
        project["terminal"] = terminalSettings;
        changed(false); applyTerminalLook(); restyleTerminal();
    };
    connect(terminalThemeBox, &QComboBox::currentIndexChanged, this, [this, saveTerminal] { saveTerminal("theme", terminalThemeBox->currentData().toString()); });
    connect(terminalFontBox, &QComboBox::currentIndexChanged, this, [this, saveTerminal] { saveTerminal("police", terminalFontBox->currentText()); });
    connect(terminalSizeBox, &QSpinBox::valueChanged, this, [saveTerminal](int px) { saveTerminal("taille", clampTerminalSize(px)); });
    connect(terminalTitleEdit, &QLineEdit::textEdited, this, [this](const QString &title) {
        QSettings().setValue("terminal/titre", title.left(60));
        applyTerminalLook();
    });
    texte->addWidget(note("Rythme des lettres sans voix. Avec une voix, le texte suit la voix."));
    texte->addStretch();
    pages->addWidget(scrolled(textPage));

    auto *cameraPage = new QWidget; auto *camera = column(cameraPage);
    camera->addWidget(label("05  /  CAMÉRA", "eyebrow"));
    camera->addWidget(label("Cadrage", "heading"));
    camera->addWidget(label("Taille du personnage", "caption"));
    cameraSize = new QDoubleSpinBox; cameraSize->setRange(1, 5000); cameraSize->setDecimals(1); cameraSize->setSingleStep(0.5);
    cameraSize->setSuffix(" %"); cameraSize->setAccessibleName("Taille du personnage");
    camera->addWidget(cameraSize);
    // Mêmes réglages et bornes que le mode Classic d’Android (SceneLayout) ; le texte n’a pas de position sur PC.
    const auto cameraSpin = [&](double low, double high, const char *name) {
        auto *spin = new QDoubleSpinBox; spin->setRange(low, high); spin->setDecimals(1); spin->setSingleStep(0.5);
        spin->setSuffix(" %"); spin->setAccessibleName(name);
        return spin;
    };
    camera->addWidget(label("Zoom", "caption"));
    cameraZoom = cameraSpin(5, 1000, "Zoom du personnage");
    camera->addWidget(cameraZoom);
    camera->addWidget(label("Décalage horizontal", "caption"));
    cameraHorizontal = cameraSpin(-100, 100, "Décalage horizontal");
    camera->addWidget(cameraHorizontal);
    camera->addWidget(label("Décalage vertical", "caption"));
    cameraVertical = cameraSpin(-100, 100, "Décalage vertical");
    camera->addWidget(cameraVertical);
    auto *cameraReset = button("Cadrage par défaut");
    camera->addWidget(cameraReset);
    reduced = new QCheckBox("Réduire les animations"); reduced->setChecked(QSettings().value("stage/reduced", false).toBool());
    camera->addWidget(reduced);
    camera->addWidget(note("Taille de 1 à 5000 %, zoom de 5 à 1000 %, décalages de −100 à 100 %. Le même cadrage sert à la capture et à la vidéo."));
    camera->addStretch();
    pages->addWidget(scrolled(cameraPage));

    auto *exportPage = new QWidget; auto *exporting = column(exportPage);
    exporting->addWidget(label("06  /  EXPORT", "eyebrow"));
    exporting->addWidget(label("Exporter", "heading"));
    auto *capture = button("Capturer la scène en PNG…"), *wavOut = button("Exporter la piste en WAV…"),
        *mp3Out = button("Exporter la piste en MP3…", "exportMp3"), *movie = button("Exporter la vidéo…");
    movie->setObjectName("exportMovieButton"); movieButton = movie;
    auto *media = button("Médiathèque des exports…", "mediaButton");
    exporting->addWidget(capture); exporting->addWidget(wavOut); exporting->addWidget(mp3Out); exporting->addWidget(movie);
    exporting->addWidget(media);
    connect(media, &QPushButton::clicked, this, [this] { MediaDialog dialog(this); dialog.exec(); });
    exporting->addWidget(note("La vidéo est générée depuis le début de la scène, même si la lecture n’a pas été lancée."));
    exporting->addStretch();
    pages->addWidget(scrolled(exportPage));

    auto *voicePage = new QWidget; auto *voice = column(voicePage);
    voice->addWidget(label("07  /  RÉGLAGES", "eyebrow"));
    voice->addWidget(label("Voix et son", "heading"));
    voice->addWidget(label("Source sonore", "caption"));
    audio = new QComboBox; audio->setObjectName("audio"); audio->setAccessibleName("Source sonore");
    audio->addItem("Voix française locale", int(Source::LocalVoice));
    audio->addItem("Voix Lectura HD · hors ligne", int(Source::Siwis));
    audio->addItem("Fichier audio", int(Source::File)); audio->addItem("Sans son", int(Source::Silent));
    voice->addWidget(audio);
    // Hauteur de la voix : 0 à 2, 1 par défaut, comme Android. Seule la voix locale la règle ; les voix HD ne la modifient pas.
    auto *pitchHead = new QHBoxLayout;
    pitchHead->addWidget(label("Hauteur", "caption")); pitchHead->addStretch();
    projectPitchValue = label(QString(), "hint"); pitchHead->addWidget(projectPitchValue);
    voice->addLayout(pitchHead);
    projectPitch = new QSlider(Qt::Horizontal); projectPitch->setObjectName("projectPitch"); projectPitch->setAccessibleName("Hauteur de la voix");
    projectPitch->setRange(0, 200); projectPitch->setSingleStep(5); projectPitch->setPageStep(10); projectPitch->setValue(100);
    projectPitch->setToolTip("De 0,00 à 2,00 ; 1,00 par défaut");
    voice->addWidget(projectPitch);
    pitchNote = label(QString(), "hint"); pitchNote->setWordWrap(true); voice->addWidget(pitchNote);
    connect(projectPitch, &QSlider::valueChanged, this, [this] { refreshPitch(); if (!projectPitch->isSliderDown()) applyPitch(); });
    connect(projectPitch, &QSlider::sliderReleased, this, [this] { applyPitch(); });
    refreshPitch();
    // Sortie : « Suivre le système » par défaut ; la liste suit les périphériques branchés (écouteurs Bluetooth).
    voice->addWidget(label("Sortie audio", "caption"));
    output = new QComboBox; output->setObjectName("audioOutput"); output->setAccessibleName("Sortie audio");
    voice->addWidget(output);
    // Ce que la voix utilise réellement : pour diagnostiquer une sortie qui ne change pas.
    outputStatus = label(QString(), "hint"); outputStatus->setWordWrap(true); outputStatus->setAccessibleName("Sortie audio utilisée");
    voice->addWidget(outputStatus);
    auto *refreshOutputs = button("Actualiser les sorties", "refreshOutputs");
    connect(refreshOutputs, &QPushButton::clicked, this, [this] {
        fillOutputs(); refreshOutputStatus();
        notify(QStringLiteral("Sorties audio : %1 trouvée(s).").arg(QMediaDevices::audioOutputs().size()));
    });
    voice->addWidget(refreshOutputs);
    devices = new QMediaDevices(this);
    connect(devices, &QMediaDevices::audioOutputsChanged, this, [this] { fillOutputs(); });
    connect(output, &QComboBox::currentIndexChanged, this, [this] {
        const auto id = output->currentData().toByteArray();
        QSettings().setValue("audio/output", id);
        player.setOutput(id);
    });
    player.setOutput(QSettings().value("audio/output").toByteArray());
    fillOutputs();
    voice->addWidget(label("Voix Lectura HD", "caption"));
    hdVoiceBox = new QComboBox; hdVoiceBox->setObjectName("hdVoice"); hdVoiceBox->setAccessibleName("Voix Lectura HD");
    for (const auto &item : hdVoices()) hdVoiceBox->addItem(item.name, item.id);
    {
        const auto saved = QSettings().value("voix/hd", QStringLiteral("siwis")).toString();
        hdVoiceBox->setCurrentIndex(std::max(0, hdVoiceBox->findData(hdVoiceById(saved) ? saved : QStringLiteral("siwis"))));
    }
    voice->addWidget(hdVoiceBox);
    connect(hdVoiceBox, &QComboBox::currentIndexChanged, this, [this] {
        QSettings().setValue("voix/hd", currentHdVoice().id);
        if (source() == Source::Siwis) resetReading();
        syncProject(); dirty = true; updateTitle();
        refreshSiwis();
    });
    siwisStatus = label({}, "hint"); siwisStatus->setWordWrap(true); voice->addWidget(siwisStatus);
    siwisBar = new QProgressBar; siwisBar->setObjectName("siwisProgress"); siwisBar->setRange(0, 1000);
    siwisBar->setFormat("%p %"); siwisBar->hide(); voice->addWidget(siwisBar);
    siwisButton = button("Télécharger la voix", "siwisDownload"); siwisButton->setAccessibleName("Télécharger la voix Lectura HD");
    voice->addWidget(siwisButton);
    receipt = label({}, "hint"); receipt->setWordWrap(true);
    voice->addWidget(receipt);
    // Avancé : import manuel, pour un fichier déjà sur le disque.
    voice->addWidget(label("Avancé", "caption"));
    pick = button("Importer un fichier audio…", "importAudio"); voice->addWidget(pick);
    auto *siwisImport = button("Importer le modèle Siwis (.onnx)…", "importSiwis"); voice->addWidget(siwisImport);
    connect(siwisImport, &QPushButton::clicked, this, &Window::importSiwis);
    voice->addStretch();
    pages->addWidget(scrolled(voicePage));

    auto *appPage = new QWidget; auto *application = column(appPage);
    application->addWidget(label("08  /  APPLI", "eyebrow"));
    application->addWidget(label("Application", "heading"));
    application->addWidget(note("Lectura " + packageVersion() + " · Linux natif. Tout le traitement se fait sur cet ordinateur."));
    application->addWidget(label("Apparence", "caption"));
    auto *themeBox = new QComboBox;
    const auto themeKeys = themeIds(), themeNames = themeLabels();
    for (int i = 0; i < themeKeys.size(); ++i) themeBox->addItem(themeNames.at(i), themeKeys.at(i));
    themeBox->setAccessibleName("Thème de l’application");
    themeBox->setCurrentIndex(std::max(0, themeBox->findData(QSettings().value("appearance/theme", "noir-rouge").toString())));
    application->addWidget(themeBox);
    connect(themeBox, &QComboBox::currentIndexChanged, this, [this, themeBox, paintRail] {
        const auto id = themeBox->currentData().toString();
        QSettings().setValue("appearance/theme", id);
        applyTheme(assetPath, id);
        paintRail(id);
    });
    // Affichage : police, taille et lisibilité (menu Android « Affichage »). La qualité et la fréquence d’affichage
    // d’Android n’ont pas d’équivalent sur PC : le rendu suit l’écran.
    application->addWidget(label("Affichage", "caption"));
    // Police, taille et lisibilité de l’interface : aperçu en direct, préréglages Confort, Standard et Compact.
    application->addWidget(label("Police de l’interface", "caption"));
    interfaceFont = new QComboBox; interfaceFont->setObjectName("interfaceFont"); interfaceFont->setAccessibleName("Police de l’interface");
    interfaceFont->addItems(fontChoices());
    interfaceFont->setCurrentIndex(std::max(0, interfaceFont->findText(QSettings().value(QStringLiteral("interface/police"), QStringLiteral("Système")).toString())));
    application->addWidget(interfaceFont);
    application->addWidget(label("Taille de l’interface", "caption"));
    interfaceSizeBox = new QSpinBox; interfaceSizeBox->setObjectName("interfaceSize"); interfaceSizeBox->setRange(10, 22);
    interfaceSizeBox->setSuffix(" px"); interfaceSizeBox->setAccessibleName("Taille de l’interface");
    interfaceSizeBox->setValue(interfaceSize());
    application->addWidget(interfaceSizeBox);
    application->addWidget(label("Lisibilité du texte", "caption"));
    readingPresetBox = new QComboBox; readingPresetBox->setObjectName("readingPreset"); readingPresetBox->setAccessibleName("Préréglage de lisibilité");
    readingPresetBox->addItems(readingPresets()); readingPresetBox->addItem(QStringLiteral("Personnalisé"));
    application->addWidget(readingPresetBox);
    const auto saved = savedReading();
    const auto addSlider = [this, application](QSlider *&slot, const char *name, const QString &caption, int low, int high, int value) {
        slot = new QSlider(Qt::Horizontal); slot->setObjectName(QLatin1String(name)); slot->setAccessibleName(caption);
        slot->setRange(low, high); slot->setValue(value);
        application->addWidget(label(caption, "hint")); application->addWidget(slot);
    };
    addSlider(readingLetter, "readingLetter", QStringLiteral("Interlettrage (0 à 2 px)"), 0, 20, int(std::lround(saved.letter * 10)));
    addSlider(readingWord, "readingWord", QStringLiteral("Espace entre les mots (0 à 8 px)"), 0, 80, int(std::lround(saved.word * 10)));
    addSlider(readingLine, "readingLine", QStringLiteral("Interligne (100 à 200 %)"), 100, 200, saved.line);
    addSlider(readingMargin, "readingMargin", QStringLiteral("Marges (60 à 160 %)"), 60, 160, saved.margin);
    readingPreview = label(QString(), "notice"); readingPreview->setWordWrap(true); readingPreview->setTextFormat(Qt::RichText);
    readingPreview->setAccessibleName("Aperçu de la lisibilité");
    application->addWidget(readingPreview);
    readingValues = label(QString(), "hint"); application->addWidget(readingValues);
    readingPresetBox->setCurrentIndex(std::max(0, readingPresetBox->findText(readingNameFor(saved))));
    updateReadingPreview();
    connect(interfaceFont, &QComboBox::currentIndexChanged, this, [this] {
        QSettings().setValue("interface/police", interfaceFont->currentText());
        applyLook();
    });
    connect(interfaceSizeBox, &QSpinBox::valueChanged, this, [this](int value) {
        QSettings().setValue("interface/taille", value);
        applyLook();
    });
    connect(readingPresetBox, &QComboBox::currentIndexChanged, this, [this] {
        const auto name = readingPresetBox->currentText();
        if (name != QStringLiteral("Personnalisé")) choosePreset(name);
    });
    for (auto *slider : {readingLetter, readingWord, readingLine, readingMargin}) connect(slider, &QSlider::valueChanged, this, [this] { applyLook(); });
    // Atlas HOLO : état et désactivation, comme la carte Atlas du menu Android.
    application->addWidget(label("Atlas HOLO", "caption"));
    const bool atlasOn = QSettings().value(QStringLiteral("modeAtlas"), false).toBool();
    auto *atlasState = note(atlasOn ? QStringLiteral("Activé : les hologrammes téléchargés peuvent s’afficher pendant la lecture.")
                                    : QStringLiteral("Désactivé : aucun hologramme téléchargé ne s’affiche."));
    application->addWidget(atlasState);
    auto *atlasOff = button("Désactiver l’Atlas");
    atlasOff->setVisible(atlasOn);
    application->addWidget(atlasOff);
    connect(atlasOff, &QPushButton::clicked, this, [this, atlasState, atlasOff] {
        holoSetMode(false);
        atlasState->setText(QStringLiteral("Désactivé : aucun hologramme téléchargé ne s’affiche."));
        atlasOff->hide();
    });
    application->addWidget(label("Mises à jour", "caption"));
    application->addWidget(note("Lectura ne vérifie les mises à jour que si tu le demandes. Le téléchargement reprend après une interruption et la version est vérifiée (SHA-256) avant l’installation. Seul le répertoire HOLO se télécharge, quand tu le demandes."));
    auto *updates = button("Rechercher une mise à jour");
    updates->setObjectName("checkUpdate");
    application->addWidget(updates);
    // Données d’usage : cette version PC n’envoie ni n’enregistre rien (aucune collecte de données d’usage).
    application->addWidget(label("Données d’usage", "caption"));
    application->addWidget(note("Désactivé par défaut. Cette version Linux n’envoie rien et n’enregistre aucune donnée d’usage : ni le texte, ni les noms de projets, ni les fichiers."));
    // Aide : explication, tutoriel et raccourcis (menu Android « Aide »).
    application->addWidget(label("Aide", "caption"));
    application->addWidget(note("Clique sur une icône à gauche pour ouvrir son menu dans ce panneau. Appli (avant-dernière icône) regroupe le thème, les mises à jour, les données d’usage et À propos. Lire et Exporter la vidéo sont dans Projet et dans Export."));
    auto *revoirTuto = button("Revoir le tutoriel");
    application->addWidget(revoirTuto);
    connect(revoirTuto, &QPushButton::clicked, this, [this] {
        QSettings().setValue(kTutorialSeenKey, false);
        showTutorial();
    });
    application->addWidget(label("Raccourcis", "caption"));
    // Les flèches ne s’affichent pas avec toutes les polices : mots à la place.
    const auto arrows = QFontMetrics(font()).inFontUcs4(0x2190) && QFontMetrics(font()).inFontUcs4(0x2192);
    const QString keys = arrows ? QStringLiteral("Alt+← / Alt+→") : QStringLiteral("Alt+Gauche / Alt+Droite");
    application->addWidget(note(QStringLiteral("Ctrl+1 à Ctrl+9 : changer de section\nCtrl+Entrée ou Ctrl+Espace : lire ou pause\nCtrl+M : couper le son\n") + keys + QStringLiteral(" : reculer ou avancer de 5 s\nCtrl+Maj+E : exporter la vidéo\nF11 : plein écran")));
    auto *aboutButton = button("À propos de Lectura");
    application->addWidget(aboutButton);
    application->addStretch();
    pages->addWidget(scrolled(appPage));

    auto *holoPage = new QWidget; auto *holo = column(holoPage);
    holo->addWidget(label("09  /  HOLO", "eyebrow"));
    holo->addWidget(label("Hologramme", "heading"));
    holoPanel = new HoloPanel(holoPage);
    holoOn = QSettings().value(QStringLiteral("modeAtlas"), false).toBool();
    holoPanel->setMode(holoOn);
    holoPanel->setContext(holoContext);
    holoPanel->setDelay(QSettings().value(QStringLiteral("holoDelai"), 20).toInt());
    stage->setAtlas(holoOn);
    connect(holoPanel, &HoloPanel::modeChanged, this, &Window::holoSetMode);
    connect(holoPanel, &HoloPanel::delayChanged, this, &Window::holoSetDelay);
    connect(holoPanel, &HoloPanel::installRequested, this, &Window::openAtlas);
    connect(holoPanel, &HoloPanel::contextChanged, this, [this](const QString &context) {
        holoContext = context; changed(false); holoRefresh();
    });
    connect(holoPanel, &HoloPanel::decide, this, &Window::holoDecide);
    connect(holoPanel, &HoloPanel::cerveauChanged, this, [this](bool on) {
        cerveau::setEnabled(on);
        holoRefresh();
    });
    holoPanel->setCerveauState(cerveau::enabledSetting(), QString());
    holoPanel->setJournalState(cerveau::journalEnabled());
    cerveauClient = new cerveau::LocalClient(this);
    connect(cerveauClient, &cerveau::LocalClient::finished, this, &Window::holoCerveauDone);
    connect(holoPanel, &HoloPanel::journalChanged, this, [this](bool on) {
        cerveau::setJournalEnabled(on);
    });
    connect(holoPanel, &HoloPanel::activated, this, [this] { holoLoadCatalogue(); holoRefresh(); });
    holo->addWidget(holoPanel);
    holo->addWidget(new AtlasPanel(holoPage), 1);
    pages->addWidget(holoPage);

    auto *panel = card(); panel->setObjectName("sidePanel"); chrome << panel; auto *panelLayout = new QVBoxLayout(panel);
    panelLayout->setContentsMargins(0, 0, 0, 0); panelLayout->addWidget(pages);
    panel->setFixedWidth(360);
    auto *side = new QHBoxLayout; side->setContentsMargins(0, 12, 12, 10); side->addWidget(panel);
    body->addLayout(side);

    auto *footer = new QHBoxLayout; footer->setContentsMargins(14, 0, 14, 8);
    message = label({}, "notice"); message->setWordWrap(true); footer->addWidget(message, 1);
    footer->addWidget(label("●  HORS LIGNE", "offline")); main->addLayout(footer);

    // Navigation entre sections : la colonne reste à gauche, seul le panneau change.
    connect(sections, &QButtonGroup::idClicked, this, [this, pageFor](int index) { pages->setCurrentIndex(pageFor[index]); });
    // Terminal visible sur la section Projet, et pendant la lecture.
    // Le terminal reste à droite sur toutes les pages (comme Android), sauf en présentation.
    auto showConsole = [this] { console->setVisible(true); };
    connect(pages, &QStackedWidget::currentChanged, this, [sections, pageFor, showConsole](int index) {
        // Un onglet qui mène déjà à cette page garde son état (Cerveau ou HOLO).
        const int checked = sections->checkedId();
        if (checked < 0 || pageFor[checked] != index) {
            for (int tab = 0; tab < pageFor.size(); ++tab) {
                if (pageFor[tab] != index) continue;
                sections->button(tab)->setChecked(true);
                break;
            }
        }
        showConsole();
    });
    connect(&player, &Transport::changed, this, showConsole);
    sections->button(0)->setChecked(true);
    pages->setCurrentIndex(0);
    showConsole();
    for (int i = 0; i < names.size() && i < 9; ++i)
        new QShortcut(QKeySequence(QStringLiteral("Ctrl+%1").arg(i + 1)), this, [sections, i] { sections->button(i)->click(); });
    new QShortcut(QKeySequence("Ctrl+Space"), this, [this] { if (read->isEnabled()) playPause(); });
    new QShortcut(QKeySequence("Ctrl+M"), this, [this] { volume->setValue(volume->value() > 0 ? 0 : 100); });
    new QShortcut(QKeySequence("Ctrl+L"), this, [this] { openLibrary(); });
    new QShortcut(QKeySequence(Qt::Key_F11), this, [this] { setWindowState(windowState() ^ Qt::WindowFullScreen); });
    new QShortcut(QKeySequence(Qt::Key_F5), this, [this] { setPresenting(!presentingNow); });
    // Retour arrière Android : présentation d’abord, puis plein écran (le dialogue modal gère Échap lui-même).
    new QShortcut(QKeySequence(Qt::Key_Escape), this, [this] {
        if (presentingNow) setPresenting(false);
        else if (isFullScreen()) showNormal();
    });
    connect(presentButton, &QPushButton::clicked, this, [this] { setPresenting(!presentingNow); });
    connect(paste, &QPushButton::clicked, this, [this] { script->setFocus(); script->paste(); });
    connect(clear, &QPushButton::clicked, this, [this] { script->clear(); });
    connect(importText, &QPushButton::clicked, this, [this] {
        const auto path = QFileDialog::getOpenFileName(this, "Importer un texte", documentPath(), "Texte brut (*.txt)");
        if (!path.isEmpty() && confirmDiscard()) openPath(path);
    });
    connect(importSubs, &QPushButton::clicked, this, &Window::importSubtitles);
    connect(exportSubs, &QPushButton::clicked, this, &Window::exportSubtitles);
    connect(libraryButton, &QPushButton::clicked, this, &Window::openLibrary);
    // Un seul enregistrement du cadrage quel que soit le réglage touché : taille, zoom, décalages.
    const auto saveCamera = [this] {
        if (loading) return;
        project["camera"] = QJsonObject{{"taille", cameraSize->value()}, {"zoom", cameraZoom->value()},
            {"horizontal", cameraHorizontal->value()}, {"vertical", cameraVertical->value()}};
        changed(false); setScene();
    };
    connect(cameraSize, &QDoubleSpinBox::valueChanged, this, saveCamera);
    connect(cameraZoom, &QDoubleSpinBox::valueChanged, this, saveCamera);
    connect(cameraHorizontal, &QDoubleSpinBox::valueChanged, this, saveCamera);
    connect(cameraVertical, &QDoubleSpinBox::valueChanged, this, saveCamera);
    connect(cameraReset, &QPushButton::clicked, this, [this] {
        cameraSize->setValue(100); cameraZoom->setValue(100); cameraHorizontal->setValue(0); cameraVertical->setValue(0);
    });
    connect(cps, &QSpinBox::valueChanged, this, [this](int value) {
        if (loading) return;
        auto timing = project.value("terminal").toObject();
        timing["vitesseCps"] = value; project["terminal"] = timing;
        changed(true);
    });
    connect(capture, &QPushButton::clicked, this, &Window::exportPng);
    connect(wavOut, &QPushButton::clicked, this, &Window::exportWav);
    connect(mp3Out, &QPushButton::clicked, this, &Window::exportMp3);
    connect(movie, &QPushButton::clicked, this, &Window::exportVideo);
    connect(deckExport, &QPushButton::clicked, this, &Window::exportVideo);
    deckExportButton = deckExport;
    connect(siwisButton, &QPushButton::clicked, this, [this] {
        if (siwisDownload) siwisDownload->cancel();
        else if (hdDownload) hdDownload->cancel();
        else if (hdVoiceInstalled(currentHdVoice())) removeSiwis();
        else downloadHd();
    });
    connect(aboutButton, &QPushButton::clicked, this, [this] { showAbout(); });
    connect(updates, &QPushButton::clicked, this, [this] { showAbout(true); });
    connect(back, &QPushButton::clicked, this, [this] { player.seek(player.position() - 5000); });
    connect(forward, &QPushButton::clicked, this, [this] { player.seek(player.position() + 5000); });

    auto *menu = new QMenu(more);
    auto *saveAs = menu->addAction("Enregistrer sous…");
    menu->addSeparator();
    auto *png = menu->addAction("Capturer la scène en PNG…");
    auto *wav = menu->addAction("Exporter la piste en WAV…");
    auto *mp3 = menu->addAction("Exporter la piste en MP3…");
    exportMovie = menu->addAction("Exporter la vidéo…");
    exportMovie->setObjectName("exportMp4");
    exportMovie->setShortcut(QKeySequence("Ctrl+Shift+E"));
    addAction(exportMovie);
    menu->addSeparator();
    auto *atlas = menu->addAction("Atlas des dessins…");
    connect(atlas, &QAction::triggered, this, [this] { openAtlas(); });
    auto *info = menu->addAction("À propos de Lectura");
    more->setMenu(menu);
    connect(menu, &QMenu::aboutToShow, this, [this, wav, mp3] {
        const bool sound = player.track() && !player.track()->pcm.isEmpty();
        wav->setEnabled(sound); mp3->setEnabled(sound);
    });
    connect(make, &QPushButton::clicked, this, [this] { if (confirmDiscard()) readProject(newProject(), {}); });
    connect(open, &QPushButton::clicked, this, [this] {
        const auto path = QFileDialog::getOpenFileName(this, "Ouvrir un projet", documentPath(), "Projet Lectura (*.lectura);;Texte brut (*.txt);;Sous-titres (*.srt *.vtt)");
        if (!path.isEmpty() && confirmDiscard()) openPath(path);
    });
    connect(write, &QPushButton::clicked, this, [this] { save(); });
    connect(saveAs, &QAction::triggered, this, [this] { save(true); });
    connect(png, &QAction::triggered, this, &Window::exportPng);
    connect(wav, &QAction::triggered, this, &Window::exportWav);
    connect(mp3, &QAction::triggered, this, &Window::exportMp3);
    connect(exportMovie, &QAction::triggered, this, &Window::exportVideo);
    connect(info, &QAction::triggered, this, [this] { showAbout(); });
    connect(cast, &QComboBox::currentIndexChanged, this, [this] {
        if (loading) return;
        project["personnageId"] = cast->currentData().toString(); changed(false); setScene();
    });
    connect(title, &QLineEdit::textChanged, this, [this] { changed(false); });
    connect(script, &QPlainTextEdit::textChanged, this, [this] {
        const auto text = script->toPlainText();
        count->setText(QString::number(text.size()));
        changed(true);
        if (text.size() > maxText) notify("Texte trop long (limite : 12 000 caractères).", true);
    });
    connect(audio, &QComboBox::currentIndexChanged, this, [this] { refreshPitch(); changed(true); });
    connect(motion, &QComboBox::currentIndexChanged, this, [this] { if (!loading) { changed(false); setScene(); } });
    connect(emotions, &QCheckBox::toggled, this, [this] { if (!loading) { changed(false); setScene(); } });
    connect(reduced, &QCheckBox::toggled, this, [this](bool yes) { QSettings().setValue("stage/reduced", yes); refresh(); });
    connect(pick, &QPushButton::clicked, this, &Window::chooseAudio);
    connect(read, &QPushButton::clicked, this, &Window::playPause);
    connect(stop, &QPushButton::clicked, this, [this] {
        if (preparing && cancel) { cancel->store(true); notify("Annulation de la préparation…"); }
        else { player.stop(); notify("Lecture arrêtée."); }
    });
    connect(volume, &QSlider::valueChanged, this, [this](int value) {
        player.setVolume(value / 100.0);
        QSettings().setValue("audio/volume", value);
    });
    connect(seek, &QSlider::sliderPressed, this, [this] { wasPlaying = player.state() == Transport::State::Playing; if (wasPlaying) player.pause(); });
    connect(seek, &QSlider::valueChanged, this, [this](int pos) { player.seek(pos); });
    connect(seek, &QSlider::sliderReleased, this, [this] { if (wasPlaying && player.state() != Transport::State::Finished) player.play(); wasPlaying = false; });
    new QShortcut(QKeySequence("Ctrl+Return"), this, [this] { if (read->isEnabled()) playPause(); });
    new QShortcut(QKeySequence::Save, this, [this] { save(); });
    new QShortcut(QKeySequence::Open, this, [open] { open->click(); });
    new QShortcut(QKeySequence::New, this, [make] { make->click(); });
    new QShortcut(QKeySequence("Alt+Left"), this, [this] { player.seek(player.position()-5000); });
    new QShortcut(QKeySequence("Alt+Right"), this, [this] { player.seek(player.position()+5000); });
}

Source Window::source() const { return Source(audio->currentData().toInt()); }
int Window::characterRow(const QString &id) const {
    const int row = cast->findData(id);
    return row < 0 ? cast->findData("robot_lectura") : row;
}

namespace {
// Texte, segments et temps d’un fichier .srt ou .vtt (règle d’import Android). Lève une erreur si rien n’est lisible.
QJsonObject subtitleFields(const QString &path) {
    const auto cues = subtitles::parse(readFile(path, 2 * 1024 * 1024).toStdString());
    const auto text = subtitles::projectText(cues);
    const auto shown = QString::fromUtf8(text.data(), static_cast<qsizetype>(text.size()));
    if (shown.size() > maxText) fail("Le texte dépasse 12 000 caractères.");
    QJsonArray segments;
    for (const auto &cue : cues) {
        const auto line = QString::fromUtf8(cue.text.data(), static_cast<qsizetype>(cue.text.size()));
        segments.append(QJsonObject{{"texte", line}, {"debutMs", int(cue.from)}, {"finMs", int(cue.to)}, {"expression", "auto"}});
    }
    return {{"texte", shown}, {"segments", segments}};
}
}

void Window::openLibrary() {
    LibraryDialog dialog(this, projectPath);
    if (dialog.exec() != QDialog::Accepted || dialog.chosenPath().isEmpty()) return;
    if (confirmDiscard()) openPath(dialog.chosenPath());
}

void Window::importSubtitles() {
    const auto path = QFileDialog::getOpenFileName(this, "Importer des sous-titres", documentPath(), "Sous-titres (*.srt *.vtt)");
    if (path.isEmpty()) return;
    try {
        const auto fields = subtitleFields(path);
        const auto count = fields.value("segments").toArray().size();
        // Le projet ouvert garde son titre et son personnage ; seuls le texte et les temps changent.
        project["texte"] = fields.value("texte"); project["segments"] = fields.value("segments"); project["timing"] = "sous-titres";
        loading = true; script->setPlainText(fields.value("texte").toString()); loading = false;
        changed(true);
        notify(QString::number(count) + " répliques importées. Les temps seront suivis à la lecture.");
    } catch (const std::exception &e) { notify(QString::fromUtf8(e.what()), true); }
}

void Window::exportSubtitles() {
    const auto track = player.track();
    if (!track || track->cues.isEmpty()) {
        notify("Lance d’abord la lecture : les temps des répliques sont calculés à ce moment-là.", true);
        return;
    }
    QString selected;
    const auto chosen = QFileDialog::getSaveFileName(this, "Exporter les sous-titres", QDir(documentPath()).filePath(suggestedName(project, ".srt")),
        "Sous-titres SRT (*.srt);;Sous-titres WebVTT (*.vtt)", &selected);
    if (chosen.isEmpty()) return;
    auto path = chosen;
    const bool named = path.endsWith(".srt", Qt::CaseInsensitive) || path.endsWith(".vtt", Qt::CaseInsensitive);
    const bool vtt = named ? path.endsWith(".vtt", Qt::CaseInsensitive) : selected.contains("vtt");
    if (!named) path += vtt ? ".vtt" : ".srt";
    try {
        const auto bytes = subtitleFile(*track, vtt);
        if (bytes.isEmpty()) fail("Aucune réplique parlée à exporter.");
        saveFile(path, bytes);
        notify("Sous-titres enregistrés · " + QFileInfo(path).fileName());
    } catch (const std::exception &e) { notify(QString::fromUtf8(e.what()), true); }
}

void Window::openPath(const QString &path) {
    try {
        const bool text = path.endsWith(".txt", Qt::CaseInsensitive);
        if (text) {
            auto contents = QString::fromUtf8(readFile(path, 65536)).replace("\r\n", "\n").replace('\r','\n');
            if (!contents.isEmpty() && contents.front() == QChar::ByteOrderMark) contents.remove(0, 1);
            if (contents.size() > maxText) fail("Le texte dépasse 12 000 caractères.");
            auto data = newProject(contents); data["titre"] = QFileInfo(path).completeBaseName().left(200);
            readProject(data, {}); dirty = true; updateTitle();
        } else if (path.endsWith(".srt", Qt::CaseInsensitive) || path.endsWith(".vtt", Qt::CaseInsensitive)) {
            const auto fields = subtitleFields(path);
            auto data = newProject(fields.value("texte").toString());
            data["titre"] = QFileInfo(path).completeBaseName().left(200);
            data["timing"] = "sous-titres"; data["segments"] = fields.value("segments");
            readProject(data, {}); dirty = true; updateTitle();
            notify(QString::number(fields.value("segments").toArray().size()) + " répliques importées. Vérifie le texte, puis enregistre.");
        } else readProject(openProject(path), path);
    } catch (const std::exception &e) { notify(QString::fromUtf8(e.what()), true); }
}

void Window::openAtlas() {
    // D5 : à l’ouverture de la fenêtre Atlas, et seulement avec l’accord de l’utilisateur.
    AtlasDialog dialog(atlasRoot(), this);
    QMessageBox ask(this);
    ask.setWindowTitle("Atlas des dessins");
    ask.setText("Vérifier maintenant les mises à jour de l’Atlas ?");
    ask.setInformativeText("Lectura se connecte à GitHub seulement si tu acceptes. Rien ne s’installe sans « Installer ».");
    auto *yes = ask.addButton("Vérifier", QMessageBox::AcceptRole);
    ask.addButton("Pas maintenant", QMessageBox::RejectRole);
    ask.exec();
    if (ask.clickedButton() == yes) dialog.check();
    dialog.exec();
    // Un pack installé ou retiré change le catalogue, donc les hologrammes possibles.
    holoLoadCatalogue();
    holoRefresh();
}

void Window::holoSetMode(bool on) {
    holoOn = on;
    QSettings().setValue(QStringLiteral("modeAtlas"), on);
    holoRefresh();
}

void Window::holoSetDelay(int seconds) {
    QSettings().setValue(QStringLiteral("holoDelai"), std::clamp(seconds, 0, 600));
    holoShowsKey.clear();
    holoRefresh();
}

void Window::holoLoadCatalogue() {
    holoEntries = installedHolograms(atlasRoot());
    holoAtlasSha = atlasid::installedSha256(atlasRoot());
    holoShowsKey.clear();
    holoArts.clear();
}

void Window::holoEnsureGate() {
    if (holoGate) return;
    bool loaded = false;
    holoGate = emotionGate(assetPath, &loaded);
}

void Window::holoRefresh() {
    if (!holoPanel) return;
    holoUpdatePanel();
    stage->setAtlas(holoOn);
    lastFrame = -2;
    refresh();
}

void Window::holoUpdatePanel() {
    const QString shown = script->toPlainText();
    holoEnsureGate();
    const bool cerveauOn = cerveau::enabledSetting();
    if (!holoOn) {
        holoPanel->setPlan(shown, {}, false, QStringLiteral("Hologrammes désactivés (Non)."));
        holoCerveauRefresh(shown, false);
        return;
    }
    if (holoEntries.empty()) {
        holoPanel->setPlan(shown, {}, false,
                           QStringLiteral("Aucun hologramme installé. Clique sur « Installer des packs Atlas… » ci-dessus."));
        holoCerveauRefresh(shown, false);
        return;
    }
    const auto plan = holo::plan(shown, holoEntries, holoGate, holoContext, holoDecisions);
    holoPanel->setPlan(shown, plan, true, QString());
    // Point d’appel unique du Cerveau : après le planificateur. Seul le panneau reçoit la réponse ; les placements ne changent pas.
    holoCerveauRefresh(shown, cerveauOn);
}

void Window::holoCerveauRefresh(const QString &shown, bool cerveauOn) {
    if (!cerveauClient) return;
    if (!cerveauOn) {
        cerveauClient->cancel();
        holoCerveauKey.clear();
        holoPanel->setCerveauState(false, QString());
        return;
    }
    const QString key = cerveau::requestKey(shown, holoContext, holoAtlasSha);
    if (key == holoCerveauKey) return;  // déjà demandé : la réponse est déjà affichée ou en route
    holoCerveauKey = key;
    holoPanel->setCerveauState(true, QStringLiteral("Cerveau : interrogation du serveur local…"));
    cerveauClient->analyze(shown, holoContext, holoAtlasSha);
}

void Window::holoCerveauDone(const QString &key, const QString &reason) {
    if (key != holoCerveauKey) return;  // réponse d’une phrase déjà remplacée
    const QString shown = script->toPlainText();
    const auto &lines = cerveauClient->lines();
    holoPanel->setCerveauState(true, cerveau::summarize(lines, reason));
    // Journal local : une ligne par phrase (top-3, scores, versions, décision), jamais dans le dépôt.
    if (!cerveau::journalEnabled()) return;
    if (!reason.isEmpty()) {
        cerveau::appendJournal(shown, holoContext, holoAtlasSha, cerveau::abstain(reason));
        return;
    }
    for (const auto &row : lines) cerveau::appendJournal(row.text, holoContext, holoAtlasSha, row.advice);
}

const std::vector<holo::Show> &Window::holoTimeline(const Track &track) {
    const int delaySeconds = std::clamp(QSettings().value(QStringLiteral("holoDelai"), 20).toInt(), 0, 600);
    const QString key = QStringList{QString::number(qulonglong(qHash(track.text))), QString::number(track.text.size()),
                                    holoContext, QString::number(holoEntries.size()), holo::decisionsKey(holoDecisions),
                                    QString::number(delaySeconds)}.join(QLatin1Char('|'));
    if (key == holoShowsKey) return holoShows;
    holoShowsKey = key;
    holoShows.clear();
    holoEnsureGate();
    std::set<QString> installed;
    for (const auto &entry : holoEntries) installed.insert(entry.id);
    const auto placed = holo::plan(track.text, holoEntries, holoGate, holoContext, holoDecisions).placements;
    for (auto &show : holo::timeline(placed, track.cues, installed, delaySeconds * 1000.0)) {
        auto found = holoArts.constFind(show.id);
        if (found == holoArts.cend()) {
            const QByteArray svg = installedHologramSvg(atlasRoot(), show.id);
            found = holoArts.insert(show.id, svg.isEmpty() ? std::shared_ptr<const holo::HologramArt>()
                                                           : std::make_shared<const holo::HologramArt>(svg));
        }
        if (!found.value()) continue;  // dessin absent du pack : rien à afficher
        show.art = found.value();
        holoShows.push_back(show);
    }
    return holoShows;
}

void Window::holoDecide(const QString &action, const QString &text, const QString &id) {
    if (text.isEmpty() || text.size() > holo::kMaxWindow) return;
    // Une seule décision par texte de fenêtre : la dernière gagne. action vide : retour au mode automatique.
    holoDecisions.erase(std::remove_if(holoDecisions.begin(), holoDecisions.end(),
                                       [&](const holo::Decision &d) { return d.text == text; }),
                        holoDecisions.end());
    if (!action.isEmpty() && int(holoDecisions.size()) < holo::kMaxDecisions)
        holoDecisions.push_back(holo::Decision{action, text, id.left(holo::kMaxId)});
    changed(false);
    holoRefresh();
}

void Window::readProject(QJsonObject data, const QString &path) {
    loading = true; project = std::move(data); projectPath = path; audioPath.clear();
    // Anciens projets PC : leurs couleurs de décor deviennent le décor global, pour ne rien perdre à l’enregistrement.
    if (appDecor().isEmpty()) {
        const auto old = project.value(QStringLiteral("decor")).toObject();
        QSettings settings;
        settings.beginGroup(QStringLiteral("decor"));
        for (const auto &key : decorKeys)
            if (old.contains(key)) settings.setValue(key, old.value(key).toString());
        settings.endGroup();
    }
    useAppDecor(project);  // décor global de l’application, comme Android
    title->setText(project.value("titre").toString()); script->setPlainText(project.value("texte").toString());
    setLineHeight(script->document(), savedReading().line);
    cast->setCurrentIndex(characterRow(project.value("personnageId").toString()));
    const auto settings = project.value("reglages").toObject(), input = project.value("audio").toObject();
    motion->setCurrentIndex(std::max(0, motion->findData(settings.value("mouvements").toString())));
    emotions->setChecked(settings.value("emotions").toBool(true));
    holoContext = settings.value("contexteHolo").toString();
    if (holoContext != holo::kContextTechnique && holoContext != holo::kContextRecit) holoContext = holo::kContextAuto;
    holoDecisions = holo::decisionsFromJson(settings.value("decisionsHolo").toArray());
    if (holoPanel) holoPanel->setContext(holoContext);
    const auto voice = input.value("voix").toObject();
    projectSpeed->setValue(std::clamp(int(std::lround(voice.value("vitesse").toDouble(1.15) * 100)), 50, 200));
    projectPitch->setValue(std::clamp(int(std::lround(voice.value("hauteur").toDouble(1.0) * 100)), 0, 200));
    refreshSpeed();
    const auto mode = input.value("modeLinux").toString();
    const auto *projectVoice = voice.value("moteur").toString() == "piper" ? hdVoiceById(voice.value("id").toString()) : nullptr;
    const auto inputSource = input.value("source").toString() == "fichier" ? Source::File : mode == "muet" ? Source::Silent
        : mode != "espeak" && projectVoice ? Source::Siwis : Source::LocalVoice;
    if (projectVoice && hdVoiceBox) {
        // La voix du projet s’affiche sans changer le choix mémorisé pour les autres projets.
        QSignalBlocker blocker(hdVoiceBox);
        hdVoiceBox->setCurrentIndex(hdVoiceBox->findData(projectVoice->id));
        refreshSiwis();
    }
    audio->setCurrentIndex(audio->findData(int(inputSource)));
    // Copie de l’audio gardée à côté du projet (audio.fichierLocal) : reprise automatique si elle existe.
    const auto kept = input.value("fichierLocal").toString();
    if (inputSource == Source::File && !kept.isEmpty() && !path.isEmpty()) {
        const auto sidecar = QDir(QFileInfo(path).absolutePath()).filePath(kept);
        if (QFileInfo(sidecar).isFile()) audioPath = sidecar;
    }
    looks();
    loading = false; dirty = false; updateTitle(); resetReading(); holoRefresh();
    if (inputSource == Source::File) notify(audioPath.isEmpty() ? "Projet ouvert. Réimporte le fichier sonore pour le lire." : "Projet ouvert. Audio retrouvé à côté du projet.");
    else if (cast->currentData().toString() != project.value("personnageId").toString())
        notify("Personnage indisponible : aperçu avec Robot Lectura. Le choix d’origine est conservé.");
    else notify(path.isEmpty() ? "Choisis un personnage, puis lance la lecture." : "Projet ouvert.");
}

void Window::showAbout(bool checkNow) {
    if (!updater) updater = new Updater(this);  // aucun réseau ici : seul le clic sur « Rechercher » interroge GitHub
    AboutDialog dialog(&errorLog, updater, this);
    connect(&dialog, &AboutDialog::tutorialRequested, this, [this] {
        QSettings().setValue(kTutorialSeenKey, false);
        showTutorial();
    });
    if (checkNow) dialog.startCheck();
    dialog.exec();
}

void Window::showEvent(QShowEvent *event) {
    QMainWindow::showEvent(event);
    if (!QSettings().value(kTutorialSeenKey, false).toBool()) QTimer::singleShot(0, this, &Window::showTutorial);
}

void Window::showTutorial() {
    if (findChild<TutorialDialog *>()) return;  // déjà ouvert
    auto *tutorial = new TutorialDialog(this);
    tutorial->setAttribute(Qt::WA_DeleteOnClose);
    tutorial->setWindowModality(Qt::WindowModal);
    connect(tutorial, &QDialog::finished, this, [] { QSettings().setValue(kTutorialSeenKey, true); });
    tutorial->show();
}

void Window::autosave() {
    if (loading) return;
    syncProject();
    draft::State state{project, projectPath, source() == Source::File ? audioPath : QString(), dirty};
    draft::store(draftFile, state, draftKey);
}

void Window::syncProject() {
    const auto text = script->toPlainText();
    if (project.value("texte").toString() != text && project.value("timing").toString() == "sous-titres")
        project["timing"] = "auto";
    project["texte"] = text; project["titre"] = title->text();
    auto a = project.value("audio").toObject();
    const bool file = source() == Source::File;
    a["source"] = file ? "fichier" : "voix";
    if (file && !audioPath.isEmpty()) a["nomFichier"] = QFileInfo(audioPath).fileName();
    if (auto track = player.track()) a["dureeMs"] = track->duration;
    if (source() == Source::Silent) a["modeLinux"] = "muet";
    else if (source() == Source::LocalVoice) a["modeLinux"] = "espeak";
    else a.remove("modeLinux");
    if (source() == Source::Siwis) {
        auto voice = a.value("voix").toObject();
        voice["moteur"] = "piper"; voice["id"] = currentHdVoice().id; a["voix"] = voice;
    }
    project["audio"] = a;
    auto r = project.value("reglages").toObject();
    r["mouvements"] = motion->currentData().toString(); r["emotions"] = emotions->isChecked();
    r["contexteHolo"] = holoContext; r["decisionsHolo"] = holo::decisionsToJson(holoDecisions);
    project["reglages"] = r;
}

void Window::changed(bool invalidates) {
    if (loading) return;
    syncProject(); dirty = true; updateTitle();
    if (holoPanel && holoPanel->isVisible()) holoRefresh();
    if (invalidates) { resetReading(); notify({}); }
}

void Window::resetReading() {
    if (cancel) cancel->store(true);
    // Configure the new scene before any refresh at the old media time.
    player.load(nullptr); setScene(); controls();
}

void Window::setScene() {
    const auto &art = characters.at(cast->currentIndex());
    character->setText(art.name);
    const auto track = player.track();
    try {
        stage->configure(art, track ? track->animation(project) : Track().animation(project));
        idle.restart(); lastFrame = -2; refresh();
    } catch (const std::exception &error) { notify(QString::fromUtf8(error.what()), true); }
}

void Window::playPause() {
    if (preparing || cancelVideo) return;
    if (player.state() == Transport::State::Playing) { player.pause(); return; }
    if (player.track()) { notify({}); player.play(); }
    else begin();
}
void Window::begin() {
    if (!ensureSource()) return;
    syncProject();
    cancel = std::make_shared<std::atomic_bool>(false);
    progress = std::make_shared<std::atomic_int>(0);
    loader->start(int(splitText(script->toPlainText()).size()));
    preparing = true; controls(); notify("Préparation locale de la lecture…");
    auto req = request(); req.progress = progress;
    job.setFuture(QtConcurrent::run([req = std::move(req), token = cancel] {
        try { return Prepared{std::make_shared<Track>(prepare(req, token.get())), {}}; }
        catch (const std::exception &e) { return Prepared{nullptr, QString::fromUtf8(e.what())}; }
    }));
}
void Window::prepared() {
    const bool cancelled = cancel && cancel->load();
    cancel.reset(); preparing = false; loader->stop(); controls();
    if (cancelled) { notify("Préparation annulée."); return; }
    auto result = job.result();
    if (!result.track) { notify(result.error, true); return; }
    player.load(std::move(result.track)); setScene();
    notify(source() == Source::File && project.value("timing").toString() != "sous-titres" ? "Synchronisation estimée d’après le texte et la durée." : QString());
    player.play();
}

void Window::refresh() {
    using State = Transport::State;
    refreshOutputStatus();
    const auto state = player.state(); const auto track = player.track();
    const double ms = player.position();
    if (!seek->isSliderDown()) { const QSignalBlocker block(seek); seek->setValue(int(ms)); }
    timecode->setText(time(ms) + " / " + time(track ? track->duration : 0));
    const bool rest = state == State::Empty || state == State::Ready;
    const bool low = reduced->isChecked();
    const double wait = rest && !low && idle.isValid() ? (idle.elapsed()/40)*40. : 0;
    const double t = rest ? -1 : ms;
    if (t == lastFrame && wait == lastIdle && low == lastReduced) return;
    lastFrame = t; lastIdle = wait; lastReduced = low;
    if (isMinimized()) { lastFrame = -2; return; }
    try {
        // Hologramme du moment : seulement en mode Atlas (Oui), dans sa fenêtre d’apparition.
        std::shared_ptr<const holo::HologramArt> art;
        double local = 0;
        if (holoOn && track && !rest) {
            for (const auto &show : holoTimeline(*track)) {
                if (t >= show.from && t < show.to) { art = show.art; local = t - show.from; break; }
            }
        }
        const int chars = stage->frame(t, track ? track->level(t) : 0, low, wait, art, local);
        transcript(track ? track->text : QString(), chars);
    } catch (const std::exception &error) { notify(QString::fromUtf8(error.what()), true); }
}

void Window::controls() {
    using State = Transport::State;
    const auto s = player.state(); const auto track = player.track();
    const auto text = script->toPlainText();
    const bool ready = !preparing && !cancelVideo && !text.trimmed().isEmpty() && text.size() <= maxText;
    read->setEnabled(ready);
    exportMovie->setEnabled(ready);
    if (movieButton) movieButton->setEnabled(ready);
    if (deckExportButton) deckExportButton->setEnabled(ready);
    read->setText(preparing ? "Préparation…" : s == State::Playing ? "Ⅱ  Pause" : s == State::Paused ? "▶  Reprendre" : s == State::Finished ? "↻  Relire" : "▶  Lire");
    stop->setEnabled(preparing || s == State::Playing || s == State::Paused || s == State::Finished);
    stop->setText(preparing ? "Annuler" : "Arrêter");
    volume->setEnabled(source() != Source::Silent);
    if (projectVolume) projectVolume->setEnabled(volume->isEnabled());
    { const QSignalBlocker block(seek); seek->setRange(0, track ? track->duration : 0); }
    seek->setEnabled(bool(track));
    const QString filename = audioPath.isEmpty() ? project.value("audio").toObject().value("nomFichier").toString() : QFileInfo(audioPath).fileName();
    const QString sound = source() == Source::File ? (audioPath.isEmpty() ? filename.isEmpty() ? "Aucun fichier" : "À réimporter : " + filename : filename)
        : source() == Source::Silent ? "Répétition muette"
        : source() == Source::Siwis ? hdVoiceInstalled(currentHdVoice()) ? "Voix Lectura HD installée" : "Voix non installée" : "Via eSpeak NG";
    refreshSiwis();
    receipt->setText(sound); receipt->setToolTip(sound);
    phase->setText(preparing ? "●  PRÉPARATION" : s == State::Playing ? "●  EN LECTURE" : s == State::Paused ? "●  EN PAUSE"
        : s == State::Finished ? "●  TERMINÉ" : "●  EN ATTENTE");
    // Pendant la préparation, le chargement remplace l’aperçu.
    content->setVisible(!preparing); loader->setVisible(preparing);
}

void Window::looks() {
    const QSignalBlocker sizeBlock(cameraSize), zoomBlock(cameraZoom), hBlock(cameraHorizontal), vBlock(cameraVertical),
        speedBlock(cps), themeBlock(terminalThemeBox), fontBlock(terminalFontBox), sizeBlock2(terminalSizeBox), titleBlock(terminalTitleEdit);
    const auto terminalSettings = project.value("terminal").toObject();
    terminalThemeBox->setCurrentIndex(std::max(0, terminalThemeBox->findData(terminalSettings.value("theme").toString("sombre"))));
    terminalFontBox->setCurrentIndex(std::max(0, terminalFontBox->findText(terminalSettings.value("police").toString("JetBrains Mono"))));
    terminalSizeBox->setValue(clampTerminalSize(terminalSettings.value("taille").toInt(18)));
    terminalTitleEdit->setText(QSettings().value("terminal/titre").toString());
    applyTerminalLook();
    const auto camera = project.value("camera").toObject();
    cameraSize->setValue(camera.value("taille").toDouble(100.));
    cameraZoom->setValue(camera.value("zoom").toDouble(100.));
    cameraHorizontal->setValue(camera.value("horizontal").toDouble(0.));
    cameraVertical->setValue(camera.value("vertical").toDouble(0.));
    cps->setValue(project.value("terminal").toObject().value("vitesseCps").toInt(28));
    const auto reglages = project.value("reglages").toObject();
    {
        const QSignalBlocker blocker(solidBackground);  // mise à jour d’affichage : pas de nouvelle modification du projet
        solidBackground->setChecked(reglages.value("fondUni").toBool());
    }
    QColor fond(reglages.value("fond").toString());
    if (!fond.isValid()) fond = QColor(defaultFond);
    fondButton->setText(fond.name().toUpper());
    fondButton->setStyleSheet(QString("background:%1; color:%2;").arg(fond.name(), fond.lightnessF() > .5 ? "#101010" : "#ffffff"));
    const auto decor = project.value("decor").toObject();
    for (int i = 0; i < 4; ++i) {
        QColor color(decor.value(decorKeys[i]).toString());
        if (!color.isValid()) color = QColor(decorDefaults[i]);
        decorButtons[i]->setText(color.name().toUpper());
        decorButtons[i]->setStyleSheet(QString("background:%1; color:%2;").arg(color.name(), color.lightnessF() > .5 ? "#101010" : "#ffffff"));
    }
}

// Police du terminal : JetBrains Mono si elle est chargée, sinon la police à chasse fixe du système.
static QFont terminalFontFor(const QString &police, int px) {
    const bool chosen = police != QStringLiteral("Système") && QFontDatabase::hasFamily(police);
    QFont font = chosen ? QFont(police) : QFontDatabase::systemFont(QFontDatabase::FixedFont);
    font.setPixelSize(clampTerminalSize(px));
    const auto look = savedReading();
    font.setLetterSpacing(QFont::AbsoluteSpacing, look.letter);
    font.setWordSpacing(look.word);
    return font;
}

void Window::applyTerminalLook() {
    const auto settings = project.value("terminal").toObject();
    terminalLook = terminalLookFor(settings.value("theme").toString("sombre"));
    const QFont font = terminalFontFor(settings.value("police").toString("JetBrains Mono"), settings.value("taille").toInt(18));
    console->setStyleSheet(QString("QFrame#console{background:%1;border:1px solid %2;border-radius:12px;}")
        .arg(terminalLook.bar.name(), terminalLook.border.name()));
    terminal->setStyleSheet(QString("QTextEdit#terminal{background:%1;color:%2;border:none;}")
        .arg(terminalLook.bg.name(), terminalLook.fg.name()));
    terminal->setFont(font);
    const QString title = QSettings().value("terminal/titre").toString();
    consoleTitle->setText(title);
    consoleTitle->setVisible(!title.isEmpty());
    // Aperçu : même thème, même police et même taille que le terminal.
    const auto span = [](const QColor &color, const QString &text) {
        return QStringLiteral("<span style='color:%1'>%2</span>").arg(color.name(), text.toHtmlEscaped());
    };
    terminalPreview->setText(span(terminalLook.prompt, QStringLiteral("$ ")) + span(terminalLook.cmd, QStringLiteral("ls")) + QStringLiteral("<br>")
        + span(terminalLook.com, QStringLiteral("# note")) + QStringLiteral("<br>") + span(terminalLook.fg, QStringLiteral("Bonjour, Lectura.")));
    terminalPreview->setFont(font);
    terminalPreview->setStyleSheet(QString("QLabel#terminalPreview{background:%1;border:1px solid %2;border-radius:8px;padding:10px;}")
        .arg(terminalLook.bg.name(), terminalLook.border.name()));
}

// Réécrit le texte déjà affiché avec les couleurs du thème courant, sans relancer la lecture.
void Window::restyleTerminal() {
    const auto text = terminalText;
    const int shown = visibleChars;
    terminal->clear(); terminalText.clear(); visibleChars = 0;
    if (!text.isEmpty()) transcript(text, shown);
}

void Window::playIntro() { new IntroLayer(centralWidget()); }

void Window::transcript(const QString &text, int chars) {
    const int end = visiblePrefix(text, chars);
    if (text == terminalText && end == visibleChars) return;
    if (text != terminalText || end < visibleChars) { terminal->clear(); terminalText = text; visibleChars = 0; }
    auto cursor = terminal->textCursor(); cursor.movePosition(QTextCursor::End);
    appendTranscript(cursor, text, visibleChars, end, terminalLook);
    setLineHeight(terminal->document(), savedReading().line);
    visibleChars = end;
    terminal->setTextCursor(cursor); terminal->ensureCursorVisible();
}

void Window::fillOutputs() {
    const QByteArray chosen = QSettings().value("audio/output").toByteArray();
    QSignalBlocker blocker(output);
    output->clear();
    output->addItem(QStringLiteral("Suivre le système (actuellement : %1)").arg(QMediaDevices::defaultAudioOutput().description()), QByteArray());
    for (const auto &device : QMediaDevices::audioOutputs()) output->addItem(device.description(), device.id());
    const int index = output->findData(chosen);
    output->setCurrentIndex(index < 0 ? 0 : index);
    refreshOutputStatus();
}

void Window::chooseAudio() {
    const auto path = QFileDialog::getOpenFileName(this, "Importer le son", documentPath(),
        "Audio (*.wav *.mp3 *.ogg *.opus *.flac *.m4a *.aac *.webm);;Tous les fichiers (*)");
    if (path.isEmpty()) return;
    audioPath = path;
    { const QSignalBlocker block(audio); audio->setCurrentIndex(audio->findData(int(Source::File))); }
    changed(true);
    notify("Audio associé. Tu peux le lire ou exporter la vidéo.");
}

Request Window::request() const {
    const auto &voice = currentHdVoice();
    Request r{project, source(), audioPath, assetPath, hdModelFile(voice.model), {}};
    if (voice.model != QStringLiteral("siwis") && !hdVoiceIsKokoro(voice)) {
        // Configuration lue ici : une voix Piper sans configuration lisible échoue à la préparation (ensureSource).
        try { r.hdConfig = readHdConfigFile(voice.model); } catch (const std::exception &) {}
    }
    r.hdSpeaker = voice.speaker;
    r.hdRate = hdSampleRate(voice);
    if (hdVoiceIsKokoro(voice)) r.kokoroDirectory = kokoroDirectory();
    return r;
}

const HdVoice &Window::currentHdVoice() const {
    const auto *voice = hdVoiceById(hdVoiceBox ? hdVoiceBox->currentData().toString() : QStringLiteral("siwis"));
    return voice ? *voice : hdVoices().first();
}

bool Window::ensureSource() {
    if (source() == Source::File && audioPath.isEmpty()) chooseAudio();
    if (source() == Source::Siwis && !hdVoiceInstalled(currentHdVoice())) {
        downloadHd();
        notify("La voix Lectura HD se télécharge dans Réglages. Relance la lecture quand elle est installée.", true);
    }
    return (source() != Source::File || !audioPath.isEmpty()) && (source() != Source::Siwis || hdVoiceInstalled(currentHdVoice()));
}

void Window::refreshSiwis() {
    if (!siwisButton) return;
    const auto &voice = currentHdVoice();
    const bool installed = hdVoiceInstalled(voice);
    const bool running = (siwisDownload && siwisDownload->running()) || (hdDownload && hdDownload->running());
    siwisButton->setText(running ? QStringLiteral("Interrompre le téléchargement")
        : installed ? QStringLiteral("Supprimer la voix « %1 »").arg(voice.name)
        : QStringLiteral("Télécharger la voix « %1 »").arg(voice.name));
    siwisStatus->setText(installed ? QStringLiteral("Installée et vérifiée (SHA-256). La synthèse se fait sur cet ordinateur.")
        : running ? QStringLiteral("Téléchargement en cours. Il reprend là où il s’est arrêté après une interruption.")
        : QStringLiteral("Non installée. Lectura la télécharge ici, avec vérification. Rien ne s’ouvre dans le navigateur."));
    siwisBar->setVisible(running);
    // Kokoro : vitesse fixe à 1,00 comme sur Android ; le curseur de vitesse ne s’applique donc pas.
    if (projectSpeed) {
        const bool fixed = hdVoiceIsKokoro(voice);
        projectSpeed->setEnabled(!fixed);
        projectSpeed->setToolTip(fixed ? QStringLiteral("Kokoro : vitesse fixe à 1,00, comme sur Android.") : QStringLiteral("De 0,50 à 2,00 ; 1,15 par défaut"));
    }
}

void Window::downloadHd() {
    const auto &voice = currentHdVoice();
    if (voice.model == QStringLiteral("siwis")) { downloadSiwis(); return; }
    if (preparing || cancelVideo) { notify("Attends la fin de la préparation ou clique sur Annuler."); return; }
    if (hdVoiceInstalled(voice) || hdDownload || siwisDownload) { refreshSiwis(); return; }
    hdDownload = new HdVoiceDownload(voice, this);
    connect(hdDownload, &HdVoiceDownload::progress, this, [this](qint64 got, qint64 total) {
        siwisBar->setValue(total > 0 ? int(got * 1000 / total) : 0);
    });
    connect(hdDownload, &HdVoiceDownload::finished, this, [this, id = voice.id](bool ok, const QString &message) {
        hdDownload->deleteLater();
        hdDownload = nullptr;
        siwisBar->setValue(0);
        if (!ok) { notify(message, true); refreshSiwis(); return; }
        const auto *installed = hdVoiceById(id);
        notify(QStringLiteral("Voix « %1 » installée et vérifiée (SHA-256).").arg(installed ? installed->name : id));
        // Activation : la voix devient la source du son si c’est celle qui est choisie.
        if (currentHdVoice().id == id) {
            const int index = audio->findData(int(Source::Siwis));
            if (index >= 0) audio->setCurrentIndex(index);
            resetReading();
        }
        refreshSiwis();
        controls();
    });
    siwisBar->setValue(0);
    hdDownload->start();
    refreshSiwis();
}

void Window::downloadSiwis() {
    if (preparing || cancelVideo) { notify("Attends la fin de la préparation ou clique sur Annuler."); return; }
    if (siwisInstalled() || siwisDownload) { refreshSiwis(); return; }
    auto *download = new ModelDownload(QString::fromLatin1(siwisModelUrl), siwisModelPath() + QStringLiteral(".part"),
        siwisModelPath(), siwisModelBytes, siwisModelSha256(), this);
    siwisDownload = download;
    connect(download, &ModelDownload::progress, this, [this](qint64 got, qint64 total) {
        siwisBar->setValue(total > 0 ? int(got * 1000 / total) : 0);
    });
    connect(download, &ModelDownload::finished, this, [this, download](bool ok, const QString &message) {
        siwisDownload = nullptr;
        download->deleteLater();
        if (!ok) { notify(message, true); refreshSiwis(); return; }
        // Activation automatique : la voix Siwis devient la source du son.
        const int index = audio->findData(int(Source::Siwis));
        if (index >= 0) audio->setCurrentIndex(index);
        resetReading();
        notify("Voix Siwis HD installée et vérifiée. Elle est choisie comme source du son.");
        refreshSiwis();
        controls();
    });
    siwisBar->setValue(0);
    download->start();
    refreshSiwis();
}

void Window::removeSiwis() {
    const auto &voice = currentHdVoice();
    if (QMessageBox::question(this, QStringLiteral("Supprimer la voix « %1 » ?").arg(voice.name),
            "Supprimer la copie locale du modèle ? Tu peux la télécharger à nouveau.") != QMessageBox::Yes) return;
    // Modèle et configuration : fichiers téléchargés par Lectura, rien de ce que tu as écrit.
    bool removed = false;
    if (voice.model == QStringLiteral("siwis")) removed = QFile::remove(siwisModelPath());
    else if (hdVoiceIsKokoro(voice)) {
        // Archive extraite : modèle, voix, symboles et notes de la voix Kokoro.
        removed = true;
        for (const auto &file : kokoroFiles()) removed = QFile::remove(QDir(kokoroDirectory()).filePath(file.name)) && removed;
    } else {
        removed = QFile::remove(hdModelFile(voice.model));
        QFile::remove(hdConfigFile(voice.model));  // la configuration partagée se retélécharge avec le modèle
    }
    if (removed) {
        if (source() == Source::Siwis) {
            audio->setCurrentIndex(audio->findData(int(Source::LocalVoice)));
            resetReading();
        }
        notify(QStringLiteral("Voix « %1 » supprimée. La voix eSpeak NG reste disponible.").arg(voice.name));
    } else notify(QStringLiteral("Impossible de supprimer la voix « %1 ».").arg(voice.name), true);
    refreshSiwis();
    controls();
}

void Window::importSiwis() {
    if (preparing || cancelVideo) { notify("Attends la fin de la préparation ou clique sur Annuler."); return; }
    const auto file = QFileDialog::getOpenFileName(this, "Importer le modèle Siwis",
        QStandardPaths::writableLocation(QStandardPaths::DownloadLocation), "Modèle Siwis (*.onnx)");
    if (file.isEmpty()) return;
    try {
        installSiwis(file, siwisModelPath());
        if (source() == Source::Siwis) resetReading();
        notify("Voix Siwis installée et vérifiée. Choisis-la dans « Source sonore ».");
    } catch (const std::exception &e) { notify(QString::fromUtf8(e.what()), true); }
    refreshSiwis();
    controls();
}

void Window::notify(const QString &text, bool error) {
    if (error) errorLog.add(QDateTime::currentDateTimeUtc().toString(Qt::ISODate).toStdString(), text.toUtf8().toStdString());
    message->setStyleSheet(error ? "color: #ffb6bf;" : "");
    message->setText(text.isEmpty() ? QString("Les projets et les médias restent sur cet ordinateur.") : text);
}
void Window::updateTitle() {
    setWindowTitle("Lectura · " + (title->text().trimmed().isEmpty() ? QString("Sans titre") : title->text()) + (dirty ? " *" : ""));
}
void Window::setPresenting(bool yes) {
    if (yes == presentingNow) return;
    presentingNow = yes;
    if (yes) {
        presentationWasFullScreen = windowState().testFlag(Qt::WindowFullScreen);
        setWindowState(windowState() | Qt::WindowFullScreen);
    } else if (!presentationWasFullScreen) {
        setWindowState(windowState() & ~Qt::WindowFullScreen);
    }
    hideForPresentation(yes);
    presentButton->setText(yes ? "Quitter la présentation" : "Présenter");
    notify(yes ? "Présentation : Échap ou F5 pour revenir." : "Présentation terminée.");
}

void Window::hideForPresentation(bool yes) {
    for (auto *widget : chrome) widget->setVisible(!yes);
    if (!yes) console->setVisible(true);
}

bool Window::confirmDiscard() {
    if (!dirty) return true;
    const auto response = QMessageBox::question(this, "Modifications non enregistrées", "Enregistrer les modifications du projet ?",
        QMessageBox::Save | QMessageBox::Discard | QMessageBox::Cancel, QMessageBox::Save);
    return response == QMessageBox::Discard || (response == QMessageBox::Save && save());
}
bool Window::save(bool as) {
    syncProject();
    if (script->toPlainText().size() > maxText) { notify("Le texte dépasse 12 000 caractères.", true); return false; }
    auto path = projectPath;
    if (as || path.isEmpty()) {
        path = QFileDialog::getSaveFileName(this, "Enregistrer le projet", QDir(documentPath()).filePath(suggestedName(project, ".lectura")), "Projet Lectura (*.lectura)");
        if (path.isEmpty()) return false;
        path = ensureExtension(path, ".lectura");
    }
    try {
        project["modifieLe"] = QDateTime::currentDateTimeUtc().toString(Qt::ISODateWithMs);
        auto sound = project.value("audio").toObject();
        if (source() == Source::File && !audioPath.isEmpty()) {
            sound["fichierLocal"] = storeAudioSidecar(path, audioPath, sound.value("fichierLocal").toString());
            project["audio"] = sound;
        }
        saveProject(path, project); projectPath = path; dirty = false; updateTitle();
        draft::saved(draftFile, draft::State{project, projectPath, source() == Source::File ? audioPath : QString(), false}, draftKey);
        notify("Projet enregistré · " + QFileInfo(path).fileName()); return true;
    } catch (const std::exception &e) { notify(QString::fromUtf8(e.what()), true); return false; }
}
void Window::exportPng() {
    const auto path = QFileDialog::getSaveFileName(this, "Capturer la scène", QDir(documentPath()).filePath(suggestedName(project, ".png")), "Image PNG (*.png)");
    if (path.isEmpty()) return;
    if (content->grab().save(ensureExtension(path, ".png"), "PNG")) notify("Capture PNG enregistrée.");
    else notify("Impossible d’enregistrer la capture.", true);
}
void Window::exportWav() {
    const auto track = player.track();
    if (!track || track->pcm.isEmpty()) return;
    const auto path = QFileDialog::getSaveFileName(this, "Exporter la piste sonore", QDir(documentPath()).filePath(suggestedName(project, ".wav")), "Audio WAV (*.wav)");
    if (path.isEmpty()) return;
    try { saveFile(ensureExtension(path, ".wav"), track->wav()); notify("Piste WAV enregistrée."); }
    catch (const std::exception &e) { notify(QString::fromUtf8(e.what()), true); }
}
void Window::exportMp3() {
    const auto track = player.track();
    if (!track || track->pcm.isEmpty()) return;
    const auto path = QFileDialog::getSaveFileName(this, "Exporter la piste en MP3", QDir(documentPath()).filePath(suggestedName(project, ".mp3")), "Audio MP3 (*.mp3)");
    if (path.isEmpty()) return;
    const auto destination = ensureExtension(path, ".mp3");
    notify("Encodage MP3 en cours…");
    // L’encodage tourne hors de l’interface ; le fichier n’apparaît qu’une fois complet.
    auto *watcher = new QFutureWatcher<QString>(this);
    connect(watcher, &QFutureWatcher<QString>::finished, this, [this, watcher, destination] {
        const auto error = watcher->result();
        watcher->deleteLater();
        if (error.isEmpty()) { rememberExport(destination); notify("Piste MP3 enregistrée · " + QFileInfo(destination).fileName()); }
        else notify(error, true);
    });
    watcher->setFuture(QtConcurrent::run([track, destination] {
        try { lectura::exportMp3(*track, destination); return QString(); }
        catch (const std::exception &e) { return QString::fromUtf8(e.what()); }
    }));
}

void Window::exportVideo() {
    if (!exportMovie->isEnabled()) return;
    if (!ensureSource()) return;
    // Trois formats comme Android ; 9:16 par défaut. Ancien réglage « export/portrait » gardé à la lecture.
    const QStringList formats{"16:9 · paysage · 1280 × 720", "1:1 · carré · 720 × 720", "9:16 · vertical · 720 × 1280"};
    const QString savedRatio = QSettings().contains("export/format")
        ? QSettings().value("export/format").toString()
        : (QSettings().contains("export/portrait") ? (QSettings().value("export/portrait").toBool() ? QStringLiteral("9:16") : QStringLiteral("16:9")) : QStringLiteral("9:16"));
    const int defaultIndex = static_cast<int>(videoFormatFromRatio(savedRatio));  // ordre de la liste = ordre de l’enum
    bool ok = false;
    const auto layout = QInputDialog::getItem(this, "Exporter la vidéo", "Format vidéo · 30 images/s", formats, defaultIndex, false, &ok);
    if (!ok) return;
    const VideoFormat format = layout == formats.at(0) ? VideoFormat::Landscape : layout == formats.at(1) ? VideoFormat::Square : VideoFormat::Portrait;
    QFileDialog file(this, "Enregistrer la vidéo", documentPath(), "Vidéo MP4 (*.mp4);;Vidéo WebM (*.webm)");
    file.setAcceptMode(QFileDialog::AcceptSave);
    file.selectFile(suggestedName(project, ".mp4"));
    if (!file.exec() || file.selectedFiles().isEmpty()) return;
    videoPath = file.selectedFiles().constFirst();
    // Le filtre choisi donne le conteneur : MP4 (H.264 + AAC) ou WebM (VP9 + Opus).
    const bool webm = file.selectedNameFilter().contains("WebM");
    const QString extension = webm ? QStringLiteral(".webm") : QStringLiteral(".mp4");
    const bool named = videoPath.endsWith(".mp4", Qt::CaseInsensitive) || videoPath.endsWith(".webm", Qt::CaseInsensitive);
    if (!named) videoPath += extension;
    else if (!videoPath.endsWith(extension, Qt::CaseInsensitive)) { notify("Choisis un nom de fichier terminé par " + extension + ".", true); return; }
    QSettings().setValue("export/format", videoRatio(format));
    player.pause(); syncProject();
    const auto options = VideoOptions{format, reduced->isChecked(), webm};
    cancelVideo = std::make_shared<std::atomic_bool>(false);
    percent = std::make_shared<std::atomic_int>(-1);
    exportDialog = new QProgressDialog("Préparation de la piste sonore…", "Annuler", 0, 0, this);
    exportDialog->setWindowTitle("Export vidéo local");
    exportDialog->setMinimumDuration(0);
    exportDialog->setAutoClose(false);
    exportDialog->setAutoReset(false);
    exportDialog->setMinimumWidth(360);
    connect(exportDialog, &QProgressDialog::canceled, this, [this] {
        if (cancelVideo) cancelVideo->store(true);
        notify("Annulation de l’export vidéo…");
    });
    exportDialog->show();
    controls();
    notify("Export vidéo en cours. Le fichier est enregistré seulement à la fin.");
    encoder.setFuture(QtConcurrent::run([data = request(), audio = player.track(), options, destination = videoPath,
        art = characters.at(cast->currentIndex()), token = cancelVideo, counter = percent] () mutable {
        try {
            if (!audio) audio = std::make_shared<Track>(prepare(data, token.get()));
            counter->store(0);
            exportMp4(data.assets, art, *audio, data.project, destination, options, token.get(),
                [&](int value) { counter->store(value, std::memory_order_relaxed); });
            return Exported{true, {}};
        } catch (const std::exception &e) { return Exported{false, QString::fromUtf8(e.what())}; }
    }));
}
void Window::videoProgress() {
    if (!exportDialog || !exportDialog->isVisible() || !percent) return;
    const int p = percent->load(std::memory_order_relaxed);
    if (p < 0) return;
    if (exportDialog->maximum() == 0) {
        exportDialog->setRange(0, 100);
        exportDialog->setLabelText("Encodage de la scène et de l’audio…");
    }
    if (p != exportDialog->value()) exportDialog->setValue(p);
}
void Window::videoFinished() {
    const auto result = encoder.result();
    const bool cancelled = cancelVideo && cancelVideo->load();
    cancelVideo.reset(); percent.reset();
    if (exportDialog) { exportDialog->hide(); exportDialog->deleteLater(); exportDialog = nullptr; }
    controls();
    if (result.wrote) rememberExport(videoPath);
    if (result.wrote) notify(QString(videoPath.endsWith(".webm", Qt::CaseInsensitive) ? "Vidéo WebM enregistrée · " : "Vidéo MP4 enregistrée · ") + QFileInfo(videoPath).fileName());
    else if (cancelled) notify("Export vidéo annulé. Aucun fichier partiel n’a été conservé.");
    else notify(result.error, true);
}

void Window::changeEvent(QEvent *event) {
    QMainWindow::changeEvent(event);
    if (event->type() == QEvent::WindowStateChange && isMinimized()) {
        if (player.state() == Transport::State::Playing) player.pause();
        if (cancelVideo) cancelVideo->store(true);
        autosave();  // Android onPause : le brouillon est écrit tout de suite
    }
}

void Window::closeEvent(QCloseEvent *event) {
    const bool unsaved = dirty;
    if (!confirmDiscard()) { event->ignore(); return; }
    // Comme sur Android : le brouillon reste (il est repris au lancement suivant), même sans enregistrer le fichier.
    Q_UNUSED(unsaved);
    autosave();  // Android onPause : brouillon écrit à la sortie
    QSettings().setValue("window/geometry", saveGeometry());
    if (cancel) cancel->store(true);
    if (cancelVideo) cancelVideo->store(true);
    QMainWindow::closeEvent(event);
}

void Window::refreshOutputStatus() {
    if (!outputStatus) return;
    const auto summary = player.sinkSummary();
    outputStatus->setText(summary.isEmpty() ? QStringLiteral("Sortie prête : %1").arg(player.outputName())
                                            : QStringLiteral("Lecture sur : %1").arg(summary));
}

void Window::refreshSpeed() {
    if (projectSpeedValue) projectSpeedValue->setText(QString::number(projectSpeed->value() / 100.0, 'f', 2) + QStringLiteral(" ×"));
}

void Window::refreshPitch() {
    if (!projectPitch) return;
    projectPitchValue->setText(QString::number(projectPitch->value() / 100.0, 'f', 2));
    // Comme Android : réglable avec la voix locale ; avec une voix HD, la hauteur est indisponible.
    const bool local = source() == Source::LocalVoice;
    projectPitch->setEnabled(local);
    if (source() == Source::Siwis) pitchNote->setText(QStringLiteral("Hauteur (non réglable avec la voix HD)"));
    else if (!local) pitchNote->setText(QStringLiteral("Sans effet avec un fichier audio ou sans son."));
    else pitchNote->setText(QString());
}

void Window::applyPitch() {
    if (loading || !projectPitch) return;
    const double pitch = projectPitch->value() / 100.0;
    auto sound = project.value("audio").toObject();
    auto voice = sound.value("voix").toObject();
    if (std::fabs(voice.value("hauteur").toDouble(1.0) - pitch) < 1e-9) return;
    voice["hauteur"] = pitch;
    sound["voix"] = voice;
    project["audio"] = sound;
    changed(true);
}

void Window::applySpeed() {
    if (loading || !projectSpeed) return;
    const double speed = projectSpeed->value() / 100.0;
    auto sound = project.value("audio").toObject();
    auto voice = sound.value("voix").toObject();
    if (std::fabs(voice.value("vitesse").toDouble(1.15) - speed) < 1e-9) return;
    voice["vitesse"] = speed;
    sound["voix"] = voice;
    project["audio"] = sound;
    changed(true);
}

ReadingLook Window::currentReading() const {
    return readingClamp({readingLetter->value() / 10.0, readingWord->value() / 10.0, readingLine->value(), readingMargin->value()});
}

void Window::choosePreset(const QString &name) {
    const auto preset = readingPreset(name);
    {
        QSignalBlocker a(readingLetter), b(readingWord), c(readingLine), d(readingMargin);
        readingLetter->setValue(int(std::lround(preset.letter * 10)));
        readingWord->setValue(int(std::lround(preset.word * 10)));
        readingLine->setValue(preset.line);
        readingMargin->setValue(preset.margin);
    }
    applyLook();
}

void Window::updateReadingPreview() {
    if (!readingPreview) return;
    const auto look = currentReading();
    QFont font = QApplication::font();
    font.setPixelSize(15);
    font.setLetterSpacing(QFont::AbsoluteSpacing, look.letter);
    font.setWordSpacing(look.word);
    readingPreview->setFont(font);
    readingPreview->setText(QStringLiteral("Le texte se lit mieux quand les lettres, les mots et les lignes respirent."));
    readingPreview->setStyleSheet(QStringLiteral("QLabel#notice { line-height: %1%; }").arg(look.line));
    readingValues->setText(QStringLiteral("Interlettrage %1 px · mots %2 px · interligne %3 % · marges %4 %")
        .arg(look.letter, 0, 'f', 1).arg(look.word, 0, 'f', 1).arg(look.line).arg(look.margin));
}

void Window::applyLook() {
    const auto look = currentReading();
    QSettings settings;
    settings.setValue("lecture/interlettrage", look.letter);
    settings.setValue("lecture/mots", look.word);
    settings.setValue("lecture/lignes", look.line);
    settings.setValue("lecture/marges", look.margin);
    {
        QSignalBlocker blocker(readingPresetBox);
        const int index = readingPresetBox->findText(readingNameFor(look));
        readingPresetBox->setCurrentIndex(index < 0 ? readingPresetBox->count() - 1 : index);
    }
    applyTheme(assetPath, settings.value("appearance/theme", "noir-rouge").toString());
    applyTerminalLook();
    setLineHeight(script->document(), look.line);
    const qreal pad = 12.0 * look.margin / 100.0;
    script->document()->setDocumentMargin(pad);
    terminal->document()->setDocumentMargin(pad);
    updateReadingPreview();
}

}
