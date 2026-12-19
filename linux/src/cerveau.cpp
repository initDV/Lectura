#include "cerveau.hpp"

#include <QDateTime>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QMap>
#include <QStandardPaths>
#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QProcessEnvironment>
#include <QSettings>

#include <algorithm>
#include <cmath>
#include <exception>

namespace lectura::cerveau {
namespace {

const QString kToVerify = QStringLiteral("à vérifier");
const QString kReady = QStringLiteral("ready");
const QString kRebuilt = QStringLiteral("rebuilt");
const QString kNon = QStringLiteral("NON");
const QString kBacklog = QStringLiteral("BACKLOG_CATALOGUE");
const QString kTechnique = QStringLiteral("technique");

QString envPath(const char *name) { return QProcessEnvironment::systemEnvironment().value(QLatin1String(name)); }

}  // namespace

bool enabledSetting() { return QSettings().value(QLatin1String(kSettingEnabled), false).toBool(); }

void setEnabled(bool on) { QSettings().setValue(QLatin1String(kSettingEnabled), on); }

bool journalEnabled() { return QSettings().value(QLatin1String(kSettingJournal), false).toBool(); }

void setJournalEnabled(bool on) { QSettings().setValue(QLatin1String(kSettingJournal), on); }

QString journalPath() {
    return QDir(QStandardPaths::writableLocation(QStandardPaths::AppDataLocation)).filePath(QStringLiteral("cerveau-journal.jsonl"));
}

void appendJournal(const QString &text, const QString &context, const QString &atlasSha, const Advice &advice) {
    if (!journalEnabled()) return;
    QJsonArray proposals;
    for (const auto &proposal : advice.proposals)
        proposals.append(QJsonObject{{QStringLiteral("card_id"), proposal.cardId}, {QStringLiteral("title"), proposal.title},
                                     {QStringLiteral("score"), proposal.score}});
    const QJsonObject row{
        {QStringLiteral("horodatage"), QDateTime::currentDateTimeUtc().toString(Qt::ISODate)},
        {QStringLiteral("phrase"), text},
        {QStringLiteral("contexte"), context},
        {QStringLiteral("atlas_sha256"), atlasSha},
        {QStringLiteral("model_sha256"), advice.modelSha256},
        {QStringLiteral("tokenizer_version"), advice.tokenizerVersion},
        {QStringLiteral("index_status"), advice.indexStatus},
        {QStringLiteral("status"), advice.status},
        {QStringLiteral("triage"), advice.triage},
        {QStringLiteral("reason_code"), advice.reasonCode},
        {QStringLiteral("proposals"), proposals},
    };
    const QString path = journalPath();
    QDir().mkpath(QFileInfo(path).absolutePath());
    QFile file(path);
    if (!file.open(QIODevice::Append | QIODevice::Text)) return;
    file.write(QJsonDocument(row).toJson(QJsonDocument::Compact) + "\n");
}

QString reasonText(const QString &reasonCode) {
    static const QMap<QString, QString> texts = {
        {QStringLiteral("model_absent"), QStringLiteral("poids E5 absents (CERVEAU_E5_MODEL_PATH)")},
        {QStringLiteral("tokenizer_absent"), QStringLiteral("tokenizer absent (CERVEAU_E5_TOKENIZER_PATH)")},
        {QStringLiteral("model_sha_mismatch"), QStringLiteral("poids E5 différents de l’empreinte épinglée")},
        {QStringLiteral("tokenizer_sha_mismatch"), QStringLiteral("tokenizer différent de l’empreinte épinglée")},
        {QStringLiteral("runtime_absent"), QStringLiteral("moteur ONNX indisponible")},
        {QStringLiteral("vector_invalid"), QStringLiteral("vecteur E5 invalide")},
        {QStringLiteral("index_absent"), QStringLiteral("index absent, périmé ou incomplet")},
        {QStringLiteral("contract_unsupported"), QStringLiteral("version de contrat non prise en charge")},
        {QStringLiteral("bad_response"), QStringLiteral("réponse illisible ou inconnue")},
        {QStringLiteral("backend_error"), QStringLiteral("erreur du moteur")},
        {QStringLiteral("stale_atlas_proof"), QStringLiteral("preuve liée à une autre version d’Atlas")},
        {QStringLiteral("context_not_technical"), QStringLiteral("contexte non technique, vérification requise")},
        {QStringLiteral("no_explicit_signal"), QStringLiteral("aucun signal explicite pour NON")},
        {QStringLiteral("no_proof"), QStringLiteral("aucune preuve jointe")},
        {QStringLiteral("server_absent"), QStringLiteral("serveur local du Cerveau absent (127.0.0.1)")},
        {QStringLiteral("server_timeout"), QStringLiteral("serveur local trop lent (délai dépassé)")},
        {QStringLiteral("server_error"), QStringLiteral("réponse du serveur local refusée")},
        {QStringLiteral("atlas_mismatch"), QStringLiteral("Atlas du serveur différent de l’Atlas installé")},
        {QStringLiteral("no_lines"), QStringLiteral("aucune phrase analysée")},
    };
    const auto text = texts.value(reasonCode, QStringLiteral("motif inconnu"));
    return QStringLiteral("Cerveau : à vérifier, %1. Le placement de Lectura est inchangé.").arg(text);
}

Advice abstain(const QString &reasonCode) {
    Advice advice;
    advice.reasonCode = reasonCode;
    advice.line = reasonText(reasonCode);
    return advice;
}

Advice parse(const QByteArray &json, const QString &context, const QString &atlasSha) {
    QJsonParseError error;
    const auto document = QJsonDocument::fromJson(json, &error);
    if (error.error != QJsonParseError::NoError || !document.isObject()) return abstain(QStringLiteral("bad_response"));
    const auto root = document.object();

    if (root.value(QStringLiteral("contract_version")).toString() != QLatin1String(kContractVersion))
        return abstain(QStringLiteral("contract_unsupported"));

    const auto status = root.value(QStringLiteral("status")).toString();
    if (status != kReady && status != kRebuilt && status != kToVerify) return abstain(QStringLiteral("bad_response"));
    const auto modelSha = root.value(QStringLiteral("model_sha256")).toString();
    const auto tokenizer = root.value(QStringLiteral("tokenizer_version")).toString();

    if (status == kToVerify) {
        // Index absent, périmé ou invalide côté Cerveau : aucune proposition n’est reprise.
        const auto reason = root.value(QStringLiteral("reason_code")).toString();
        Advice verify = abstain(reason.isEmpty() ? QStringLiteral("index_absent") : reason);
        verify.indexStatus = kToVerify;
        return verify;
    }

    const auto triage = root.value(QStringLiteral("triage")).toString();
    if (triage != kNon && triage != kBacklog && triage != kToVerify) return abstain(QStringLiteral("bad_response"));

    Advice advice;
    advice.status = status;
    advice.indexStatus = status;
    advice.atlasSha256 = root.value(QStringLiteral("atlas_sha256")).toString();
    advice.modelSha256 = modelSha;
    advice.tokenizerVersion = tokenizer;

    // Propositions : seulement pour un index valide, au plus trois, scores bornés.
    for (const auto &value : root.value(QStringLiteral("proposals")).toArray()) {
        if (int(advice.proposals.size()) >= kMaxProposals) break;
        const auto item = value.toObject();
        const double score = item.value(QStringLiteral("score")).toDouble(-1);
        const auto cardId = item.value(QStringLiteral("card_id")).toString();
        if (cardId.isEmpty() || !(score >= 0 && score <= 1) || !std::isfinite(score)) continue;
        advice.proposals.push_back({cardId, item.value(QStringLiteral("title")).toString(), score});
    }

    const bool hasProof = !root.value(QStringLiteral("proof_refs")).toArray().isEmpty();
    if (triage == kBacklog) {
        // BACKLOG : preuve d’absence liée à l’empreinte Atlas courante, en contexte technique seulement.
        if (atlasSha.isEmpty() || advice.atlasSha256 != atlasSha) return abstain(QStringLiteral("stale_atlas_proof"));
        if (context != kTechnique) return abstain(QStringLiteral("context_not_technical"));
        if (!hasProof) return abstain(QStringLiteral("no_proof"));
        advice.triage = kBacklog;
    } else if (triage == kNon) {
        // NON : signal explicite obligatoire ; l’absence de proposition n’est pas une preuve.
        const auto reason = root.value(QStringLiteral("reason_code")).toString();
        if (reason.isEmpty() || !hasProof) return abstain(QStringLiteral("no_explicit_signal"));
        advice.triage = kNon;
        advice.reasonCode = reason;
    } else {
        advice.triage = kToVerify;
    }

    if (advice.triage == kBacklog) advice.line = QStringLiteral("Cerveau : BACKLOG catalogue (absence prouvée sur l’Atlas courant).");
    else if (advice.triage == kNon) advice.line = QStringLiteral("Cerveau : NON, motif « %1 ».").arg(advice.reasonCode);
    else advice.line = QStringLiteral("Cerveau : à vérifier.");
    return advice;
}

std::optional<Advice> consult(bool enabled, const QString &text, const QString &context, const QString &atlasSha,
                              const Backend &backend) {
    if (!enabled) return std::nullopt;

    if (!backend) {
        // Pas de moteur branché : le motif dit ce qui manque, dans l’ordre des prérequis.
        // Les poids et le tokenizer ne sont pas chargés ici (empreintes coûteuses) : seule la présence est vérifiée.
        if (!QFileInfo(envPath(kEnvModelPath)).isFile()) return abstain(QStringLiteral("model_absent"));
        if (!QFileInfo(envPath(kEnvTokenizerPath)).isFile()) return abstain(QStringLiteral("tokenizer_absent"));
        return abstain(QStringLiteral("index_absent"));
    }

    try {
        return parse(backend(text, context, atlasSha), context, atlasSha);
    } catch (const std::exception &) {
        return abstain(QStringLiteral("backend_error"));
    } catch (...) {
        return abstain(QStringLiteral("backend_error"));
    }
}

}  // namespace lectura::cerveau
