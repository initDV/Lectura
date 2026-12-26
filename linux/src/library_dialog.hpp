#pragma once

// Bibliothèque des projets : liste, recherche, tri, duplication (avec l’audio), renommage.
// Les règles (recherche, tri, noms) sont dans library_core ; ce fichier fait l’accès au disque et l’interface.

#include <QDialog>
#include <QString>
#include <QVector>

class QComboBox;
class QLabel;
class QLineEdit;
class QListWidget;
class QPushButton;

namespace lectura {

// Dossier des projets : réglage « library/folder », sinon ~/Lectura/Projets.
QString projectsFolder();
// Même dossier, créé si besoin.
QString ensureProjectsFolder();

// Copie le projet `path` dans le même dossier avec un nouveau titre (« {titre} (copie) ») et un nouvel identifiant.
// L’audio gardé à côté (audio.fichierLocal) est copié aussi ; si ce fichier manque, la copie est refusée.
// Rien n’est écrasé ; en cas d’échec, la copie audio partielle est retirée.
// Renvoie le chemin du nouveau projet ; lève std::runtime_error si la copie est impossible.
QString duplicateProject(const QString &path);

// Change le titre du projet (le nom de fichier reste inchangé : aucun fichier de l’utilisateur n’est déplacé).
void renameProject(const QString &path, const QString &newTitle);

// Supprime le projet et sa copie audio voisine (comme Android : projet et audio effacés ensemble). Lève std::runtime_error si impossible.
void deleteProject(const QString &path);

// Garde une copie de l’audio importé à côté du projet. Renvoie le nom du fichier voisin (à stocker dans le projet).
// Un fichier voisin déjà présent et de même taille est réutilisé ; un autre n’est jamais écrasé.
QString storeAudioSidecar(const QString &projectPath, const QString &audioPath, const QString &currentName);

class LibraryDialog final : public QDialog {
public:
    // `openPath` : projet ouvert dans la fenêtre. Il ne peut pas être renommé d’ici (la fenêtre garderait l’ancien titre).
    explicit LibraryDialog(QWidget *parent = nullptr, const QString &openPath = {});
    // Projet choisi (« Ouvrir » ou double-clic) ; vide si aucun.
    QString chosenPath() const { return chosen_; }

private:
    void reload(const QString &selectPath = {});
    void showRows(const QString &selectPath = {});
    QString currentPath() const;

    QLineEdit *search_ = nullptr;
    QComboBox *order_ = nullptr;
    QListWidget *rows_ = nullptr;
    QLabel *folder_ = nullptr;
    QLabel *status_ = nullptr;
    QPushButton *more_ = nullptr;
    QVector<QString> paths_, titles_, modified_;
    QVector<int> characters_;
    int limit_ = 30;  // pages de 30 projets, comme Android (« Afficher plus de projets »)
    QString chosen_, openPath_;
};

}  // namespace lectura
