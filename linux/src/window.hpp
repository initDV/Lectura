#pragma once

#include "journal.hpp"
#include "stage.hpp"
#include "transcript.hpp"
#include "model_download.hpp"
#include "hd_voices.hpp"
#include "cerveau_client.hpp"
#include "holo_plan.hpp"
#include "holo_show.hpp"
#include "updater.hpp"
#include "transport.hpp"
#include "reading.hpp"
#include <QFutureWatcher>
#include <QHash>
#include <QList>
#include <QStringList>
#include <QMainWindow>
#include <QTimer>
#include <vector>

class QAction;
class QCheckBox;
class QCloseEvent;
class QComboBox;
class QDoubleSpinBox;
class QSpinBox;
class QLabel;
class QProgressBar;
class QLineEdit;
class QPlainTextEdit;
class QProgressDialog;
class QPushButton;
class QSlider;
class QStackedWidget;
class QTextEdit;

namespace lectura {
class HoloPanel;
class TileLoader;
/** Thèmes d’apparence (identifiants et libellés, dans l’ordre du menu Appli). */
QStringList themeIds();
QStringList themeLabels();
/** Applique le thème à l’application : palette Qt et feuille de style modèle theme.qss. */
void applyTheme(const QString &assets, const QString &id);
/** Charge les polices libres (OFL) de assets/fonts, une seule fois. */
void registerFonts(const QString &assets);
class Window final : public QMainWindow {
public:
    explicit Window(const QString &assets);
    ~Window() override;
    void openPath(const QString &path);
    /** Ouverture de 5 secondes, sans sortie au clic. À lancer après show(). */
    void playIntro();
    /** Présentation : la scène et la lecture seules, plein écran (F5 ou bouton ; Échap pour revenir). Comme Android. */
    void setPresenting(bool yes);
    bool presenting() const { return presentingNow; }
    /** Erreurs affichées depuis le lancement (journal d’erreurs de « À propos », D30). */
    const journal::Journal &errorJournal() const { return errorLog; }
protected:
    void closeEvent(QCloseEvent *event) override;
    // Réduction de la fenêtre = « application en arrière-plan » (Android onPause) : pause et arrêt de l’export.
    void changeEvent(QEvent *event) override;
    void showEvent(QShowEvent *event) override;
private:
    struct Prepared { std::shared_ptr<const Track> track; QString error; };
    struct Exported { bool wrote = false; QString error; };
    void ui(const QString &assets);
    void hideForPresentation(bool yes);
    void readProject(QJsonObject data, const QString &path);
    void syncProject();
    /** Brouillon automatique : écrit si le projet a changé (toutes les 5 s, comme Android). */
    void autosave();
    /** Didacticiel (D31) : une fois, à la première ouverture ; ouvert aussi depuis « À propos ». */
    void showTutorial();
    /** checkNow : lance la recherche de mise à jour (clic sur « Rechercher une mise à jour » dans Réglages). */
    void showAbout(bool checkNow = false);
    void changed(bool invalidates);
    void resetReading();
    void setScene();
    void playPause();
    void begin();
    void prepared();
    void refresh();
    void controls();
    void looks();
    void applyTerminalLook();
    void restyleTerminal();
    void transcript(const QString &text, int chars);
    void notify(const QString &message, bool error = false);
    void updateTitle();
    bool confirmDiscard();
    bool save(bool as = false);
    void chooseAudio();
    /** Remplit la liste « Sortie audio » ; la sortie choisie reste sélectionnée si elle est présente. */
    void fillOutputs();
    void refreshOutputStatus();
    /** Vitesse de la voix : enregistrée dans le projet ; la piste est refaite. */
    void applySpeed();
    void refreshSpeed();
    void applyPitch();
    void refreshPitch();
    /** Lisibilité et polices : enregistrées, puis appliquées au thème, au terminal et au texte. */
    void applyLook();
    void updateReadingPreview();
    void choosePreset(const QString &name);
    ReadingLook currentReading() const;
    void openLibrary();
    void importSubtitles();
    void exportSubtitles();
    /** Voix Siwis HD : téléchargement dans l’application, suppression, import manuel. */
    void downloadSiwis();
    void removeSiwis();
    void importSiwis();
    void refreshSiwis();
    /** Voix Lectura HD choisie dans Réglages (Siwis par défaut) ; téléchargement des autres voix Piper. */
    const HdVoice &currentHdVoice() const;
    void downloadHd();
    bool ensureSource();
    Request request() const;
    void exportPng();
    void exportWav();
    void exportMp3();
    void exportVideo();
    void videoProgress();
    void videoFinished();
    Source source() const;
    int characterRow(const QString &id) const;

