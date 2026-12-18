#include "atlas.hpp"

#include <algorithm>
#include <QCryptographicHash>
#include <QDir>
#include <QFile>
#include <QHBoxLayout>
#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QLabel>
#include <QLineEdit>
#include <QListWidget>
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QNetworkRequest>
#include <QPushButton>
#include <QRegularExpression>
#include <QSettings>
#include <QStandardPaths>
#include <QTimer>
#include <QVBoxLayout>

namespace lectura {
namespace {

// Même site que le déploiement Pages (.github/workflows/deploy.yml).
const QString atlasBase = QStringLiteral("https://initdv.github.io/Lectura/src/modules/atlas/");
const int atlasParallel = 6;
const int atlasFormat = 1; // FORMAT_ATLAS dans src/modules/atlas/format.js

bool isHex(const QString &text, int length) {
    if (text.size() != length) return false;
    for (const QChar c : text) if (!((c >= QLatin1Char('0') && c <= QLatin1Char('9')) || (c >= QLatin1Char('a') && c <= QLatin1Char('f')))) return false;
    return true;
}

// Nom de fichier publié par le build : « <type>-<16 premiers caractères du SHA-256>.json ».
bool plainFile(const QString &file, const QString &type) {
    return file.startsWith(type + QLatin1Char('-')) && file.endsWith(QStringLiteral(".json")) && !file.contains(QLatin1Char('/')) &&
           isHex(file.mid(type.size() + 1, 16), 16) && file.size() == type.size() + 1 + 16 + 5;
}

QString stringField(const QJsonObject &object, const char *key) { return object.value(QLatin1String(key)).toString(); }

}

QString atlasNormalize(const QString &text) {
    const QString decomposed = text.toLower().normalized(QString::NormalizationForm_D);
    QString out;
    bool gap = false;
    for (const QChar c : decomposed) {
        if (c.isMark()) continue;
        if (c == QChar(u'\u0153')) { // œ, comme le remplacement « oe » du build
            if (gap && !out.isEmpty()) out += QLatin1Char(' ');
            out += QStringLiteral("oe");
            gap = false;
        } else if (c.isLetterOrNumber()) {
            if (gap && !out.isEmpty()) out += QLatin1Char(' ');
            out += c;
            gap = false;
        } else {
            gap = true;
        }
    }
    return out;
}

QString atlasIndexName(const QByteArray &embarque) {
    static const QRegularExpression pattern(QStringLiteral("INDEX_ATLAS = '(index-[a-f0-9]{16}\\.json)'"));
    const auto match = pattern.match(QString::fromUtf8(embarque));
    return match.hasMatch() ? match.captured(1) : QString();
}

bool atlasVerify(const QByteArray &bytes, const QString &sha256Hex) {
    return QCryptographicHash::hash(bytes, QCryptographicHash::Sha256).toHex() == sha256Hex.toLatin1();
}

bool atlasParseIndex(const QByteArray &bytes, const QString &name, QVector<AtlasLot> *out, int *total, QString *error) {
    const auto fail = [error](const QString &message) { if (error) *error = message; return false; };
    // Le nom du manifeste porte l’empreinte de son contenu : une copie altérée est refusée.
    const QString expected = QStringLiteral("index-") + QString::fromLatin1(QCryptographicHash::hash(bytes, QCryptographicHash::Sha256).toHex().left(16)) + QStringLiteral(".json");
    if (name != expected) return fail(QStringLiteral("Atlas : manifeste altéré."));
    QJsonParseError parse;
    const auto document = QJsonDocument::fromJson(bytes, &parse);
    if (parse.error != QJsonParseError::NoError || !document.isObject()) return fail(QStringLiteral("Atlas : manifeste illisible."));
    const auto root = document.object();
    if (root.value(QStringLiteral("format")).toInt() != atlasFormat) return fail(QStringLiteral("Atlas : format non pris en charge."));
    const auto list = root.value(QStringLiteral("lots")).toArray();
    const int count = root.value(QStringLiteral("total")).toInt();
    if (list.isEmpty() || count <= 0) return fail(QStringLiteral("Atlas : manifeste vide."));
    QVector<AtlasLot> found;
    int sum = 0;
    for (const auto &value : list) {
        const auto lot = value.toObject();
        const auto repertoire = lot.value(QStringLiteral("repertoire")).toObject();
        AtlasLot entry;
        entry.file = stringField(repertoire, "fichier");
        entry.sha256 = stringField(repertoire, "sha256");
        entry.bytes = qint64(repertoire.value(QStringLiteral("octets")).toDouble());
        entry.count = lot.value(QStringLiteral("n")).toInt();
        if (entry.count <= 0 || entry.bytes <= 0 || !isHex(entry.sha256, 64) || !plainFile(entry.file, QStringLiteral("repertoire")) ||
            entry.file != QStringLiteral("repertoire-") + entry.sha256.left(16) + QStringLiteral(".json"))
            return fail(QStringLiteral("Atlas : référence de lot invalide."));
        sum += entry.count;
        found.append(entry);
    }
    if (sum != count) return fail(QStringLiteral("Atlas : nombre de fiches incohérent."));
    if (out) *out = found;
    if (total) *total = count;
    return true;
}

bool atlasParseDirectory(const QByteArray &bytes, int expected, QVector<AtlasEntry> *out, QString *error) {
    const auto fail = [error](const QString &message) { if (error) *error = message; return false; };
    QJsonParseError parse;
    const auto document = QJsonDocument::fromJson(bytes, &parse);
    if (parse.error != QJsonParseError::NoError || !document.isObject()) return fail(QStringLiteral("Atlas : lot illisible."));
    const auto fiches = document.object().value(QStringLiteral("fiches")).toArray();
    if (fiches.size() != expected) return fail(QStringLiteral("Atlas : lot incomplet."));
    QVector<AtlasEntry> found;
    found.reserve(fiches.size());
    for (const auto &value : fiches) {
        const auto fiche = value.toObject();
        AtlasEntry entry;
        entry.id = stringField(fiche, "id");
        entry.name = stringField(fiche, "nom");
        entry.description = stringField(fiche, "description");
        entry.example = stringField(fiche, "exemple");
        entry.search = stringField(fiche, "recherche");
        for (const auto &item : fiche.value(QStringLiteral("classement")).toArray()) entry.classification << item.toString();
        if (entry.id.isEmpty() || entry.name.isEmpty()) return fail(QStringLiteral("Atlas : fiche sans identifiant."));
        found.append(entry);
    }
    if (out) *out = found;
    return true;
}

QVector<int> atlasSearch(const QVector<AtlasEntry> &entries, const QString &query, int limit) {
    const QStringList tokens = atlasNormalize(query).split(QChar(u' '), Qt::SkipEmptyParts);
    QVector<int> out;
    for (int i = 0; i < entries.size() && out.size() < limit; ++i) {
        bool all = true;
        for (const auto &token : tokens) if (!entries[i].search.contains(token)) { all = false; break; }
        if (all) out.append(i);
    }
    return out;
}

AtlasPanel::AtlasPanel(QWidget *parent) : QWidget(parent), network(new QNetworkAccessManager(this)) {
    auto *layout = new QVBoxLayout(this);
    layout->setContentsMargins(0, 0, 0, 0);
    layout->setSpacing(8);
    auto *intro = new QLabel("Le répertoire de l’Atlas (environ 7 Mo) se télécharge seulement quand tu le demandes. "
                             "Il reste ensuite sur cet ordinateur, et la recherche fonctionne hors ligne.");
    intro->setObjectName("notice"); intro->setWordWrap(true);
    layout->addWidget(intro);
    fetchButton = new QPushButton("Télécharger le répertoire");
    fetchButton->setAccessibleName("Télécharger le répertoire de l’Atlas");
    layout->addWidget(fetchButton);
    status = new QLabel; status->setObjectName("hint"); status->setWordWrap(true);
    layout->addWidget(status);
    query = new QLineEdit; query->setPlaceholderText("Rechercher un sujet"); query->setAccessibleName("Rechercher dans l’Atlas");
    query->setClearButtonEnabled(true);
    layout->addWidget(query);
    results = new QListWidget; results->setAccessibleName("Sujets trouvés");
    // Liste bornée en hauteur : la recherche reste compacte sous le bouton, au lieu d’un grand cadre vide.
    results->setMaximumHeight(240);
    layout->addWidget(results);
    detail = new QLabel; detail->setObjectName("hint"); detail->setWordWrap(true); detail->setTextFormat(Qt::PlainText);
    detail->setAlignment(Qt::AlignTop | Qt::AlignLeft);
    layout->addWidget(detail);
    layout->addStretch(1);

    connect(fetchButton, &QPushButton::clicked, this, &AtlasPanel::download);
    connect(query, &QLineEdit::textChanged, this, &AtlasPanel::refresh);
    connect(results, &QListWidget::currentRowChanged, this, &AtlasPanel::showEntry);
    // Lecture du cache après l’affichage de la fenêtre : aucun coût au démarrage.
    QTimer::singleShot(0, this, &AtlasPanel::loadCached);
}

QString AtlasPanel::cacheDir() const {
    return QDir(QStandardPaths::writableLocation(QStandardPaths::CacheLocation)).filePath(QStringLiteral("atlas"));
}

bool AtlasPanel::readCache(const QString &file, QByteArray *bytes) const {
    QFile input(QDir(cacheDir()).filePath(file));
    if (!input.open(QIODevice::ReadOnly)) return false;
    *bytes = input.readAll();
    return true;
}

void AtlasPanel::writeCache(const QString &file, const QByteArray &bytes) const {
    QDir().mkpath(cacheDir());
    QFile output(QDir(cacheDir()).filePath(file));
    if (output.open(QIODevice::WriteOnly)) output.write(bytes);
}

void AtlasPanel::loadCached() {
    const auto name = QSettings().value(QStringLiteral("atlas/index")).toString();
    if (name.isEmpty()) return;
    QByteArray indexBytes, lotBytes;
    QString error;
    QVector<AtlasLot> found;
    int total = 0;
    if (!readCache(name, &indexBytes) || !atlasParseIndex(indexBytes, name, &found, &total, &error)) return;
    QVector<AtlasEntry> all;
    for (const auto &lot : found) {
        QVector<AtlasEntry> part;
        if (!readCache(lot.file, &lotBytes) || !atlasVerify(lotBytes, lot.sha256) || !atlasParseDirectory(lotBytes, lot.count, &part, &error)) {
            status->setText("Répertoire incomplet dans le cache. Télécharge-le à nouveau.");
            return;
        }
        all += part;
    }
    present(all);
}

void AtlasPanel::download() {
    if (busy) return;
    busy = true;
    fetchButton->setEnabled(false);
    status->setText("Recherche de la version de l’Atlas…");
    fetch(QStringLiteral("embarque.js"), [this](QByteArray bytes, QString error) {
        const auto name = atlasIndexName(bytes);
        if (!error.isEmpty() || name.isEmpty()) return fail(error.isEmpty() ? QStringLiteral("Atlas : version introuvable.") : error);
        fetch(QStringLiteral("paquets/") + name, [this, name](QByteArray index, QString failure) {
            QString problem;
            int total = 0;
            if (!failure.isEmpty()) return fail(failure);
            if (!atlasParseIndex(index, name, &lots, &total, &problem)) return fail(problem);
            writeCache(name, index);
            QSettings().setValue(QStringLiteral("atlas/index"), name);
            parts.clear();
            parts.resize(lots.size());
            nextLot = finishedLots = running = 0;
            status->setText(QStringLiteral("Téléchargement : 0 / %1 lots").arg(lots.size()));
            for (int i = 0; i < atlasParallel && i < lots.size(); ++i) takeLot(nextLot++);
        });
    });
}

void AtlasPanel::fetch(const QString &path, const std::function<void(QByteArray, QString)> &done) {
    QNetworkRequest request(QUrl(atlasBase + path));
    // Sans délai, un site injoignable laisse le bouton grisé indéfiniment.
    request.setTransferTimeout(30000);
    auto *reply = network->get(request);
    connect(reply, &QNetworkReply::finished, this, [reply, done] {
        const bool ok = reply->error() == QNetworkReply::NoError;
        const QByteArray bytes = ok ? reply->readAll() : QByteArray();
        const QString error = ok ? QString() : QStringLiteral("Site Lectura injoignable (%1).").arg(reply->errorString());
        reply->deleteLater();
        done(bytes, error);
    });
}

void AtlasPanel::takeLot(int index) {
    ++running;
    const AtlasLot lot = lots.at(index);
    QByteArray cached;
    if (readCache(lot.file, &cached) && atlasVerify(cached, lot.sha256)) {
        QTimer::singleShot(0, this, [this, index, cached] { lotDone(index, cached); });
        return;
    }
    fetch(QStringLiteral("paquets/") + lot.file, [this, index, lot](QByteArray bytes, QString error) {
        if (!error.isEmpty()) return fail(error);
        if (!atlasVerify(bytes, lot.sha256)) return fail(QStringLiteral("Atlas : lot altéré (%1).").arg(lot.file));
        writeCache(lot.file, bytes);
        lotDone(index, bytes);
    });
}

void AtlasPanel::lotDone(int index, const QByteArray &bytes) {
    if (!busy) return; // téléchargement interrompu par une erreur
    QString error;
    if (!atlasParseDirectory(bytes, lots.at(index).count, &parts[index], &error)) return fail(error);
    --running;
    ++finishedLots;
    status->setText(QStringLiteral("Téléchargement : %1 / %2 lots").arg(finishedLots).arg(lots.size()));
    if (finishedLots == lots.size()) {
        QVector<AtlasEntry> all;
        for (auto &part : parts) all += part;
        parts.clear();
        busy = false;
        fetchButton->setEnabled(true);
        present(all);
        return;
    }
    if (nextLot < lots.size()) takeLot(nextLot++);
}

void AtlasPanel::fail(const QString &message) {
    busy = false;
    parts.clear();
    running = 0;
    fetchButton->setEnabled(true);
    status->setText(message + " Vérifie la connexion, puis relance le téléchargement.");
}

void AtlasPanel::present(QVector<AtlasEntry> all) {
    entries = std::move(all);
    status->setText(QStringLiteral("%1 sujets dans le répertoire.").arg(entries.size()));
    refresh();
}

void AtlasPanel::refresh() {
    hits = atlasSearch(entries, query->text());
    results->clear();
    for (const int index : hits) results->addItem(entries.at(index).name);
    detail->clear();
    if (!entries.isEmpty()) {
        status->setText(QStringLiteral("%1 sujets sur %2 · %3 affichés").arg(hits.size()).arg(entries.size()).arg(std::min<qsizetype>(hits.size(), 60)));
    }
}

void AtlasPanel::showEntry(int row) {
    if (row < 0 || row >= hits.size()) { detail->clear(); return; }
    const auto &entry = entries.at(hits.at(row));
    QStringList lines{entry.name};
    if (!entry.classification.isEmpty()) lines << entry.classification.join(QStringLiteral(" · "));
    if (!entry.description.isEmpty()) lines << entry.description;
    if (!entry.example.isEmpty()) lines << QStringLiteral("Exemple : %1").arg(entry.example);
    detail->setText(lines.join(QStringLiteral("\n")));
}

}
