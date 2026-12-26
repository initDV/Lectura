#include "library_dialog.hpp"

#include "library_core.hpp"
#include "model.hpp"

#include <QComboBox>
#include <QDateTime>
#include <QDir>
#include <QFile>
#include <QFileDialog>
#include <QFileInfo>
#include <QHBoxLayout>
#include <QInputDialog>
#include <QJsonObject>
#include <QLocale>
#include <QLabel>
#include <QLineEdit>
#include <QListWidget>
#include <QMessageBox>
#include <QPushButton>
#include <QSettings>
#include <QUuid>
#include <QVBoxLayout>

#include <algorithm>
#include <stdexcept>
#include <string>
#include <vector>

namespace lectura {
namespace {

QString qt(const std::string &s) { return QString::fromUtf8(s.data(), static_cast<qsizetype>(s.size())); }
std::string utf8(const QString &s) { return s.toUtf8().toStdString(); }
QString nowIso() { return QDateTime::currentDateTimeUtc().toString(Qt::ISODateWithMs); }

// Tous les noms de fichiers du dossier : un nouveau fichier ne doit jamais en écraser un.
std::vector<std::string> takenNames(const QString &folder) {
    std::vector<std::string> out;
    for (const auto &name : QDir(folder).entryList(QDir::Files)) out.push_back(utf8(name));
    return out;
}

QString extensionOf(const QString &file) {
    const auto suffix = QFileInfo(file).suffix();
    return suffix.isEmpty() ? QString() : "." + suffix;
}

}  // namespace

QString projectsFolder() {
    const auto configured = QSettings().value("library/folder").toString();
    return qt(library::projectsFolder(utf8(configured), utf8(QDir::homePath())));
}

QString ensureProjectsFolder() {
    const auto folder = projectsFolder();
    QDir().mkpath(folder);
    return folder;
}

void deleteProject(const QString &path) {
    const auto data = openProject(path);
    const auto folder = QFileInfo(path).absolutePath();
    const auto kept = data.value("audio").toObject().value("fichierLocal").toString();
    if (!QFile::remove(path))
        throw std::runtime_error(QStringLiteral("Suppression impossible : « %1 ».").arg(QFileInfo(path).fileName()).toUtf8().toStdString());
    if (!kept.isEmpty()) QFile::remove(folder + "/" + kept);
}

namespace {
// Date d’affichage comme Android (« dd MMM yyyy », français) ; texte brut si la date n’est pas lisible.
QString dateLabel(const QString &iso) {
    const auto when = QDateTime::fromString(iso, Qt::ISODateWithMs);
    if (!when.isValid()) return iso;
    return QLocale(QLocale::French).toString(when.toLocalTime().date(), QStringLiteral("dd MMM yyyy"));
}
}  // namespace

QString duplicateProject(const QString &path) {
    auto data = openProject(path);
    const QString folder = QFileInfo(path).absolutePath();
    const auto title = library::copyTitle("{titre} (copie)", utf8(data.value("titre").toString()));

    data["id"] = QUuid::createUuid().toString(QUuid::WithoutBraces);
    data["titre"] = qt(title);
    data["creeLe"] = nowIso();
    data["modifieLe"] = data.value("creeLe").toString();

    auto audio = data.value("audio").toObject();
    const QString kept = audio.value("fichierLocal").toString();
    QString copiedAudio;
    if (!kept.isEmpty() && audio.value("source").toString() == "fichier") {
        const QString original = folder + "/" + kept;
        if (!QFileInfo(original).isFile()) throw std::runtime_error("Audio manquant : réassocie le fichier au projet source avant de le dupliquer.");
        copiedAudio = qt(library::uniqueName(library::fileStem(title, "Lectura") + ".audio" + utf8(extensionOf(kept)),
                                             takenNames(folder)));
        if (!QFile::copy(original, folder + "/" + copiedAudio)) throw std::runtime_error("Copie de l’audio impossible.");
        audio["fichierLocal"] = copiedAudio;
        data["audio"] = audio;
    }

    const QString target = folder + "/" + qt(library::uniqueName(library::fileStem(title, "Lectura") + ".lectura",
                                                                  takenNames(folder)));
    try {
        saveProject(target, data);
    } catch (...) {
        // La copie audio vient d’être créée ici : on la retire pour ne pas laisser de reste.
        if (!copiedAudio.isEmpty()) QFile::remove(folder + "/" + copiedAudio);
        throw;
    }
    return target;
}

void renameProject(const QString &path, const QString &newTitle) {
    const auto cleaned = library::cleanTitle(utf8(newTitle));
    if (cleaned.empty()) throw std::runtime_error("Le titre ne peut pas être vide.");
    auto data = openProject(path);
    data["titre"] = qt(cleaned);
    data["modifieLe"] = nowIso();
    saveProject(path, data);
}

QString storeAudioSidecar(const QString &projectPath, const QString &audioPath, const QString &currentName) {
    const QFileInfo project(projectPath), audio(audioPath);
    const QString folder = project.absolutePath();
    if (!audio.isFile()) return currentName;
    // Copie déjà là et de même taille : on la garde telle quelle.
    if (!currentName.isEmpty() && QFileInfo(folder + "/" + currentName).isFile() &&
        QFileInfo(folder + "/" + currentName).size() == audio.size()) {
        return currentName;
    }
    const auto name = qt(library::uniqueName(library::fileStem(utf8(project.completeBaseName()), "Lectura") + ".audio" +
                                                 utf8(extensionOf(audio.fileName())),
                                             takenNames(folder)));
    if (!QFile::copy(audio.absoluteFilePath(), folder + "/" + name)) {
        throw std::runtime_error("Copie de l’audio à côté du projet impossible.");
    }
    return name;
}

LibraryDialog::LibraryDialog(QWidget *parent, const QString &openPath) : QDialog(parent), openPath_(openPath) {
    setWindowTitle("Bibliothèque des projets");
    setObjectName("library");
    resize(560, 460);
    auto *root = new QVBoxLayout(this);

    search_ = new QLineEdit;
    search_->setPlaceholderText("Rechercher par titre");
    search_->setClearButtonEnabled(true);
    search_->setObjectName("librarySearch");
    search_->setAccessibleName("Rechercher un projet");
    root->addWidget(search_);

    auto *top = new QHBoxLayout;
    order_ = new QComboBox;
    order_->addItems({"Plus récents", "Plus anciens", "Titre (A–Z)"});
    order_->setObjectName("libraryOrder");
    order_->setAccessibleName("Tri des projets");
    top->addWidget(order_, 1);
    auto *chooseFolder = new QPushButton("Changer le dossier…");
    top->addWidget(chooseFolder);
    root->addLayout(top);

    folder_ = new QLabel;
    folder_->setWordWrap(true);
    root->addWidget(folder_);
    auto *storage = new QLabel("Un projet importé garde une copie de son audio à côté de lui : la duplication la copie aussi, "
                               "et cela prend de la place sur le disque.");
    storage->setWordWrap(true);
    storage->setObjectName("libraryStorageNote");
    root->addWidget(storage);

    rows_ = new QListWidget;
    rows_->setObjectName("libraryRows");
    rows_->setAccessibleName("Projets");
    root->addWidget(rows_, 1);
    more_ = new QPushButton("Afficher plus de projets");
    more_->setObjectName("libraryMore");
    more_->setVisible(false);
    root->addWidget(more_);
    status_ = new QLabel;
    status_->setObjectName("libraryStatus");
    status_->setWordWrap(true);
    root->addWidget(status_);

    auto *buttons = new QHBoxLayout;
    auto *open = new QPushButton("Ouvrir");
    auto *copy = new QPushButton("Dupliquer");
    auto *rename = new QPushButton("Renommer…");
    auto *remove = new QPushButton("Supprimer…");
    auto *close = new QPushButton("Fermer");
    buttons->addWidget(open);
    buttons->addWidget(copy);
    buttons->addWidget(rename);
    buttons->addWidget(remove);
    buttons->addStretch(1);
    buttons->addWidget(close);
    root->addLayout(buttons);

    connect(search_, &QLineEdit::textChanged, this, [this] { limit_ = 30; showRows(); });
    connect(order_, &QComboBox::currentIndexChanged, this, [this] { limit_ = 30; showRows(); });
    connect(rows_, &QListWidget::itemDoubleClicked, this, [this] {
        chosen_ = currentPath();
        if (!chosen_.isEmpty()) accept();
    });
    connect(open, &QPushButton::clicked, this, [this] {
        chosen_ = currentPath();
        if (chosen_.isEmpty()) {
            QMessageBox::information(this, "Bibliothèque", "Choisis un projet dans la liste.");
            return;
        }
        accept();
    });
    connect(copy, &QPushButton::clicked, this, [this] {
        const auto path = currentPath();
        if (path.isEmpty()) return;
        try {
            const auto made = duplicateProject(path);
            reload(made);
            status_->setText("Copie enregistrée : « " + openProject(made).value("titre").toString() + " ».");
        } catch (const std::exception &e) {
            QMessageBox::warning(this, "Bibliothèque", QString::fromUtf8(e.what()));
        }
    });
    connect(remove, &QPushButton::clicked, this, [this] {
        const auto path = currentPath();
        if (path.isEmpty()) return;
        const int row = paths_.indexOf(path);
        const auto title = row >= 0 && !titles_[row].isEmpty() ? titles_[row] : QString("Sans titre");
        if (QMessageBox::question(this, "Bibliothèque", "Supprimer définitivement « " + title + " » ?",
                                  QMessageBox::Yes | QMessageBox::No, QMessageBox::No) != QMessageBox::Yes) return;
        try {
            deleteProject(path);
            status_->clear();
            reload();
        } catch (const std::exception &e) {
            QMessageBox::warning(this, "Bibliothèque", QString::fromUtf8(e.what()));
        }
    });
    connect(more_, &QPushButton::clicked, this, [this] { limit_ += 30; showRows(); });
    connect(rename, &QPushButton::clicked, this, [this] {
        const auto path = currentPath();
        if (path.isEmpty()) return;
        if (path == openPath_) {
            QMessageBox::information(this, "Bibliothèque", "Ce projet est ouvert. Renomme-le dans le champ Titre, puis enregistre.");
            return;
        }
        const int row = paths_.indexOf(path);
        bool ok = false;
        const auto title = QInputDialog::getText(this, "Renommer le projet", "Nouveau titre", QLineEdit::Normal,
                                                 row >= 0 ? titles_[row] : QString(), &ok);
        if (!ok) return;
        try {
            renameProject(path, title);
            reload(path);
        } catch (const std::exception &e) {
            QMessageBox::warning(this, "Bibliothèque", QString::fromUtf8(e.what()));
        }
    });
    connect(chooseFolder, &QPushButton::clicked, this, [this] {
        const auto dir = QFileDialog::getExistingDirectory(this, "Dossier des projets", projectsFolder());
        if (dir.isEmpty()) return;
        QSettings().setValue("library/folder", dir);
        reload();
    });
    connect(close, &QPushButton::clicked, this, [this] { reject(); });

    reload();
}

void LibraryDialog::reload(const QString &selectPath) {
    const auto folder = ensureProjectsFolder();
    folder_->setText("Dossier : " + folder);
    paths_.clear();
    titles_.clear();
    modified_.clear();
    characters_.clear();
    for (const auto &name : QDir(folder).entryList({"*.lectura"}, QDir::Files, QDir::Name)) {
        const auto path = folder + "/" + name;
        try {
            const auto data = openProject(path);
            paths_.push_back(path);
            titles_.push_back(data.value("titre").toString());
            modified_.push_back(data.value("modifieLe").toString());
            characters_.push_back(int(data.value("texte").toString().size()));
        } catch (const std::exception &) {
            // Fichier illisible : il est ignoré et n’est pas modifié.
        }
    }
    showRows(selectPath);
}

void LibraryDialog::showRows(const QString &selectPath) {
    std::vector<library::Entry> entries;
    for (int i = 0; i < paths_.size(); ++i) entries.push_back({utf8(titles_[i]), utf8(modified_[i])});
    const auto order = order_->currentIndex() == 1 ? library::Order::Oldest
                       : order_->currentIndex() == 2 ? library::Order::Title
                                                     : library::Order::Recent;
    const auto shown = library::arrange(entries, utf8(search_->text()), order, "Sans titre");

    rows_->clear();
    const auto visible = std::min<qsizetype>(limit_, qsizetype(shown.size()));
    for (qsizetype n = 0; n < visible; ++n) {
        const auto index = shown[n];
        const QString title = titles_[int(index)].isEmpty() ? QString("Sans titre") : titles_[int(index)];
        rows_->addItem(title + "\n" + dateLabel(modified_[int(index)]) + " · " + QString::number(characters_[int(index)]) + " caractères");
        auto *row = rows_->item(rows_->count() - 1);
        row->setData(Qt::UserRole, paths_[int(index)]);
        if (paths_[int(index)] == selectPath) rows_->setCurrentItem(row);
    }
    more_->setVisible(qsizetype(shown.size()) > limit_);
    if (rows_->count() == 0) {
        // Textes Android : « Aucun projet pour l’instant » ou « Aucun projet ne correspond à cette recherche ».
        rows_->addItem(paths_.isEmpty() ? QString("Aucun projet pour l’instant. Commence par « Nouveau projet » ou par l’exemple.")
                                        : QString("Aucun projet ne correspond à cette recherche."));
        rows_->item(0)->setFlags(Qt::NoItemFlags);
    }
}

QString LibraryDialog::currentPath() const {
    const auto *row = rows_->currentItem();
    return row ? row->data(Qt::UserRole).toString() : QString();
}

}  // namespace lectura
