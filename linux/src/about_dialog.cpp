#include "about_dialog.hpp"

#include "journal.hpp"
#include "release.hpp"
#include "updater.hpp"

#include <QClipboard>
#include <QColor>
#include <QFrame>
#include <QGraphicsDropShadowEffect>
#include <QCoreApplication>
#include <QGuiApplication>
#include <QHBoxLayout>
#include <QLabel>
#include <QPlainTextEdit>
#include <QProcess>
#include <QProgressBar>
#include <QPushButton>
#include <QStandardPaths>
#include <QSysInfo>
#include <QVBoxLayout>

namespace lectura {
namespace {

const char *kEmptyJournal = "Aucune erreur enregistrée.";

// Titre de section : légende en gras, style « caption » du thème.
QLabel *sectionTitle(const QString &text) {
    auto *title = new QLabel(text);
    title->setObjectName(QStringLiteral("caption"));
    return title;
}

// Section en carte (fond surface, contour, rayon large) avec ombre portée, comme les fenêtres Android.
void addSection(QVBoxLayout *layout, const QString &heading, const QString &body) {
    auto *box = new QFrame;
    box->setProperty("card", true);
    auto *inside = new QVBoxLayout(box);
    inside->setContentsMargins(18, 14, 18, 16);
    inside->setSpacing(6);
    inside->addWidget(sectionTitle(heading));
    auto *text = new QLabel(body);
    text->setWordWrap(true);
    text->setTextInteractionFlags(Qt::TextSelectableByMouse);
    inside->addWidget(text);
    auto *shadow = new QGraphicsDropShadowEffect(box);
    shadow->setBlurRadius(22);
    shadow->setOffset(0, 6);
    shadow->setColor(QColor(0, 0, 0, 110));
    box->setGraphicsEffect(shadow);
    layout->addWidget(box);
}

}  // namespace

AboutDialog::AboutDialog(journal::Journal *errorLog, Updater *updates, QWidget *parent)
    : QDialog(parent), errors(errorLog), updater(updates) {
    setWindowTitle(QStringLiteral("À propos de Lectura"));
    setMinimumWidth(560);
    auto *layout = new QVBoxLayout(this);
    layout->setContentsMargins(22, 20, 22, 22);
    layout->setSpacing(12);
    // En-tête : surtitre et titre, comme les autres fenêtres du studio.
    auto *eyebrow = new QLabel(QStringLiteral("À PROPOS"));
    eyebrow->setObjectName(QStringLiteral("eyebrow"));
    layout->addWidget(eyebrow);
    auto *heading = new QLabel(QStringLiteral("Lectura"));
    heading->setObjectName(QStringLiteral("heading"));
    layout->addWidget(heading);

    addSection(layout, QStringLiteral("Lectura %1 · Linux").arg(packageVersion()),
        QStringLiteral("Lectura transforme un texte en scène animée : un robot parle à côté d’un terminal où le texte s’affiche. "
                       "Application gratuite. © 2026 ROC W.K.A OUEDRAOGO (initDV). Tous droits réservés.\nTout le traitement se fait sur cet ordinateur. "
                       "Code et aide : github.com/initDV/Lectura"));
    addSection(layout, QStringLiteral("Confidentialité"),
        QStringLiteral("Tout reste sur ton ordinateur : aucun compte, aucune statistique, aucun traceur. Lectura ne fait aucune "
                       "requête au lancement. L’Atlas se vérifie seulement à l’ouverture de sa fenêtre, avec ton accord ; "
                       "la voix HD ne se télécharge que si tu la demandes. La mise à jour ne se cherche que si tu cliques "
                       "sur « Rechercher une mise à jour »."));

    if (updater) {
        layout->addWidget(sectionTitle(QStringLiteral("Mise à jour")));
        updateStatus = new QLabel(QStringLiteral("Lectura ne vérifie jamais les mises à jour toute seule."));
        updateStatus->setWordWrap(true);
        layout->addWidget(updateStatus);
        updateBar = new QProgressBar;
        updateBar->setRange(0, 1000);
        updateBar->setFormat(QStringLiteral("%p %"));
        updateBar->hide();
        layout->addWidget(updateBar);
        auto *row = new QHBoxLayout;
        checkButton = new QPushButton(QStringLiteral("Rechercher une mise à jour"));
        installButton = new QPushButton(QStringLiteral("Installer"));
        laterButton = new QPushButton(QStringLiteral("Plus tard"));
        restartButton = new QPushButton(QStringLiteral("Relancer Lectura"));
        installButton->hide();
        laterButton->hide();
        restartButton->hide();
        row->addWidget(checkButton);
        row->addWidget(installButton);
        row->addWidget(laterButton);
        row->addWidget(restartButton);
        row->addStretch(1);
        layout->addLayout(row);

        connect(checkButton, &QPushButton::clicked, this, [this] { startCheck(); });
        connect(installButton, &QPushButton::clicked, this, [this] {
            if (updater->busy()) { updater->cancel(); return; }
            installButton->setText(QStringLiteral("Interrompre"));
            updateBar->setValue(0);
            updateBar->show();
            updateStatus->setText(QStringLiteral("Téléchargement en cours. Il reprend là où il s’est arrêté après une interruption."));
            laterButton->hide();
            updater->install();
        });
        connect(laterButton, &QPushButton::clicked, this, [this] {
            installButton->hide();
            laterButton->hide();
            updateStatus->setText(QStringLiteral("Mise à jour reportée. Tu peux la rechercher à nouveau quand tu veux."));
        });
        connect(restartButton, &QPushButton::clicked, this, [this] {
            // Après l’installation, la nouvelle version est dans /usr/bin ; le processus courant peut déjà être remplacé.
            const auto program = QStandardPaths::findExecutable(QStringLiteral("lectura"));
            QProcess::startDetached(program.isEmpty() ? QCoreApplication::applicationFilePath() : program, {});
            QCoreApplication::quit();
        });
        connect(updater, &Updater::checked, this, &AboutDialog::onChecked);
        connect(updater, &Updater::progress, this, &AboutDialog::onProgress);
        connect(updater, &Updater::finished, this, &AboutDialog::onFinished);
    }

    addSection(layout, QStringLiteral("Licences"),
        QStringLiteral("• Lectura : © 2026 ROC W.K.A OUEDRAOGO (initDV). Tous droits réservés. Versions antérieures publiées sous MIT (Rakfyh-debug, 2026).\n"
                       "• Moteur Piper (MIT). Voix Piper, chacune sous sa propre licence :\n"
                       "   – Siwis : CC BY 4.0 (corpus SIWIS, Université d’Édimbourg) ;\n"
                       "   – MLS 1 à 6 : CC BY 4.0 (OpenSLR 94) ;\n"
                       "   – UPMC : CC BY-SA 4.0 (MaryTTS, Jessica et Pierre) : une adaptation se partage sous les mêmes conditions ;\n"
                       "   – Tom : AGPLv3, selon la fiche du modèle : la redistribution et les services qui le font tourner doivent "
                       "fournir le code source correspondant.\n"
                       "• Estelle (Kyutai Pocket TTS, réf. Alba MacKenna, conversion ONNX Okuvia) : CC BY 4.0. "
                       "• Kokoro v1.0 (hexgrad, poids et moteur) et archive Sherpa-ONNX (k2-fsa) : Apache-2.0. "
                       "Voix Siwis de Kokoro (ff_siwis) : corpus SIWIS, CC BY 4.0 (Université d’Édimbourg).\n"
                       "• Estelle n’est pas encore disponible sur PC.\n"
                       "• ONNX Runtime (Microsoft) : MIT.\n"
                       "• eSpeak NG (voix locale de secours) : GPL v3. Kokoro ne l’utilise pas : sa phonétisation est celle de Lectura (MIT).\n"
                       "• Qt 6 : LGPL v3.\n"
                       "• FFmpeg (exports MP3, MP4 et WebM) : LGPL ou GPL selon sa compilation ; LAME (MP3) : LGPL."));

    layout->addWidget(sectionTitle(QStringLiteral("Journal d’erreurs")));
    auto *help = new QLabel(QStringLiteral("Les 50 dernières erreurs, gardées uniquement sur cet ordinateur. "
                                           "Copie le rapport pour demander de l’aide."));
    help->setWordWrap(true);
    layout->addWidget(help);
    view = new QPlainTextEdit;
    view->setReadOnly(true);
    view->setMinimumHeight(140);
    layout->addWidget(view);

    auto *buttons = new QHBoxLayout;
    auto *copy = new QPushButton(QStringLiteral("Copier le rapport d’erreur"));
    auto *clear = new QPushButton(QStringLiteral("Vider le journal"));
    auto *close = new QPushButton(QStringLiteral("Fermer"));
    auto *tutorial = new QPushButton(QStringLiteral("Revoir le tutoriel"));
    buttons->addWidget(copy);
    buttons->addWidget(clear);
    buttons->addStretch(1);
    buttons->addWidget(tutorial);
    buttons->addWidget(close);
    layout->addLayout(buttons);

    connect(copy, &QPushButton::clicked, this, [this] {
        const auto body = errors ? QString::fromStdString(errors->text(kEmptyJournal)) : QString::fromUtf8(kEmptyJournal);
        QGuiApplication::clipboard()->setText(QStringLiteral("Lectura %1 (Linux)\n%2\n%3")
            .arg(packageVersion(), QSysInfo::prettyProductName(), body));
    });
    connect(clear, &QPushButton::clicked, this, [this] {
        if (errors) errors->clear();
        refresh();
    });
    connect(close, &QPushButton::clicked, this, &QDialog::accept);
    connect(tutorial, &QPushButton::clicked, this, [this] {
        Q_EMIT tutorialRequested();
        accept();
    });
    refresh();
}

void AboutDialog::startCheck() {
    if (!updater || updater->busy()) return;
    checkButton->setEnabled(false);
    updateStatus->setText(QStringLiteral("Recherche en cours sur GitHub…"));
    updater->check();
}

void AboutDialog::onChecked(bool newer, const QString &message) {
    checkButton->setEnabled(true);
    updateStatus->setText(message);
    installButton->setText(QStringLiteral("Installer"));
    installButton->setVisible(newer);
    laterButton->setVisible(newer);
}

void AboutDialog::onProgress(qint64 received, qint64 total) {
    updateBar->setValue(total > 0 ? int(received * 1000 / total) : 0);
}

void AboutDialog::onFinished(bool ok, const QString &message) {
    updateBar->hide();
    updateStatus->setText(message);
    installButton->setText(QStringLiteral("Installer"));
    if (ok) {
        // Installé : proposer de relancer maintenant, ou plus tard.
        installButton->hide();
        restartButton->show();
        laterButton->show();
        checkButton->setEnabled(true);
    } else {
        // Échec ou interruption : « Installer » reprend le téléchargement.
        installButton->show();
        laterButton->show();
        checkButton->setEnabled(true);
    }
}

void AboutDialog::refresh() {
    view->setPlainText(errors ? QString::fromStdString(errors->text(kEmptyJournal)) : QString::fromUtf8(kEmptyJournal));
}

}  // namespace lectura
