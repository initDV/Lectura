#include "cerveau_e5.hpp"

#include <QCryptographicHash>
#include <QFile>
#include <QFileInfo>
#include <QLibrary>
#include <onnxruntime_c_api.h>

#include <algorithm>
#include <cmath>
#include <stdexcept>
#include <string>

namespace lectura::cerveau::e5 {
namespace {

template<class T> using Handle = std::unique_ptr<T, void (*)(T *)>;

[[noreturn]] void fail(const char *code) { throw std::runtime_error(code); }

void check(const OrtApi *api, OrtStatus *status) {
    const Handle<OrtStatus> owned(status, api->ReleaseStatus);
    if (owned) fail("session_error");
}

template<class T, class F> Handle<T> makeOrt(const OrtApi *api, void (*release)(T *), F create) {
    T *value = nullptr;
    check(api, create(&value));
    return Handle<T>(value, release);
}

}  // namespace

QString prefixed(Role role, const QString &text) {
    return (role == Role::Query ? QStringLiteral("query: ") : QStringLiteral("passage: ")) + text;
}

std::vector<float> meanPoolAndNormalize(const std::vector<float> &hidden, int seq, int dim, const std::vector<int64_t> &mask) {
    if (seq <= 0 || dim != kDimension || hidden.size() != size_t(seq) * size_t(dim) || mask.size() != size_t(seq))
        fail("vector_invalid");
    std::vector<double> sum(size_t(dim), 0.0);
    double weight = 0;
    for (int t = 0; t < seq; ++t) {
        const double m = double(mask[size_t(t)]);
        weight += m;
        for (int d = 0; d < dim; ++d) sum[size_t(d)] += double(hidden[size_t(t) * size_t(dim) + size_t(d)]) * m;
    }
    weight = std::max(weight, 1e-9);
    std::vector<float> out(static_cast<size_t>(dim));
    double norm = 0;
    for (int d = 0; d < dim; ++d) {
        const double value = sum[size_t(d)] / weight;
        if (!std::isfinite(value)) fail("vector_invalid");
        out[size_t(d)] = float(value);
        norm += value * value;
    }
    norm = std::sqrt(norm);
    if (!(norm > 1e-12)) fail("vector_invalid");
    for (float &value : out) value = float(double(value) / norm);
    return out;
}

QString fileSha256(const QString &path) {
    QFile file(path);
    if (!file.open(QIODevice::ReadOnly)) return QString();
    QCryptographicHash digest(QCryptographicHash::Sha256);
    if (!digest.addData(&file)) return QString();
    return QString::fromLatin1(digest.result().toHex());
}

std::optional<Tokenize> loadTokenizer(const QString &) {
    // Le tokenizer de multilingual-e5-small (épinglé) n’est pas encore implémenté côté PC :
    // le choix de la bibliothèque et son alignement sur le Cerveau restent à valider.
    return std::nullopt;
}

struct Encoder::Impl {
    Impl(const QString &modelPath, const QString &runtimeLibrary) : library(runtimeLibrary) {
        library.setLoadHints(QLibrary::ResolveAllSymbolsHint);
        const auto getBase = reinterpret_cast<decltype(&OrtGetApiBase)>(library.resolve("OrtGetApiBase"));
        if (!getBase) fail("runtime_absent");
        api = getBase()->GetApi(ORT_API_VERSION);
        if (!api) fail("runtime_absent");
        env = makeOrt(api, api->ReleaseEnv, [&](auto out) { return api->CreateEnv(ORT_LOGGING_LEVEL_WARNING, "LecturaCerveau", out); });
        const auto options = makeOrt(api, api->ReleaseSessionOptions, [&](auto out) { return api->CreateSessionOptions(out); });
        check(api, api->SetIntraOpNumThreads(options.get(), 2));
        check(api, api->SetInterOpNumThreads(options.get(), 1));
        check(api, api->SetSessionGraphOptimizationLevel(options.get(), ORT_ENABLE_ALL));
        const auto path = modelPath.toLocal8Bit();
        session = makeOrt(api, api->ReleaseSession, [&](auto out) {
            return api->CreateSession(env.get(), path.constData(), options.get(), out);
        });
        memory = makeOrt(api, api->ReleaseMemoryInfo, [&](auto out) { return api->CreateCpuMemoryInfo(OrtArenaAllocator, OrtMemTypeDefault, out); });
        check(api, api->GetAllocatorWithDefaultOptions(&allocator));

        // Entrées attendues : input_ids et attention_mask, token_type_ids seulement si le modèle le demande.
        size_t inputs = 0;
        check(api, api->SessionGetInputCount(session.get(), &inputs));
        for (size_t i = 0; i < inputs; ++i) {
            char *name = nullptr;
            check(api, api->SessionGetInputName(session.get(), i, allocator, &name));
            const std::string value = name ? name : "";
            if (name) api->AllocatorFree(allocator, name);
            if (value == "token_type_ids") hasTypeIds = true;
            else if (value == "input_ids" || value == "attention_mask") continue;
            else fail("session_error");
        }
    }

