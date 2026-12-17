#pragma once

// « À propos » : description, confidentialité, licences, mise à jour à la demande et journal d’erreurs, comme l’écran Android (D30).

#include <QDialog>

class QLabel;
class QPlainTextEdit;
class QProgressBar;
class QPushButton;

namespace lectura {
namespace journal {
class Journal;
}
class Updater;

class AboutDialog : public QDialog {
    Q_OBJECT
public:
    /** updater peut être nul : la section « Mise à jour » est alors masquée (tests). */
    AboutDialog(journal::Journal *errors, Updater *updater, QWidget *parent);
    QPlainTextEdit *journalView() const { return view; }
    // Relit le journal (après une nouvelle erreur).
    void refresh();
    /** Lance la recherche (seul appel réseau de la mise à jour, toujours sur demande). */
    void startCheck();

Q_SIGNALS:
    // « Revoir le tutoriel » : la fenêtre rouvre le didacticiel.
    void tutorialRequested();

private:
    void onChecked(bool newer, const QString &message);
    void onProgress(qint64 received, qint64 total);
    void onFinished(bool ok, const QString &message);

    journal::Journal *errors;
    Updater *updater = nullptr;
    QPlainTextEdit *view = nullptr;
    QLabel *updateStatus = nullptr;
    QProgressBar *updateBar = nullptr;
    QPushButton *checkButton = nullptr, *installButton = nullptr, *laterButton = nullptr, *restartButton = nullptr;
};

}  // namespace lectura
