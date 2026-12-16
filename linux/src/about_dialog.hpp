#pragma once

// « À propos » : description, confidentialité, licences et journal d’erreurs, comme l’écran Android (D30).

#include <QDialog>

class QPlainTextEdit;

namespace lectura {
namespace journal {
class Journal;
}

class AboutDialog : public QDialog {
    Q_OBJECT
public:
    AboutDialog(journal::Journal *errors, QWidget *parent);
    QPlainTextEdit *journalView() const { return view; }
    // Relit le journal (après une nouvelle erreur).
    void refresh();

Q_SIGNALS:
    // « Revoir le tutoriel » : la fenêtre rouvre le didacticiel.
    void tutorialRequested();

private:
    journal::Journal *errors;
    QPlainTextEdit *view = nullptr;
};

}  // namespace lectura
