#include "media_dialog.hpp"
#include "library_core.hpp"

#include <QComboBox>
#include <QDesktopServices>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QHBoxLayout>
#include <QInputDialog>
#include <QLabel>
#include <QLineEdit>
#include <QListWidget>
#include <QPushButton>
#include <QSettings>
#include <QUrl>
#include <QVBoxLayout>

#include <vector>

namespace lectura {
namespace {
constexpr char kKey[] = "exports/recent";
constexpr int kMaxRemembered = 200;
}

void rememberExport(const QString &path) {
    const auto absolute = QFileInfo(path).absoluteFilePath();
    auto list = QSettings().value(kKey).toStringList();
    list.removeAll(absolute);
    list.prepend(absolute);
    while (list.size() > kMaxRemembered) list.removeLast();
    QSettings().setValue(kKey, list);
}

void forgetExport(const QString &path) {
    auto list = QSettings().value(kKey).toStringList();
    list.removeAll(QFileInfo(path).absoluteFilePath());
    QSettings().setValue(kKey, list);
}

QStringList rememberedExports() {
    QStringList out;
    for (const auto &path : QSettings().value(kKey).toStringList()) {
        if (QFileInfo(path).isFile()) out << path;
    }
    return out;
}

MediaDialog::MediaDialog(QWidget *parent) : QDialog(parent) {
    setWindowTitle(QStringLiteral("Médiathèque des exports"));
    setMinimumSize(560, 420);
    auto *layout = new QVBoxLayout(this);
    auto *top = new QHBoxLayout;
    top->addWidget(new QLabel(QStringLiteral("Type de média")));
    filter = new QComboBox;
    filter->setObjectName("mediaFilter"); filter->setAccessibleName("Type de média");
    filter->addItem(QStringLiteral("Tous"), 0);
    filter->addItem(QStringLiteral("Vidéo"), 1);
    filter->addItem(QStringLiteral("Audio"), 2);
    top->addWidget(filter); top->addStretch();
    layout->addLayout(top);
    list = new QListWidget;
    list->setObjectName("mediaList"); list->setAccessibleName("Exports");
    layout->addWidget(list, 1);
    status = new QLabel; status->setObjectName("mediaStatus"); status->setWordWrap(true);
    layout->addWidget(status);
    auto *actions = new QHBoxLayout;
    playButton = new QPushButton(QStringLiteral("Lire")); playButton->setObjectName("mediaPlay");
    renameButton = new QPushButton(QStringLiteral("Renommer…")); renameButton->setObjectName("mediaRename");
    forgetButton = new QPushButton(QStringLiteral("Retirer de la liste")); forgetButton->setObjectName("mediaForget");
    auto *close = new QPushButton(QStringLiteral("Fermer"));
    for (auto *button : {playButton, renameButton, forgetButton}) actions->addWidget(button);
    actions->addStretch(); actions->addWidget(close);
    layout->addLayout(actions);

    connect(filter, &QComboBox::currentIndexChanged, this, [this] { reload(); });
    connect(list, &QListWidget::currentRowChanged, this, [this] { updateButtons(); });
    connect(playButton, &QPushButton::clicked, this, [this] { play(); });
    connect(renameButton, &QPushButton::clicked, this, [this] { rename(); });
    connect(forgetButton, &QPushButton::clicked, this, [this] { forget(); });
    connect(close, &QPushButton::clicked, this, &QDialog::accept);
    reload();
}

int MediaDialog::rowCount() const { return list->count(); }

QString MediaDialog::pathAt(int row) const {
    auto *item = list->item(row);
    return item ? item->data(Qt::UserRole).toString() : QString();
}

void MediaDialog::setFilter(int index) { filter->setCurrentIndex(index); }

void MediaDialog::reload() {
    list->clear();
    const auto paths = rememberedExports();
    const int kind = filter->currentData().toInt();
    for (const auto &path : paths) {
        const auto type = library::mediaKind(QFileInfo(path).fileName().toStdString());
        if ((kind == 1 && type != library::MediaKind::Video) || (kind == 2 && type != library::MediaKind::Audio)) continue;
        auto *item = new QListWidgetItem(QFileInfo(path).fileName());
        item->setData(Qt::UserRole, path);
        item->setToolTip(path);
        list->addItem(item);
    }
    if (paths.isEmpty()) status->setText(QStringLiteral("Aucun export sauvegardé. Les vidéos et MP3 exportés depuis Lectura apparaissent ici."));
    else if (list->count() == 0) status->setText(QStringLiteral("Aucun export de ce type."));
    else status->clear();
    if (list->count() > 0) list->setCurrentRow(0);
    updateButtons();
}

void MediaDialog::updateButtons() {
    const bool any = list->currentRow() >= 0;
    playButton->setEnabled(any); renameButton->setEnabled(any); forgetButton->setEnabled(any);
}

void MediaDialog::play() {
    const auto path = pathAt(list->currentRow());
    if (!path.isEmpty()) QDesktopServices::openUrl(QUrl::fromLocalFile(path));
}

void MediaDialog::rename() {
    const int row = list->currentRow();
    if (row < 0) return;
    bool ok = false;
    const auto title = QInputDialog::getText(this, QStringLiteral("Renommer l’export"), QStringLiteral("Nom de l’export"),
        QLineEdit::Normal, QFileInfo(pathAt(row)).completeBaseName(), &ok);
    if (ok) renameRow(row, title);
}

bool MediaDialog::renameRow(int row, const QString &title) {
    const auto old = pathAt(row);
    if (old.isEmpty()) return false;
    const QFileInfo info(old);
    const QDir dir = info.dir();
    std::vector<std::string> taken;
    for (const auto &name : dir.entryList(QDir::Files)) {
        if (name != info.fileName()) taken.push_back(name.toStdString());
    }
    const auto name = QString::fromStdString(library::renamedFile(info.fileName().toStdString(), title.toStdString(), taken));
    if (name == info.fileName()) return true;
    const auto target = dir.filePath(name);
    if (QFile::exists(target) || !QFile::rename(old, target)) {
        status->setText(QStringLiteral("Impossible de renommer ce fichier. Rien n’a été modifié."));
        return false;
    }
    forgetExport(old);
    rememberExport(target);
    reload();
    status->setText(QStringLiteral("Export renommé : ") + name);
    return true;
}

void MediaDialog::forgetRow(int row) {
    const auto path = pathAt(row);
    if (path.isEmpty()) return;
    forgetExport(path);
    reload();
    status->setText(QStringLiteral("Export retiré de la médiathèque. Le fichier reste sur le disque."));
}

void MediaDialog::forget() { forgetRow(list->currentRow()); }
}
