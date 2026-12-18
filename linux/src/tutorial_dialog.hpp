#pragma once

// Didacticiel en trois étapes, comme Android (tuto.1 à tuto.3, D31). Il ne bloque pas : la fenêtre reste utilisable.

#include <QDialog>

class QLabel;
class QPushButton;

namespace lectura {

// Réglage QSettings : vrai quand le didacticiel a été fermé (« Passer », « Commencer » ou fermeture).
inline constexpr const char *kTutorialSeenKey = "tutoriel/vu";

class TutorialDialog : public QDialog {
    Q_OBJECT
public:
    explicit TutorialDialog(QWidget *parent = nullptr);
    int step() const { return current; }
    static QString title(int n);
    static QString body(int n);

private:
    void showStep(int n);

    int current = 1;
    QLabel *heading = nullptr;
    QLabel *text = nullptr;
    QLabel *dots = nullptr;
    QPushButton *skip = nullptr;
    QPushButton *next = nullptr;
};

}  // namespace lectura
