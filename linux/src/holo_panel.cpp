#include "holo_panel.hpp"

#include <QCheckBox>
#include <QComboBox>
#include <QSpinBox>
#include <QMap>
#include <QSignalBlocker>
#include <QDialog>
#include <QHBoxLayout>
#include <QLabel>
#include <QPushButton>
#include <QScrollArea>
#include <QShowEvent>
#include <QVBoxLayout>

#include <algorithm>

namespace lectura {
namespace {

QString contextLabel(const QString &id) {
    if (id == holo::kContextTechnique) return QStringLiteral("Technique");
    if (id == holo::kContextRecit) return QStringLiteral("Récit");
    return QStringLiteral("Automatique");
}

QString statusLabel(const QString &status) {
    static const QMap<QString, QString> names = {
        {"retenu", "retenu"}, {"bloque", "bloqué"}, {"manuel", "forcé à la main"},
        {"chevauchement", "chevauche un autre"}, {"faible", "candidat faible"},
        {"repetition", "déjà posé, répétition"}, {"conflit", "conflit de forçage"}};
    return names.value(status, status);
}

// Vide un layout et ses sous-layouts : leurs widgets sont libérés, sans rester visibles.
void clearLayout(QLayout *layout) {
    while (QLayoutItem *item = layout->takeAt(0)) {
        if (QWidget *w = item->widget()) w->deleteLater();
        else if (QLayout *sub = item->layout()) {
            clearLayout(sub);
            delete sub;
        }
        delete item;
    }
}

QString kindLabel(const QString &kind) {
    QString out = kind.startsWith("narratif") ? QStringLiteral("récit") : QStringLiteral("exposé");
    if (kind.endsWith(QStringLiteral("-contexte"))) out += QStringLiteral(", contexte imposé");
    return out;
}

}  // namespace

HoloPanel::HoloPanel(QWidget *parent) : QWidget(parent) {
    auto *layout = new QVBoxLayout(this);
    layout->setContentsMargins(0, 0, 0, 0);
    auto *modes = new QHBoxLayout;
    yes = new QPushButton(QStringLiteral("Oui"));
    no = new QPushButton(QStringLiteral("Non"));
    for (QPushButton *b : {yes, no}) {
        b->setCheckable(true);
        b->setCursor(Qt::PointingHandCursor);
        modes->addWidget(b);
    }
    connect(yes, &QPushButton::clicked, this, [this] { setMode(true); Q_EMIT modeChanged(true); });
    connect(no, &QPushButton::clicked, this, [this] { setMode(false); Q_EMIT modeChanged(false); });
    layout->addLayout(modes);

    contextBox = new QComboBox;
    for (const char *id : {holo::kContextAuto, holo::kContextTechnique, holo::kContextRecit})
        contextBox->addItem(contextLabel(QLatin1String(id)), QLatin1String(id));
    connect(contextBox, &QComboBox::currentIndexChanged, this, [this](int) {
        Q_EMIT contextChanged(contextBox->currentData().toString());
    });
    layout->addWidget(contextBox);

    summary = new QLabel;
    summary->setWordWrap(true);
    layout->addWidget(summary);

    // Cerveau : conseil optionnel, éteint par défaut. Il n’agit pas sur le placement.
    cerveauBox = new QCheckBox(QStringLiteral("Cerveau (conseil, désactivé par défaut)"));
    cerveauBox->setToolTip(QStringLiteral("Propose des fiches Atlas et un triage. Le placement des hologrammes reste celui de Lectura."));
    connect(cerveauBox, &QCheckBox::toggled, this, [this](bool on) { Q_EMIT cerveauChanged(on); });
    layout->addWidget(cerveauBox);
    cerveauLine = new QLabel;
    cerveauLine->setWordWrap(true);
    cerveauLine->setObjectName(QStringLiteral("cerveauLine"));
    cerveauLine->setVisible(false);
    layout->addWidget(cerveauLine);
    journalBox = new QCheckBox(QStringLiteral("Journal local du Cerveau (pour les tests, hors dépôt)"));
    journalBox->setToolTip(QStringLiteral("Écrit les phrases, les scores et les versions dans le dossier de données de Lectura. Rien n’est envoyé."));
    connect(journalBox, &QCheckBox::toggled, this, [this](bool on) { Q_EMIT journalChanged(on); });
    layout->addWidget(journalBox);

    install = new QPushButton(QStringLiteral("Installer des packs Atlas…"));
    install->setCursor(Qt::PointingHandCursor);
    connect(install, &QPushButton::clicked, this, [this] { Q_EMIT installRequested(); });
    layout->addWidget(install);

    auto *timing = new QHBoxLayout;
    auto *delayLabel = new QLabel(QStringLiteral("Délai avant qu’un même hologramme revienne"));
    delayLabel->setWordWrap(true);
    timing->addWidget(delayLabel, 1);
    delay = new QSpinBox;
    delay->setRange(0, 600);
    delay->setSuffix(QStringLiteral(" s"));
    connect(delay, &QSpinBox::valueChanged, this, [this](int seconds) { Q_EMIT delayChanged(seconds); });
    timing->addWidget(delay);
    layout->addLayout(timing);

    diagnosis = new QPushButton(QStringLiteral("Diagnostic"));
    diagnosis->setCursor(Qt::PointingHandCursor);
    connect(diagnosis, &QPushButton::clicked, this, [this] {
        if (!dialog) {
            dialog = new QDialog(this);
            dialog->setWindowTitle(QStringLiteral("Diagnostic des hologrammes"));
            dialog->resize(560, 620);
            auto *outer = new QVBoxLayout(dialog);
            auto *scroll = new QScrollArea;
            scroll->setWidgetResizable(true);
            auto *body = new QWidget;
            diagnosisLayout = new QVBoxLayout(body);
            scroll->setWidget(body);
            outer->addWidget(scroll);
        }
        rebuildDiagnosis();
        dialog->show();
        dialog->raise();
    });
    layout->addWidget(diagnosis);
    setMode(false);
}

void HoloPanel::setMode(bool on) {
    QSignalBlocker a(yes), b(no);
    yes->setChecked(on);
    no->setChecked(!on);
}

void HoloPanel::setCerveauState(bool on, const QString &line) {
    {
        QSignalBlocker blocker(cerveauBox);
        cerveauBox->setChecked(on);
    }
    cerveauLine->setText(on ? line : QString());
    cerveauLine->setVisible(on && !line.isEmpty());
    // Éteint : seule la case « Cerveau » est visible ; le journal n’apparaît qu’avec le Cerveau allumé.
    journalBox->setVisible(on);
}

void HoloPanel::setJournalState(bool on) {
    QSignalBlocker blocker(journalBox);
    journalBox->setChecked(on);
}

void HoloPanel::setDelay(int seconds) {
    QSignalBlocker blocker(delay);
    delay->setValue(std::clamp(seconds, 0, 600));
}

void HoloPanel::setContext(const QString &context) {
    QSignalBlocker blocker(contextBox);
    contextBox->setCurrentIndex(std::max(0, contextBox->findData(context)));
}

void HoloPanel::setPlan(const QString &shown, const holo::Result &plan, bool isPlanned, const QString &message) {
    text = shown;
    result = plan;
    planned = isPlanned;
    status = message;
    if (isPlanned) {
        summary->setText(QStringLiteral("%1 hologramme(s) prévu(s) dans le texte, sur %2 passage(s).")
                             .arg(int(plan.placements.size())).arg(plan.blocks));
    } else {
        summary->setText(message);
    }
    diagnosis->setEnabled(isPlanned);
    if (dialog && dialog->isVisible()) rebuildDiagnosis();
}

void HoloPanel::showEvent(QShowEvent *event) {
    QWidget::showEvent(event);
    Q_EMIT activated();
}

void HoloPanel::rebuildDiagnosis() {
    if (!diagnosisLayout) return;
    clearLayout(diagnosisLayout);
    if (!planned) {
        diagnosisLayout->addWidget(new QLabel(status));
        return;
    }
    if (result.blocks == 0) {
        diagnosisLayout->addWidget(new QLabel(QStringLiteral("Aucun passage à analyser.")));
    }
    for (const auto &block : result.detail) {
        auto *title = new QLabel(QStringLiteral("<b>Passage</b> — %1 · %2 émotionnelle(s) · %3 candidat(s)")
                                     .arg(kindLabel(block->kind)).arg(block->emotional).arg(block->candidates));
        title->setTextFormat(Qt::RichText);
        diagnosisLayout->addWidget(title);
        if (block->picks.empty()) {
            diagnosisLayout->addWidget(new QLabel(QStringLiteral("Aucun hologramme à ce passage.")));
            continue;
        }
        auto picks = block->picks;
        std::stable_sort(picks.begin(), picks.end(), [](const holo::Pick &a, const holo::Pick &b) { return a.from < b.from; });
        for (const holo::Pick &pick : picks) {
            const QString window = text.mid(pick.from, pick.to - pick.from);
            auto *row = new QHBoxLayout;
            auto *line = new QLabel(QStringLiteral("%1 · %2 (score %3)")
                                        .arg(statusLabel(pick.status), pick.title)
                                        .arg(pick.score, 0, 'f', 1));
            line->setWordWrap(true);
            row->addWidget(line, 1);
            QString action, label, id;
            if (pick.status == "retenu") { action = holo::kActionBlock; label = QStringLiteral("Désactiver"); }
            else if (pick.status == "bloque") { label = QStringLiteral("Réactiver"); }
            else if (pick.status == "manuel") { label = QStringLiteral("Retirer"); }
            else { action = holo::kActionForce; label = QStringLiteral("Forcer"); id = pick.id; }
            auto *button = new QPushButton(label);
            button->setCursor(Qt::PointingHandCursor);
            connect(button, &QPushButton::clicked, this, [this, action, window, id] { Q_EMIT decide(action, window, id); });
            row->addWidget(button);
            diagnosisLayout->addLayout(row);
        }
    }
    diagnosisLayout->addStretch();
}

}  // namespace lectura