    const OrtApi *api = nullptr;
    OrtAllocator *allocator = nullptr;
    QLibrary library;  // détruite après les poignées ORT
    Handle<OrtEnv> env{nullptr, nullptr};
    Handle<OrtSession> session{nullptr, nullptr};
    Handle<OrtMemoryInfo> memory{nullptr, nullptr};
    bool hasTypeIds = false;
    Tokenize tokenize;
};

Encoder::Encoder(const QString &modelPath, const QString &tokenizerPath, const QString &runtimeLibrary) {
    if (!QFileInfo(modelPath).isFile()) fail("model_absent");
    if (fileSha256(modelPath) != QLatin1String(kModelSha256)) fail("model_sha_mismatch");
    if (!QFileInfo(tokenizerPath).isFile()) fail("tokenizer_absent");
    if (fileSha256(tokenizerPath) != QLatin1String(kTokenizerSha256)) fail("tokenizer_sha_mismatch");
    auto tokenize = loadTokenizer(tokenizerPath);
    if (!tokenize) fail("tokenizer_absent");
    impl = std::make_unique<Impl>(modelPath, runtimeLibrary);
    impl->tokenize = std::move(*tokenize);
}

Encoder::~Encoder() = default;

std::vector<float> Encoder::embed(const QString &text, Role role) {
    const auto encoded = impl->tokenize(prefixed(role, text));
    const auto count = int64_t(encoded.ids.size());
    if (count <= 0 || count > kMaxTokens || encoded.attentionMask.size() != encoded.ids.size()) fail("vector_invalid");

    const int64_t shape[] = {1, count};
    std::vector<Handle<OrtValue>> owned;
    const auto tensor = [&](void *data, size_t bytes, ONNXTensorElementDataType type) {
        OrtValue *value = nullptr;
        check(impl->api, impl->api->CreateTensorWithDataAsOrtValue(impl->memory.get(), data, bytes, shape, 2, type, &value));
        owned.emplace_back(value, impl->api->ReleaseValue);
    };
    auto ids = encoded.ids, mask = encoded.attentionMask, types = encoded.typeIds;
    if (types.size() != ids.size()) types.assign(ids.size(), 0);
    tensor(ids.data(), ids.size() * sizeof(int64_t), ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64);
    tensor(mask.data(), mask.size() * sizeof(int64_t), ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64);
    std::vector<const char *> names{"input_ids", "attention_mask"};
    std::vector<const OrtValue *> values{owned[0].get(), owned[1].get()};
    if (impl->hasTypeIds) {
        tensor(types.data(), types.size() * sizeof(int64_t), ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64);
        names.push_back("token_type_ids");
        values.push_back(owned[2].get());
    }

    char *outputName = nullptr;
    check(impl->api, impl->api->SessionGetOutputName(impl->session.get(), 0, impl->allocator, &outputName));
    const std::string output = outputName ? outputName : "";
    if (outputName) impl->api->AllocatorFree(impl->allocator, outputName);
    const char *outputs[] = {output.c_str()};
    OrtValue *raw = nullptr;
    check(impl->api, impl->api->Run(impl->session.get(), nullptr, names.data(), values.data(), names.size(), outputs, 1, &raw));
    const Handle<OrtValue> result(raw, impl->api->ReleaseValue);

    const auto api = impl->api;
    OrtTensorTypeAndShapeInfo *info = nullptr;
    check(api, api->GetTensorTypeAndShape(result.get(), &info));
    const Handle<OrtTensorTypeAndShapeInfo> shapeInfo(info, api->ReleaseTensorTypeAndShapeInfo);
    size_t dims = 0;
    check(api, api->GetDimensionsCount(info, &dims));
    std::vector<int64_t> outShape(dims);
    check(api, api->GetDimensions(info, outShape.data(), dims));
    size_t elements = 0;
    check(api, api->GetTensorShapeElementCount(info, &elements));
    float *data = nullptr;
    check(api, api->GetTensorMutableData(result.get(), reinterpret_cast<void **>(&data)));
    if (!data) fail("vector_invalid");

    std::vector<float> hidden(data, data + elements);
    if (dims == 3) {
        return meanPoolAndNormalize(hidden, int(outShape[1]), int(outShape[2]), mask);
    }
    if (dims == 2 && outShape[1] == kDimension) {
        std::vector<int64_t> one{1};
        return meanPoolAndNormalize(hidden, 1, kDimension, one);
    }
    fail("vector_invalid");
}

}  // namespace lectura::cerveau::e5
