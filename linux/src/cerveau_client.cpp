#include "cerveau_client.hpp"

#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QNetworkProxy>
#include <QNetworkReply>
#include <QNetworkRequest>
#include <QProcessEnvironment>
#include <QSettings>
#include <QStringList>
#include <QUrl>

namespace lectura::cerveau {
namespace {

constexpr int kTimeoutMs = 60000;  // la première analyse peut reconstruire l’index côté Cerveau

bool validPort(int value) { return value >= 1024 && value <= 65535; }

}  // namespace

int serverPort() {
    const auto fromEnv = QProcessEnvironment::systemEnvironment().value(QLatin1String(kEnvPort)).toInt();
    if (validPort(fromEnv)) return fromEnv;
    const int stored = QSettings().value(QLatin1String(kSettingPort), kDefaultPort).toInt();
    return validPort(stored) ? stored : kDefaultPort;
}

QString requestKey(const QString &text, const QString &context, const QString &atlasSha) {
    return QStringList{text, context, atlasSha, QString::number(serverPort())}.join(QLatin1Char('\x1f'));
}

std::vector<LineAdvice> parseAnalysis(const QByteArray &json, const QString &atlasSha, QString *error) {
    if (error) error->clear();
    QJsonParseError parseError;
    const auto document = QJsonDocument::fromJson(json, &parseError);
    if (parseError.error != QJsonParseError::NoError || !document.isObject()) {
        if (error) *error = QStringLiteral("bad_response");
        return {};
    }
    const auto results = document.object().value(QStringLiteral("results")).toArray();
    if (results.isEmpty()) {
        if (error) *error = QStringLiteral("no_lines");
        return {};
    }

    std::vector<LineAdvice> out;
    for (const auto &value : results) {
        const auto item = value.toObject();
        const auto state = item.value(QStringLiteral("index_state")).toString();
        const auto sha = item.value(QStringLiteral("atlas_sha256")).toString();

        LineAdvice row;
        row.line = item.value(QStringLiteral("line")).toInt();
        row.text = item.value(QStringLiteral("text")).toString();
        // Empreintes de version : toujours celles que le serveur a réellement utilisées.
        Advice advice = state == QLatin1String("ready") || state == QLatin1String("rebuilt")
                            ? Advice{}
                            : abstain(QStringLiteral("index_absent"));
        advice.status = state == QLatin1String("ready") || state == QLatin1String("rebuilt") ? state : QStringLiteral("à vérifier");
        advice.indexStatus = state;
        advice.atlasSha256 = sha;
        advice.modelSha256 = item.value(QStringLiteral("model_sha256")).toString();
        advice.tokenizerVersion = item.value(QStringLiteral("tokenizer_version")).toString();

        if (advice.reasonCode.isEmpty()) {
            // Index prêt : seulement si l’empreinte Atlas est celle installée dans Lectura.
            if (atlasSha.isEmpty() || sha != atlasSha) {
                advice = abstain(QStringLiteral("atlas_mismatch"));
                advice.atlasSha256 = sha;
                advice.indexStatus = state;
                advice.modelSha256 = item.value(QStringLiteral("model_sha256")).toString();
                advice.tokenizerVersion = item.value(QStringLiteral("tokenizer_version")).toString();
            } else {
                for (const auto &candidate : item.value(QStringLiteral("top3")).toArray()) {
                    if (int(advice.proposals.size()) >= kMaxProposals) break;
                    const auto fiche = candidate.toObject();
                    const double score = fiche.value(QStringLiteral("score")).toDouble(-1);
                    const auto id = fiche.value(QStringLiteral("id")).toString();
                    if (id.isEmpty() || !(score >= 0 && score <= 1)) continue;
                    advice.proposals.push_back({id, fiche.value(QStringLiteral("title")).toString(), score});
                }
                advice.line = advice.proposals.empty()
                                  ? QStringLiteral("Cerveau : à vérifier, aucune fiche proposée.")
                                  : QStringLiteral("Cerveau : à vérifier, %1 fiche(s) proposée(s).").arg(advice.proposals.size());
            }
        }
        row.advice = advice;
        out.push_back(row);
    }
    return out;
}

QString summarize(const std::vector<LineAdvice> &lines, const QString &reason) {
    if (!reason.isEmpty()) return reasonText(reason);
    int withProposals = 0;
    for (const auto &row : lines)
        if (!row.advice.proposals.empty()) ++withProposals;
    return QStringLiteral("Cerveau (serveur local) : %1 phrase(s), %2 avec des fiches proposées. "
                          "Décision : à vérifier partout (aucune règle NON ni BACKLOG). Le placement de Lectura est inchangé.")
        .arg(lines.size())
        .arg(withProposals);
}

LocalClient::LocalClient(QObject *parent) : QObject(parent) {
    manager.setProxy(QNetworkProxy(QNetworkProxy::NoProxy));
}

QString LocalClient::analyze(const QString &text, const QString &context, const QString &atlasSha) {
    cancel();
    if (!enabledSetting()) return QString();

    key = requestKey(text, context, atlasSha);
    result.clear();
    const QUrl url(QStringLiteral("http://127.0.0.1:%1/api/analyze").arg(serverPort()));
    QNetworkRequest request(url);
    request.setHeader(QNetworkRequest::ContentTypeHeader, QStringLiteral("application/json; charset=utf-8"));
    request.setTransferTimeout(kTimeoutMs);
    // context est ignoré par le serveur actuel ; il est envoyé pour l’API qui le prendra en compte.
    const QJsonObject body{{QStringLiteral("text"), text}, {QStringLiteral("context"), context}};
    ++started;
    reply = manager.post(request, QJsonDocument(body).toJson(QJsonDocument::Compact));

    const QString current = key;
    const QString expectedAtlas = atlasSha;
    QNetworkReply *sent = reply;
    connect(sent, &QNetworkReply::finished, this, [this, sent, current, expectedAtlas] {
        if (sent != reply) {  // requête annulée ou remplacée
            sent->deleteLater();
            return;
        }
        reply = nullptr;
        QString reason;
        switch (sent->error()) {
        case QNetworkReply::NoError: {
            QString error;
            result = parseAnalysis(sent->readAll(), expectedAtlas, &error);
            reason = error;
            break;
        }
        case QNetworkReply::ConnectionRefusedError:
            reason = QStringLiteral("server_absent");
            break;
        case QNetworkReply::TimeoutError:
            reason = QStringLiteral("server_timeout");
            break;
        default:
            reason = QStringLiteral("server_error");
            break;
        }
        if (!reason.isEmpty()) result.clear();
        sent->deleteLater();
        Q_EMIT finished(current, reason);
    });
    return current;
}

void LocalClient::cancel() {
    if (!reply) return;
    QNetworkReply *old = reply;
    reply = nullptr;
    old->abort();
    old->deleteLater();
}

}  // namespace lectura::cerveau
