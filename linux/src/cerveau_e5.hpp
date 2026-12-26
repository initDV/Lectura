#pragma once

// Encodeur E5 du Cerveau (PC) : multilingual-e5-small via ONNX Runtime (CPU), comme src/cerveau/e5_onnx.py.
// Empreintes épinglées : poids et tokenizer vérifiés avant tout chargement. Préfixes « query: » / « passage: ».
// Le tokenizer n’est PAS implémenté ici : loadTokenizer renvoie rien, donc Encoder refuse de se charger
// (code « tokenizer_absent »). Aucune de ces fonctions ne charge les poids sans empreinte correcte.

#include <QString>

#include <cstdint>
#include <functional>
#include <memory>
#include <optional>
#include <vector>

namespace lectura::cerveau::e5 {

/** SHA-256 des poids (ONNX) et du tokenizer, révisions épinglées par le Cerveau (src/cerveau/e5_onnx.py). */
inline constexpr const char *kModelSha256 = "dd476dd0c2514e9b9be83aeb3853fac0763e0bdf4a71645407587d77c48a2d88";
inline constexpr const char *kTokenizerSha256 = "0b44a9d7b51c3c62626640cda0e2c2f70fdacdc25bbbd68038369d14ebdf4c39";
inline constexpr const char *kModelRevision = "6a0d452a575215f80b8f66276dd4ee5d504942c6";
inline constexpr const char *kTokenizerVersion = "ffdcc22a9a5c973ef0470385cef91e1ecb461d9f";
inline constexpr int kDimension = 384;
inline constexpr int kMaxTokens = 256;

enum class Role { Query, Passage };

/** « query: texte » ou « passage: texte », exactement comme l’adaptateur du Cerveau. */
QString prefixed(Role role, const QString &text);

/**
 * Moyenne pondérée par le masque (sortie 3D : [seq, dim]), puis normalisation L2.
 * Lève std::runtime_error (« vector_invalid ») si la dimension, un nombre ou la norme est invalide.
 */
std::vector<float> meanPoolAndNormalize(const std::vector<float> &hidden, int seq, int dim, const std::vector<int64_t> &mask);

/** SHA-256 hexadécimal d’un fichier, en flux (les poids font plusieurs centaines de Mo). Vide si illisible. */
QString fileSha256(const QString &path);

struct Encoded {
    std::vector<int64_t> ids, attentionMask, typeIds;
};
using Tokenize = std::function<Encoded(const QString &text)>;

/** Tokenizer épinglé. Non implémenté dans cette version : renvoie rien. */
std::optional<Tokenize> loadTokenizer(const QString &path);

/**
 * Session ONNX E5. Le constructeur vérifie les empreintes puis charge le moteur ; il lève std::runtime_error
 * dont le message est un code stable : model_absent, model_sha_mismatch, tokenizer_absent,
 * tokenizer_sha_mismatch, runtime_absent, session_error.
 */
class Encoder {
public:
    Encoder(const QString &modelPath, const QString &tokenizerPath, const QString &runtimeLibrary);
    ~Encoder();
    Encoder(const Encoder &) = delete;
    Encoder &operator=(const Encoder &) = delete;
    std::vector<float> embed(const QString &text, Role role);

private:
    struct Impl;
    std::unique_ptr<Impl> impl;
};

}  // namespace lectura::cerveau::e5
