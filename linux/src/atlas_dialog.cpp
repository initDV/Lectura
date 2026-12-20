#include "atlas_dialog.hpp"

#include <QDebug>
#include <QDir>
#include <QFile>
#include <QScrollArea>
#include <QTimer>
#include <QFileInfo>
#include <QFrame>
#include <QHBoxLayout>
#include <QLabel>
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QNetworkRequest>
#include <QPushButton>
#include <QStandardPaths>
#include <QVBoxLayout>

#include <memory>

namespace lectura {
namespace {
constexpr qint64 kIndexLimit = 256 * 1024;

void followRedirects(QNetworkRequest &request) {
    request.setAttribute(QNetworkRequest::RedirectPolicyAttribute, QNetworkRequest::NoLessSafeRedirectPolicy);
    // HTTP/1.1 : sur HTTP/2, les flux de GitHub se coupent (« Connection closed ») pendant les gros ZIP.
    request.setAttribute(QNetworkRequest::Http2AllowedAttribute, false);
    request.setHeader(QNetworkRequest::UserAgentHeader, QStringLiteral("Lectura"));
}
}

QString atlasRoot() {
    return QDir(QStandardPaths::writableLocation(QStandardPaths::AppDataLocation)).filePath(QStringLiteral("atlas"));
}

AtlasDialog::AtlasDialog(const QString &rootDir, QWidget *parent) : QDialog(parent), root(rootDir) {
    setWindowTitle(QStringLiteral("Atlas des dessins"));
    setMinimumSize(640, 480);
    auto *layout = new QVBoxLayout(this);
    auto *intro = new QLabel(QStringLiteral("Les dessins de l’Atlas se téléchargent à la demande. Rien n’est téléchargé "
        "sans ton accord, et Lectura reste utilisable hors ligne."));
    intro->setWordWrap(true);
    layout->addWidget(intro);
    installed = new QLabel; installed->setObjectName("atlasInstalled"); installed->setWordWrap(true);
    layout->addWidget(installed);
    checkButton = new QPushButton(QStringLiteral("Vérifier les mises à jour"));
    checkButton->setObjectName("atlasCheck");
    layout->addWidget(checkButton);
    // Les propositions défilent dans une zone à part : chaque ligne garde sa hauteur, rien n’est écrasé.
    auto *scroll = new QScrollArea;
    scroll->setWidgetResizable(true);
    scroll->setFrameShape(QFrame::NoFrame);
    proposalBox = new QFrame; proposalBox->setObjectName("atlasProposals");
    auto *proposals = new QVBoxLayout(proposalBox);
    proposals->setAlignment(Qt::AlignTop);
    scroll->setWidget(proposalBox);
    layout->addWidget(scroll, 1);
    status = new QLabel; status->setObjectName("atlasStatus"); status->setWordWrap(true);
    layout->addWidget(status);
    auto *closeButton = new QPushButton(QStringLiteral("Fermer"));
    connect(closeButton, &QPushButton::clicked, this, &QDialog::accept);
    layout->addWidget(closeButton);
    connect(checkButton, &QPushButton::clicked, this, [this] { check(); });
    refreshInstalled();
    say(QStringLiteral("Clique sur « Vérifier les mises à jour » pour lire la liste publiée."));
}

int AtlasDialog::proposals() const {
    int count = 0;
    for (const bool open : pending) count += open ? 1 : 0;
    return count;
}

void AtlasDialog::refreshInstalled() {
    QStringList lines;
    for (const auto &domain : QDir(root).entryList(QDir::Dirs | QDir::NoDotAndDotDot, QDir::Name)) {
        const auto version = installedAtlasVersion(root, domain);
        if (!version.isEmpty()) lines << domain + QStringLiteral(" ") + version;
    }
    installed->setText(lines.isEmpty()
        ? QStringLiteral("Aucun dessin de l’Atlas installé.")
        : QStringLiteral("Installé : ") + lines.join(QStringLiteral(", ")));
}

void AtlasDialog::say(const QString &text, bool error) {
    status->setText(text);
    status->setStyleSheet(error ? QStringLiteral("color:#c0392b;") : QString());
}

void AtlasDialog::check() {
    if (busy) return;
    if (!network) network = new QNetworkAccessManager(this);
    QNetworkRequest request{QUrl(atlasIndexUrl())};
    followRedirects(request);
    checkButton->setEnabled(false);
    say(QStringLiteral("Vérification en cours…"));
    auto *reply = network->get(request);
    connect(reply, &QNetworkReply::finished, this, [this, reply] {
        reply->deleteLater();
        checkButton->setEnabled(true);
        if (reply->error() != QNetworkReply::NoError) {
            say(QStringLiteral("Vérification impossible pour le moment. Réessaie plus tard."), true);
            return;
        }
        const auto bytes = reply->readAll();
        if (bytes.size() > kIndexLimit) { say(QStringLiteral("Index de l’Atlas trop grand : refusé."), true); return; }
        showIndex(bytes);
    });
}

void AtlasDialog::showIndex(const QByteArray &bytes) {
    qDeleteAll(rows);
    rows.clear(); pending.clear(); packs.clear();
    QString error;
    if (!parseAtlasPacks(bytes, &packs, &error)) {
        say(error, true);
        return;
    }
    indexBytes = bytes;
    for (int i = 0; i < packs.size(); ++i) {
        const auto &pack = packs.at(i);
        const auto have = installedAtlasVersion(root, pack.domainId);
        const bool wanted = have.isEmpty() || compareAtlasVersions(pack.version, have) > 0;
        if (!wanted) { rows.append(nullptr); pending.append(false); continue; }
        auto *row = new QFrame; row->setObjectName("atlasRow");
        auto *line = new QHBoxLayout(row);
        const QString change = have.isEmpty()
            ? QStringLiteral("disponible (non installé)")
            : QStringLiteral("mise à jour : %1 → %2").arg(have, pack.version);
        // Le titre passe à la ligne au lieu d’être coupé.
        auto *text = new QLabel(QStringLiteral("%1 · %2 · %3 dessins · %4 Mo")
            .arg(pack.title, change).arg(pack.count).arg(QString::number(pack.size / 1048576.0, 'f', 1)));
        text->setWordWrap(true);
        line->addWidget(text, 1);
        auto *installButton = new QPushButton(QStringLiteral("Installer")); installButton->setObjectName("atlasInstall");
        auto *laterButton = new QPushButton(QStringLiteral("Plus tard")); laterButton->setObjectName("atlasLater");
        line->addWidget(installButton);
        line->addWidget(laterButton);
        proposalBox->layout()->addWidget(row);
        rows.append(row);
        pending.append(true);
        connect(installButton, &QPushButton::clicked, this, [this, i] { install(i); });
        connect(laterButton, &QPushButton::clicked, this, [this, i] {
            pending[i] = false;
            rows[i]->hide();
            say(QStringLiteral("Proposition reportée. Elle reviendra à la prochaine vérification."));
        });
    }
    if (proposals() == 0) say(QStringLiteral("L’Atlas est à jour."));
    else say(QStringLiteral("%1 proposition(s). Rien n’est installé sans « Installer ».").arg(proposals()));
}

void AtlasDialog::install(int index) {
    if (busy) { say(QStringLiteral("Un téléchargement est déjà en cours."), true); return; }
    const auto pack = packs.at(index);
    const auto dir = atlasDomainDir(root, pack.domainId);
    QDir().mkpath(dir);
    const auto part = QDir(dir).filePath(pack.version + QStringLiteral(".zip.part"));
    qint64 have = QFileInfo(part).size();
    if (have > pack.size) { QFile::remove(part); have = 0; }
    if (!network) network = new QNetworkAccessManager(this);
    busy = true;
    checkButton->setEnabled(false);
    say(QStringLiteral("Téléchargement de %1 %2…").arg(pack.title, pack.version));
    QNetworkRequest request{QUrl(pack.url)};
    followRedirects(request);
    if (have > 0 && have < pack.size) request.setRawHeader("Range", QStringLiteral("bytes=%1-").arg(have).toLatin1());
    auto *reply = network->get(request);
    auto *file = new QFile(part, reply);
    auto failed = std::make_shared<bool>(false);
    auto complete = std::make_shared<bool>(false);
    auto decided = std::make_shared<bool>(false);
    // GitHub Releases répond 302 vers le stockage du ZIP : Qt suit la redirection, mais le 302 peut être
    // annoncé en premier. Seule la réponse finale décide ; une redirection n’est pas un refus.
    const auto decide = [=, this] {
        if (*decided) return;
        const int code = reply->attribute(QNetworkRequest::HttpStatusCodeAttribute).toInt();
        if (code >= 300 && code < 400) return;
        *decided = true;
        const auto action = resumeAction(code, have, pack.size, QString::fromLatin1(reply->rawHeader("Content-Range")));
        if (action == ResumeAction::Fail) {
            qWarning().noquote() << "Atlas : réponse refusée pour" << pack.slug << "HTTP" << code << "reprise depuis" << have
                                 << "Content-Range" << QString::fromLatin1(reply->rawHeader("Content-Range"));
            // Pas d’abort() ici : Qt a déjà signalé l’erreur HTTP (4xx) et un second error() provoque
            // « must only be called once ». Le corps (court pour un refus) est lu et jeté ; finished décide.
            *failed = true; return;
        }
        if (action == ResumeAction::Complete) { *complete = true; return; }
        if (action == ResumeAction::Replace) file->open(QIODevice::WriteOnly | QIODevice::Truncate);
        else if (action == ResumeAction::Append) file->open(QIODevice::WriteOnly | QIODevice::Append);
    };
    connect(reply, &QNetworkReply::metaDataChanged, this, decide);
    connect(reply, &QNetworkReply::readyRead, this, [=, this] {
        decide();
        const auto data = reply->readAll();
        if (file->isOpen()) file->write(data);
    });
    connect(reply, &QNetworkReply::finished, this, [=, this] {
        if (file->isOpen()) file->close();
        reply->deleteLater();
        busy = false;
        checkButton->setEnabled(true);
        if (*failed) {
            QFile::remove(part);
            // Reprise refusée : une seule nouvelle tentative, depuis zéro (sans plage).
            if (have > 0) { QTimer::singleShot(0, this, [this, index] { install(index); }); return; }
            say(QStringLiteral("Téléchargement refusé par le serveur : relance depuis « Installer »."), true);
            return;
        }
        if (reply->error() != QNetworkReply::NoError && !*complete) {
            qWarning().noquote() << "Atlas : téléchargement de" << pack.slug << "interrompu :" << reply->errorString() << "reçus" << file->size();
            say(QStringLiteral("Téléchargement interrompu. « Installer » reprendra là où il s’est arrêté."), true);
            return;
        }
        QString error;
        // L’index est enregistré avant le pack : un échec d’écriture n’installe rien.
        if (!saveAtlasIndex(root, indexBytes)) { say(QStringLiteral("Index de l’Atlas non enregistré : rien n’est installé."), true); return; }
        if (!installAtlasPack(root, pack, part, &error)) { say(error, true); return; }
        pending[index] = false;
        rows[index]->hide();
        refreshInstalled();
        say(QStringLiteral("%1 %2 installé.").arg(pack.title, pack.version));
    });
}
}
