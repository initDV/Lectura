#include "tutorial_dialog.hpp"

#include <QHBoxLayout>
#include <QLabel>
#include <QPushButton>
#include <QVBoxLayout>

#include <algorithm>

namespace lectura {

QString TutorialDialog::title(int n) {
    static const char *titles[] = {"1. Écris ou colle ton texte", "2. Choisis la voix", "3. Lance la scène"};
    return QString::fromUtf8(titles[std::clamp(n, 1, 3) - 1]);
}

QString TutorialDialog::body(int n) {
    static const char *bodies[] = {
        "Une ligne qui commence par « $ » est une commande, par « # » un commentaire : elles s’affichent sans être lues. "
        "Le reste est lu à voix haute.",
        "La voix de cet ordinateur (eSpeak NG) lit le texte, sans fichier audio. Tu peux aussi importer ton propre "
        "enregistrement (« Importer un fichier audio… ») ou télécharger la voix HD (« Télécharger la voix Siwis HD », Réglages). "
        "Le robot bouge la bouche au rythme du son.",
        "Clique sur « ▶ Lire » (Ctrl+Espace). Pour masquer les commandes pendant une prise, appuie sur « Présenter » (F5). "
        "On commence avec un texte d’exemple.",
    };
    return QString::fromUtf8(bodies[std::clamp(n, 1, 3) - 1]);
}

TutorialDialog::TutorialDialog(QWidget *parent) : QDialog(parent) {
    setWindowTitle(QStringLiteral("Bienvenue dans Lectura"));
    setMinimumWidth(480);
    auto *layout = new QVBoxLayout(this);
    heading = new QLabel;
    heading->setWordWrap(true);
    heading->setAlignment(Qt::AlignCenter);
    layout->addWidget(heading);
    text = new QLabel;
    text->setWordWrap(true);
    text->setAlignment(Qt::AlignCenter);
    layout->addWidget(text);
    dots = new QLabel;
    dots->setAlignment(Qt::AlignCenter);
    layout->addWidget(dots);

    auto *buttons = new QHBoxLayout;
    buttons->addStretch(1);
    skip = new QPushButton(QStringLiteral("Passer"));
    next = new QPushButton(QStringLiteral("Suivant"));
    next->setDefault(true);
    buttons->addWidget(skip);
    buttons->addWidget(next);
    layout->addLayout(buttons);

    connect(skip, &QPushButton::clicked, this, &QDialog::reject);
    connect(next, &QPushButton::clicked, this, [this] {
        if (current < 3) showStep(current + 1);
        else accept();
    });
    showStep(1);
}

void TutorialDialog::showStep(int n) {
    current = std::clamp(n, 1, 3);
    heading->setText(QStringLiteral("<b>%1</b>").arg(title(current)));
    text->setText(body(current));
    QString marks;
    for (int j = 1; j <= 3; ++j) marks += (j == current ? QStringLiteral("●") : QStringLiteral("○")) + (j < 3 ? QStringLiteral("  ") : QString());
    dots->setText(marks);
    next->setText(current < 3 ? QStringLiteral("Suivant") : QStringLiteral("Commencer"));
}

}  // namespace lectura
