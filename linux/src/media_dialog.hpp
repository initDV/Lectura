#pragma once

#include <QDialog>
#include <QStringList>

class QComboBox;
class QLabel;
class QListWidget;
class QPushButton;

namespace lectura {
/** Exports sauvegardés par Lectura (vidéos et MP3), mémorisés localement dans les réglages. Rien n’est envoyé. */
void rememberExport(const QString &path);
/** Retire l’export de la médiathèque ; le fichier reste sur le disque. */
void forgetExport(const QString &path);
/** Exports encore présents, les plus récents d’abord. */
QStringList rememberedExports();

/** Médiathèque des exports, comme « Mes vidéos » sur Android : filtre, lecture, renommage, retrait de la liste. */
class MediaDialog final : public QDialog {
public:
    explicit MediaDialog(QWidget *parent = nullptr);
    int rowCount() const;
    QString pathAt(int row) const;
    /** Index du filtre : 0 tous, 1 vidéo, 2 audio. */
    void setFilter(int index);
    /** Renomme le fichier de la ligne (sans écraser un autre export). Vrai si le nom final est en place. */
    bool renameRow(int row, const QString &title);
    /** Retire la ligne de la médiathèque, sans supprimer le fichier. */
    void forgetRow(int row);

private:
    void reload();
    void updateButtons();
    void play();
    void rename();
    void forget();

    QComboBox *filter = nullptr;
    QListWidget *list = nullptr;
    QLabel *status = nullptr;
    QPushButton *playButton = nullptr, *renameButton = nullptr, *forgetButton = nullptr;
};
}
