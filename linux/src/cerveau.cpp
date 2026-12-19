#include "cerveau.hpp"

#include <QFileInfo>
#include <QMap>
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

QString modelPath() { return QProcessEnvironment::systemEnvironment().value(QLatin1String(kEnvModelPath)); }

}  // namespace

bool enabledSetting() { return QSettings().value(QLatin1String(kSettingEnabled), false).toBool(); }

void setEnabled(bool on) { QSettings().setValue(QLatin1String(kSettingEnabled), on); }

QString reasonText(const QString &reasonCode) {
    static const QMap<QString, QString> texts = {
        {QStringLiteral("model_absent"), QStringLiteral("poids E5 non configurés (CERVEAU_E5_MODEL_PATH)")},
        {QStringLiteral("runtime_absent"), QStringLiteral("moteur E5 non intégré dans cette version")},
        {QStringLiteral("index_absent"), QStringLiteral("index absent, périmé ou incomplet")},
        {QStringLiteral("contract_unsupported"), QStringLiteral("version de contrat non prise en charge")},
        {QStringLiteral("bad_response"), QStringLiteral("réponse illisible ou inconnue")},
        {QStringLiteral("backend_error"), QStringLiteral("erreur du moteur")},
        {QStringLiteral("stale_atlas_proof"), QStringLiteral("preuve liée à une autre version d’Atlas")},
        {QStringLiteral("context_not_technical"), QStringLiteral("contexte non technique, vérification requise")},
        {QStringLiteral("no_explicit_signal"), QStringLiteral("aucun signal explicite pour NON")},
        {QStringLiteral("no_proof"), QStringLiteral("aucune preuve jointe")},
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

    if (status == kToVerify) {
        // Index absent, périmé ou invalide côté Cerveau : aucune proposition n’est reprise.
        const auto reason = root.value(QStringLiteral("reason_code")).toString();
        return abstain(reason.isEmpty() ? QStringLiteral("index_absent") : reason);
    }

    const auto triage = root.value(QStringLiteral("triage")).toString();
    if (triage != kNon && triage != kBacklog && triage != kToVerify) return abstain(QStringLiteral("bad_response"));

    Advice advice;
    advice.status = status;
    advice.atlasSha256 = root.value(QStringLiteral("atlas_sha256")).toString();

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
        // Pas de moteur E5 dans cette version : le motif dit ce qui manque.
        const auto path = modelPath();
        if (path.isEmpty() || !QFileInfo(path).isFile()) return abstain(QStringLiteral("model_absent"));
        return abstain(QStringLiteral("runtime_absent"));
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
