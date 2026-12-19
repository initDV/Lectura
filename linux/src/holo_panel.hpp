#pragma once

// Commandes des hologrammes sur la page HOLO (PC) : Oui / Non, contexte, bilan et diagnostic par passage.
// La vue ne calcule rien : le plan est donné par la fenêtre (holo::plan sur le texte affiché).

#include "holo_plan.hpp"

#include <QString>
#include <QWidget>

class QCheckBox;
class QComboBox;
class QDialog;
class QLabel;
class QPushButton;
class QSpinBox;
class QVBoxLayout;

namespace lectura {

class HoloPanel final : public QWidget {
    Q_OBJECT
public:
    explicit HoloPanel(QWidget *parent = nullptr);
    /** Oui (true) ou Non : réglage de l’application, comme atlasMode sur Android. Sans signal. */
    void setMode(bool on);
    /** Contexte : auto, technique ou recit. Sans signal. */
    void setContext(const QString &context);
    /** Délai de réapparition d’un même hologramme, en secondes (0 à 600). Sans signal. */
    void setDelay(int seconds);
    /**
     * Affiche le bilan. planned faux : `status` explique pourquoi (Non, pas d’installation).
     * text est le texte affiché, sur lequel les fenêtres du diagnostic sont repérées.
     */
    void setPlan(const QString &text, const holo::Result &result, bool planned, const QString &status);
    /** Cerveau (éteint par défaut) : case cochée sans signal, et phrase de conseil (masquée si éteint). */
    void setCerveauState(bool on, const QString &line);
    /** Journal local du Cerveau (hors Git), éteint par défaut. Sans signal. */
    void setJournalState(bool on);

Q_SIGNALS:
    void modeChanged(bool on);
    /** Cerveau activé ou désactivé par l’utilisateur. */
    void cerveauChanged(bool on);
    /** Journal local activé ou désactivé. */
    void journalChanged(bool on);
    void contextChanged(const QString &context);
    /** action : bloquer, forcer, ou vide pour retirer la décision de cette fenêtre. */
    void decide(const QString &action, const QString &text, const QString &id);
    /** La page HOLO s’affiche : la fenêtre recharge le catalogue et le plan. */
    void activated();
    /** Ouvre la fenêtre des packs de l’Atlas (vérification et installation, avec accord). */
    void installRequested();
    /** Délai de réapparition choisi, en secondes. */
    void delayChanged(int seconds);

protected:
    void showEvent(QShowEvent *event) override;

private:
    void rebuildDiagnosis();
    QPushButton *yes = nullptr, *no = nullptr, *diagnosis = nullptr, *install = nullptr;
    QSpinBox *delay = nullptr;
    QComboBox *contextBox = nullptr;
    QLabel *summary = nullptr, *cerveauLine = nullptr;
    QCheckBox *cerveauBox = nullptr, *journalBox = nullptr;
    QDialog *dialog = nullptr;
    QVBoxLayout *diagnosisLayout = nullptr;
    QString text, status;
    holo::Result result;
    bool planned = false;
};

}  // namespace lectura
