#include "processeur_core.hpp"

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <stdexcept>
#include <unordered_set>
#include <utility>

namespace lectura::processeur {

namespace {

constexpr uint32_t kSha256K[64] = {
    0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
    0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
    0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
    0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
    0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
    0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
    0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
    0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2};

inline uint32_t rotr(uint32_t x, unsigned n) { return (x >> n) | (x << (32u - n)); }

void validerEntrees(const Vec &requete, const std::vector<Vec> &vecteurs, const std::vector<std::string> &ids) {
    if (requete.size() != kDimension) throw std::invalid_argument("Vecteur de requête invalide");
    for (float v : requete) {
        if (!std::isfinite(v)) throw std::invalid_argument("Vecteur de requête invalide");
    }
    if (vecteurs.size() != ids.size()) throw std::invalid_argument("Fiches et vecteurs désalignés");
    std::unordered_set<std::string> vus(ids.begin(), ids.end());
    if (vus.size() != ids.size()) throw std::invalid_argument("IDs de fiches dupliqués");
    for (const Vec &v : vecteurs) {
        if (v.size() != kDimension) throw std::invalid_argument("Vecteur de fiche invalide");
    }
}

float produit(const Vec &a, const Vec &b) {
    float r = 0.0f;
    for (std::size_t i = 0; i < a.size(); ++i) r += a[i] * b[i];
    return r;
}

// Hex d’un mot 32 bits, minuscules.
void versHex(std::string &out, uint32_t v) {
    char buf[9];
    std::snprintf(buf, sizeof buf, "%08x", static_cast<unsigned>(v));
    out += buf;
}

}  // namespace

std::string sha256Hex(const std::string &bytes) {
    uint32_t h[8] = {0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
                     0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19};
    std::string msg = bytes;
    const uint64_t bitLen = static_cast<uint64_t>(bytes.size()) * 8u;
    msg.push_back(static_cast<char>(0x80));
    while (msg.size() % 64 != 56) msg.push_back('\0');
    for (int i = 7; i >= 0; --i) msg.push_back(static_cast<char>((bitLen >> (i * 8)) & 0xff));

    for (std::size_t off = 0; off < msg.size(); off += 64) {
        uint32_t w[64];
        for (int i = 0; i < 16; ++i) {
            const std::size_t p = off + 4u * static_cast<std::size_t>(i);
            w[i] = (static_cast<uint32_t>(static_cast<uint8_t>(msg[p])) << 24) |
                   (static_cast<uint32_t>(static_cast<uint8_t>(msg[p + 1])) << 16) |
                   (static_cast<uint32_t>(static_cast<uint8_t>(msg[p + 2])) << 8) |
                   static_cast<uint32_t>(static_cast<uint8_t>(msg[p + 3]));
        }
        for (int i = 16; i < 64; ++i) {
            const uint32_t s0 = rotr(w[i - 15], 7) ^ rotr(w[i - 15], 18) ^ (w[i - 15] >> 3);
            const uint32_t s1 = rotr(w[i - 2], 17) ^ rotr(w[i - 2], 19) ^ (w[i - 2] >> 10);
            w[i] = w[i - 16] + s0 + w[i - 7] + s1;
        }
        uint32_t a = h[0], b = h[1], c = h[2], d = h[3], e = h[4], f = h[5], g = h[6], hh = h[7];
        for (int i = 0; i < 64; ++i) {
            const uint32_t s1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
            const uint32_t ch = (e & f) ^ (~e & g);
            const uint32_t t1 = hh + s1 + ch + kSha256K[i] + w[i];
            const uint32_t s0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
            const uint32_t maj = (a & b) ^ (a & c) ^ (b & c);
            const uint32_t t2 = s0 + maj;
            hh = g;
            g = f;
            f = e;
            e = d + t1;
            d = c;
            c = b;
            b = a;
            a = t1 + t2;
        }
        h[0] += a;
        h[1] += b;
        h[2] += c;
        h[3] += d;
        h[4] += e;
        h[5] += f;
        h[6] += g;
        h[7] += hh;
    }
    std::string out;
    out.reserve(64);
    for (uint32_t v : h) versHex(out, v);
    return out;
}

bool isJavaWhitespace(char32_t c) {
    if (c == U' ' || c == U'\t' || c == U'\n' || c == U'\r' || c == U'\f' || c == U'\v') return true;
    if (c == 0x1C || c == 0x1D || c == 0x1E || c == 0x1F) return true;
    if (c == 0x1680 || c == 0x2028 || c == 0x2029 || c == 0x205F || c == 0x3000) return true;
    return (c >= 0x2000 && c <= 0x2006) || (c >= 0x2008 && c <= 0x200A);
}

std::string cle(const std::string &phraseNormalisee, const std::vector<std::string> &voisinesNormalisees) {
    std::string b = phraseNormalisee;
    b.push_back('\x1f');
    for (std::size_t i = 0; i < voisinesNormalisees.size(); ++i) {
        if (i > 0) b.push_back('\x1e');
        b += voisinesNormalisees[i];
    }
    return sha256Hex(b);
}

bool estTest(const std::string &phraseNormalisee) {
    const std::string h = sha256Hex(phraseNormalisee);
    const uint32_t valeur = static_cast<uint32_t>(std::stoul(h.substr(0, 8), nullptr, 16));
    return valeur % 100 < static_cast<uint32_t>(kTestPercent);
}

std::vector<Span> phrases(const std::u32string &texte) {
    std::vector<Span> out;
    const std::size_t n = texte.size();
    std::size_t debut = 0;
    for (std::size_t i = 0; i <= n; ++i) {
        const bool fin = i == n;
        const char32_t c = fin ? U'\0' : texte[i];
        const bool ponctuation = (c == U'.' || c == U'!' || c == U'?' || c == 0x2026);
        const bool coupe = fin || c == U'\n' ||
                           (ponctuation && (i + 1 == n || isJavaWhitespace(texte[i + 1])));
        if (!coupe) continue;
        std::size_t a = debut;
        std::size_t b = fin ? n : (c == U'\n' ? i : i + 1);
        while (a < b && isJavaWhitespace(texte[a])) ++a;
        while (b > a && isJavaWhitespace(texte[b - 1])) --b;
        if (b > a) out.push_back(Span{a, b});
        debut = i + 1;
    }
    return out;
}

std::vector<Rang> PersonalRanker::proposer(const Vec &requete, const std::vector<Vec> &vecteurs,
                                           const std::vector<std::string> &ids, std::size_t limite) const {
    validerEntrees(requete, vecteurs, ids);
    std::vector<Rang> out;
    out.reserve(vecteurs.size());
    for (std::size_t i = 0; i < vecteurs.size(); ++i) {
        const float base = produit(requete, vecteurs[i]);
        float appris = base;
        const auto w = poidsFiche_.find(ids[i]);
        if (w != poidsFiche_.end()) appris += produit(requete, w->second);
        const auto b = biaisFiche_.find(ids[i]);
        if (b != biaisFiche_.end()) appris += b->second;
        out.push_back(Rang{i, ids[i], base, appris});
    }
    std::sort(out.begin(), out.end(), [](const Rang &x, const Rang &y) {
        if (x.appris != y.appris) return x.appris > y.appris;
        return x.id < y.id;
    });
    if (out.size() > limite) out.resize(limite);
    return out;
}

std::string PersonalRanker::predit(const Vec &requete, const std::vector<Vec> &vecteurs,
                                   const std::vector<std::string> &ids) const {
    validerEntrees(requete, vecteurs, ids);
    const Rang *meilleur = nullptr;
    std::vector<Rang> tous = proposer(requete, vecteurs, ids, vecteurs.size());
    if (!tous.empty()) meilleur = &tous.front();
    const float scoreNone = produit(requete, poidsNone_) + biaisNone_;
    if (meilleur == nullptr || scoreNone > meilleur->appris) return "none";
    return meilleur->id;
}

void PersonalRanker::apprendre(const Vec &requete, const std::vector<Vec> &vecteurs,
                               const std::vector<std::string> &ids, const std::optional<std::string> &choisi) {
    validerEntrees(requete, vecteurs, ids);
    if (choisi && std::find(ids.begin(), ids.end(), *choisi) == ids.end()) {
        throw std::invalid_argument("Choix absent des fiches courantes");
    }
    const std::string predit = this->predit(requete, vecteurs, ids);
    const std::string cible = choisi ? *choisi : std::string("none");
    if (predit == cible) return;

    auto ajouterFiche = [this, &requete](const std::string &id, float montant) {
        Vec &w = poidsFiche_[id];
        if (w.empty()) w.assign(kDimension, 0.0f);
        for (std::size_t i = 0; i < kDimension; ++i) w[i] += montant * requete[i];
        biaisFiche_[id] += montant;
    };
    auto ajouterNone = [this, &requete](float montant) {
        for (std::size_t i = 0; i < kDimension; ++i) poidsNone_[i] += montant * requete[i];
        biaisNone_ += montant;
    };

    if (cible == "none") {
        ajouterNone(kRate);
    } else {
        ajouterFiche(cible, kRate);
    }
    if (predit == "none") {
        ajouterNone(-kRate);
    } else {
        ajouterFiche(predit, -kRate);
    }
}

void PersonalRanker::rejouer(const std::vector<Exemple> &exemples, const std::vector<Vec> &vecteurs,
                             const std::vector<std::string> &ids) {
    poidsFiche_.clear();
    biaisFiche_.clear();
    poidsNone_.assign(kDimension, 0.0f);
    biaisNone_ = 0.0f;
    for (const Exemple &e : exemples) apprendre(e.requete, vecteurs, ids, e.choisi);
}

Vec PersonalRanker::instantane() const {
    Vec out;
    out.reserve((poidsFiche_.size()) * (kDimension + 1) + kDimension + 1);
    for (const auto &kv : poidsFiche_) {
        out.insert(out.end(), kv.second.begin(), kv.second.end());
        const auto b = biaisFiche_.find(kv.first);
        out.push_back(b == biaisFiche_.end() ? 0.0f : b->second);
    }
    out.insert(out.end(), poidsNone_.begin(), poidsNone_.end());
    out.push_back(biaisNone_);
    return out;
}

Choix nouveauChoix(const std::string &date, const std::string &phrase, const std::string &phraseNormalisee,
                   const std::string &projet, std::optional<std::string> fiche, bool aucune,
                   const std::string &source) {
    Choix c;
    c.date = date;
    c.phrase = phrase;
    c.phraseNormalisee = phraseNormalisee;
    c.projet = projet;
    c.fiche = std::move(fiche);
    c.aucune = aucune;
    c.source = source;
    c.test = estTest(phraseNormalisee);
    c.cle = cle(phraseNormalisee, {});
    return c;
}

std::map<std::string, Choix> derniers(const std::vector<Choix> &lignes) {
    std::map<std::string, Choix> out;
    for (const Choix &c : lignes) out[c.cle] = c;
    return out;
}

std::optional<std::string> fichePour(const std::map<std::string, Choix> &dernier, const std::string &cleValeur) {
    const auto it = dernier.find(cleValeur);
    if (it == dernier.end() || it->second.aucune) return std::nullopt;
    return it->second.fiche;
}

bool aucunePour(const std::map<std::string, Choix> &dernier, const std::string &cleValeur) {
    const auto it = dernier.find(cleValeur);
    return it != dernier.end() && it->second.aucune;
}

std::vector<Etiquette> etiquettes(const std::vector<Choix> &lignes) {
    // Dernier geste par clé, rangé par position de ce dernier geste.
    std::map<std::string, std::size_t> rang;
    std::map<std::string, const Choix *> finaux;
    for (std::size_t i = 0; i < lignes.size(); ++i) {
        finaux[lignes[i].cle] = &lignes[i];
        rang[lignes[i].cle] = i;
    }
    std::vector<std::pair<std::size_t, const Choix *>> ordre;
    for (const auto &kv : finaux) ordre.emplace_back(rang[kv.first], kv.second);
    std::sort(ordre.begin(), ordre.end(),
              [](const auto &x, const auto &y) { return x.first < y.first; });

    std::vector<Etiquette> out;
    for (const auto &kv : ordre) {
        const Choix &c = *kv.second;
        if (c.test) continue;
        if (c.aucune) {
            out.push_back(Etiquette{c.phrase, std::nullopt});
        } else if (c.fiche) {
            out.push_back(Etiquette{c.phrase, c.fiche});
        }
    }
    return out;
}

}  // namespace lectura::processeur
