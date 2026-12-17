#include "about_dialog.hpp"

#include "journal.hpp"

#include <QClipboard>
#include <QCoreApplication>
#include <QGuiApplication>
#include <QHBoxLayout>
#include <QLabel>
#include <QPlainTextEdit>
#include <QPushButton>
#include <QSysInfo>
#include <QVBoxLayout>

namespace lectura {
namespace {

const char *kEmptyJournal = "Aucune erreur enregistrée.";

void addSection(QVBoxLayout *layout, const QString &heading, const QString &body) {
    auto *title = new QLabel(QStringLiteral("<b>%1</b>").arg(heading));
    layout->addWidget(title);
    auto *text = new QLabel(body);
    text->setWordWrap(true);
    text->setTextInteractionFlags(Qt::TextSelectableByMouse);
    layout->addWidget(text);
}

}  // namespace

AboutDialog::AboutDialog(journal::Journal *errorLog, QWidget *parent) : QDialog(parent), errors(errorLog) {
    setWindowTitle(QStringLiteral("À propos de Lectura"));
    setMinimumWidth(560);
    auto *layout = new QVBoxLayout(this);

    addSection(layout, QStringLiteral("Lectura %1 · Linux").arg(QCoreApplication::applicationVersion()),
        QStringLiteral("Lectura transforme un texte en scène animée : un robot parle à côté d’un terminal où le texte s’affiche. "
                       "Application gratuite, sous licence MIT.\nTout le traitement se fait sur cet ordinateur. "
                       "Code et aide : github.com/initDV/Lectura"));
    addSection(layout, QStringLiteral("Confidentialité"),
        QStringLiteral("Tout reste sur ton ordinateur : aucun compte, aucune statistique, aucun traceur. Lectura ne fait aucune "
                       "requête au lancement. L’Atlas se vérifie seulement à l’ouverture de sa fenêtre, avec ton accord ; "
                       "la voix HD ne se télécharge que si tu la demandes."));
    addSection(layout, QStringLiteral("Licences"),
        QStringLiteral("• Lectura : code sous licence MIT.\n"
                       "• Voix Piper Siwis et Tom, UPMC, Gilles, MLS (Piper, MIT) : Siwis CC BY 4.0 (corpus SIWIS, Université d’Édimbourg) ; MLS CC BY 4.0 (OpenSLR 94) ; UPMC CC BY-SA 4.0 ; Gilles CC0 ; Tom AGPLv3 (fiche du modèle).\n"
                       "• Estelle (Kyutai Pocket TTS, conversion ONNX Okuvia) : CC BY 4.0. Kokoro (Sherpa-ONNX) : Apache-2.0, corpus SIWIS CC BY 4.0. Ces deux voix arrivent sur PC.\n"
                       "• ONNX Runtime (Microsoft) : MIT.\n"
                       "• eSpeak NG (voix de secours) : GPL v3.\n"
                       "• Qt 6 : LGPL v3.\n"
                       "• FFmpeg (exports MP3, MP4 et WebM) : LGPL ou GPL selon sa compilation ; LAME (MP3) : LGPL."));

    layout->addWidget(new QLabel(QStringLiteral("<b>Journal d’erreurs</b>")));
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
            .arg(QCoreApplication::applicationVersion(), QSysInfo::prettyProductName(), body));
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

void AboutDialog::refresh() {
    view->setPlainText(errors ? QString::fromStdString(errors->text(kEmptyJournal)) : QString::fromUtf8(kEmptyJournal));
}

}  // namespace lectura