    const QString assetPath;
    QVector<Art> characters;
    QJsonObject project;
    QString projectPath, audioPath;
    bool dirty = false, loading = false, preparing = false, wasPlaying = false;
    QTimer timer;
    QTimer draftTimer;
    journal::Journal errorLog;
    QString draftFile, draftKey;
    QElapsedTimer idle;
    double lastFrame = -2, lastIdle = -1;
    bool lastReduced = false;
    Transport player;
    QComboBox *output = nullptr;
    QPushButton *siwisButton = nullptr;
    QLabel *siwisStatus = nullptr;
    QProgressBar *siwisBar = nullptr;
    ModelDownload *siwisDownload = nullptr;
    HdVoiceDownload *hdDownload = nullptr;
    Updater *updater = nullptr;
    QComboBox *hdVoiceBox = nullptr;
    QMediaDevices *devices = nullptr;
    QFutureWatcher<Prepared> job;
    std::shared_ptr<std::atomic_bool> cancel;
    QFutureWatcher<Exported> encoder;
    std::shared_ptr<std::atomic_bool> cancelVideo;
    std::shared_ptr<std::atomic_int> percent;
    QProgressDialog *exportDialog = nullptr;
    QString videoPath;

    Stage *stage = nullptr;

    // Hologrammes : Oui / Non (réglage de l’application, comme atlasMode), contexte et décisions du projet.
    // Le plan est calculé sur le texte affiché par holo::plan (planificateur C++).
    HoloPanel *holoPanel = nullptr;
    bool holoOn = false;
    QString holoContext = QStringLiteral("auto");
    std::vector<holo::Decision> holoDecisions;
    std::vector<holo::TriggerEntry> holoEntries;
    // Empreinte de l’Atlas installé (vide si absent ou ambigu : aucun BACKLOG) et dernière ligne journalisée.
    QString holoAtlasSha, holoCerveauKey;
    // Serveur local du Cerveau : requête asynchrone, réponse ignorée si la phrase a changé entre-temps.
    cerveau::LocalClient *cerveauClient = nullptr;
    void holoCerveauRefresh(const QString &shown, bool cerveauOn);
    void holoCerveauDone(const QString &key, const QString &reason);
    holo::Gate holoGate;
    // Fenêtres d’apparition sur la lecture (recalculées quand le texte, le contexte, les décisions, le catalogue ou le délai changent).
    std::vector<holo::Show> holoShows;
    QString holoShowsKey;
    QHash<QString, std::shared_ptr<const holo::HologramArt>> holoArts;
    void holoSetMode(bool on);
    void holoSetDelay(int seconds);
    void holoLoadCatalogue();
    void holoRefresh();
    void holoUpdatePanel();
    void holoEnsureGate();
    const std::vector<holo::Show> &holoTimeline(const Track &track);
    void openAtlas();
    void holoDecide(const QString &action, const QString &text, const QString &id);
    QWidget *content = nullptr;
    QWidget *console = nullptr;
    QStackedWidget *pages = nullptr;
    QTextEdit *terminal = nullptr;
    QPlainTextEdit *script = nullptr;
    QLineEdit *title = nullptr;
    QComboBox *cast = nullptr, *audio = nullptr, *motion = nullptr;
    QCheckBox *reduced = nullptr, *emotions = nullptr;
    QLabel *receipt = nullptr, *character = nullptr, *phase = nullptr, *timecode = nullptr, *count = nullptr, *message = nullptr;
    QAction *exportMovie = nullptr;
    QPushButton *movieButton = nullptr, *deckExportButton = nullptr;
    TileLoader *loader = nullptr;
    QDoubleSpinBox *cameraSize = nullptr, *cameraZoom = nullptr, *cameraHorizontal = nullptr, *cameraVertical = nullptr;
    QSpinBox *cps = nullptr, *terminalSizeBox = nullptr;
    QComboBox *terminalFontBox = nullptr;
    // Lot 1 : projet, sortie audio, polices et lisibilité.
    QComboBox *projectFormat = nullptr, *interfaceFont = nullptr, *readingPresetBox = nullptr;
    QSpinBox *interfaceSizeBox = nullptr;
    QSlider *projectSpeed = nullptr, *projectVolume = nullptr, *projectPitch = nullptr;
    QLabel *projectPitchValue = nullptr, *pitchNote = nullptr;
    QSlider *readingLetter = nullptr, *readingWord = nullptr, *readingLine = nullptr, *readingMargin = nullptr;
    QLabel *projectSpeedValue = nullptr, *outputStatus = nullptr, *readingPreview = nullptr, *readingValues = nullptr;
    QPushButton *expandText = nullptr;
    QLineEdit *terminalTitleEdit = nullptr;
    QLabel *consoleTitle = nullptr, *terminalPreview = nullptr;
    QPushButton *decorButtons[4] = {};
    QCheckBox *solidBackground = nullptr;
    QPushButton *fondButton = nullptr;
    std::shared_ptr<std::atomic_int> progress;
    QPushButton *read = nullptr, *stop = nullptr, *pick = nullptr;
    QSlider *seek = nullptr, *volume = nullptr;
    int visibleChars = 0;
    QString terminalText;
    bool presentingNow = false, presentationWasFullScreen = false;
    QList<QWidget *> chrome;
    QPushButton *presentButton = nullptr;
    QComboBox *terminalThemeBox = nullptr;
    TerminalLook terminalLook;
};
}
