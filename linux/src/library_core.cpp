#include "library_core.hpp"

#include <cctype>

#include <algorithm>
#include <cstdint>
#include <numeric>

namespace lectura::library {
namespace {

// Découpe UTF-8 en points de code. Une séquence invalide devient U+FFFD, sans perte de longueur logique.
std::vector<char32_t> decode(const std::string &s) {
    std::vector<char32_t> out;
    for (std::size_t i = 0; i < s.size();) {
        const auto c = static_cast<unsigned char>(s[i]);
        int extra = 0;
        char32_t cp = c;
        if (c < 0x80) {
            extra = 0;
        } else if ((c >> 5) == 0x6) {
            extra = 1;
            cp = c & 0x1F;
        } else if ((c >> 4) == 0xE) {
            extra = 2;
            cp = c & 0x0F;
        } else if ((c >> 3) == 0x1E) {
            extra = 3;
            cp = c & 0x07;
        } else {
            out.push_back(0xFFFD);
            ++i;
            continue;
        }
        bool ok = i + extra < s.size();
        for (int k = 1; ok && k <= extra; ++k) {
            const auto cc = static_cast<unsigned char>(s[i + k]);
            if ((cc >> 6) != 0x2) {
                ok = false;
            } else {
                cp = (cp << 6) | (cc & 0x3F);
            }
        }
        if (!ok) {
            out.push_back(0xFFFD);
            ++i;
            continue;
        }
        out.push_back(cp);
        i += extra + 1;
    }
    return out;
}

std::string encode(char32_t cp) {
    std::string out;
    if (cp < 0x80) {
        out += static_cast<char>(cp);
    } else if (cp < 0x800) {
        out += static_cast<char>(0xC0 | (cp >> 6));
        out += static_cast<char>(0x80 | (cp & 0x3F));
    } else if (cp < 0x10000) {
        out += static_cast<char>(0xE0 | (cp >> 12));
        out += static_cast<char>(0x80 | ((cp >> 6) & 0x3F));
        out += static_cast<char>(0x80 | (cp & 0x3F));
    } else {
        out += static_cast<char>(0xF0 | (cp >> 18));
        out += static_cast<char>(0x80 | ((cp >> 12) & 0x3F));
        out += static_cast<char>(0x80 | ((cp >> 6) & 0x3F));
        out += static_cast<char>(0x80 | (cp & 0x3F));
    }
    return out;
}

std::string encodeAll(const std::vector<char32_t> &cps) {
    std::string out;
    for (char32_t cp : cps) out += encode(cp);
    return out;
}

// Lettre accentuée minuscule -> lettre de base. Renvoie vrai et complète `out` si la lettre est traitée.
bool baseLetters(char32_t cp, std::vector<char32_t> &out) {
    struct Pair {
        char32_t from;
        char32_t to;
    };
    static const Pair table[] = {
        {0xE0, 'a'}, {0xE1, 'a'}, {0xE2, 'a'}, {0xE3, 'a'}, {0xE4, 'a'}, {0xE5, 'a'},
        {0xE7, 'c'}, {0xE8, 'e'}, {0xE9, 'e'}, {0xEA, 'e'}, {0xEB, 'e'},
        {0xEC, 'i'}, {0xED, 'i'}, {0xEE, 'i'}, {0xEF, 'i'}, {0xF1, 'n'},
        {0xF2, 'o'}, {0xF3, 'o'}, {0xF4, 'o'}, {0xF5, 'o'}, {0xF6, 'o'}, {0xF8, 'o'},
        {0xF9, 'u'}, {0xFA, 'u'}, {0xFB, 'u'}, {0xFC, 'u'}, {0xFD, 'y'}, {0xFF, 'y'},
        {0x0177, 'y'}, {0x0178, 'y'},
    };
    for (const auto &p : table) {
        if (p.from == cp) {
            out.push_back(p.to);
            return true;
        }
    }
    if (cp == 0xE6) {  // æ
        out.push_back('a');
        out.push_back('e');
        return true;
    }
    if (cp == 0x153 || cp == 0x152) {  // œ / Œ
        out.push_back('o');
        out.push_back('e');
        return true;
    }
    if (cp == 0xDF) {  // ß
        out.push_back('s');
        out.push_back('s');
        return true;
    }
    return false;
}

bool isCombiningMark(char32_t cp) { return cp >= 0x300 && cp <= 0x36F; }

bool isForbiddenInName(char32_t cp) {
    return cp < 0x20 || cp == '/' || cp == '\\' || cp == ':' || cp == '*' || cp == '?' || cp == '"' || cp == '<' ||
           cp == '>' || cp == '|';
}

}  // namespace

std::string foldForSearch(const std::string &utf8) {
    std::vector<char32_t> out;
    for (char32_t cp : decode(utf8)) {
        if (isCombiningMark(cp)) continue;
        // Majuscules latines (y compris accentuées) vers minuscules.
        if (cp >= 'A' && cp <= 'Z') cp += 0x20;
        else if (cp >= 0xC0 && cp <= 0xDE && cp != 0xD7) cp += 0x20;
        else if (cp == 0x152) cp = 0x153;
        else if (cp == 0x178) cp = 0xFF;
        if (cp < 0x80) {
            out.push_back(cp);
            continue;
        }
        if (!baseLetters(cp, out)) out.push_back(cp);
    }
    return encodeAll(out);
}

bool titleMatches(const std::string &title, const std::string &query) {
    const std::string q = foldForSearch(query);
    // Espaces de bord retirés, comme `.trim()` côté Web.
    const auto first = q.find_first_not_of(" \t\r\n");
    if (first == std::string::npos) return true;
    const auto last = q.find_last_not_of(" \t\r\n");
    const std::string needle = q.substr(first, last - first + 1);
    return foldForSearch(title).find(needle) != std::string::npos;
}

std::vector<std::size_t> arrange(const std::vector<Entry> &entries, const std::string &query, Order order,
                                 const std::string &untitled) {
    std::vector<std::size_t> rows;
    for (std::size_t i = 0; i < entries.size(); ++i) {
        const std::string shown = entries[i].title.empty() ? untitled : entries[i].title;
        if (titleMatches(shown, query)) rows.push_back(i);
    }
    auto shownKey = [&](std::size_t i) {
        return foldForSearch(entries[i].title.empty() ? untitled : entries[i].title);
    };
    // Date décroissante (récents d’abord) ; `Oldest` inverse l’ordre.
    auto newerFirst = [&](std::size_t a, std::size_t b) { return entries[a].modified > entries[b].modified; };
    if (order == Order::Title) {
        std::stable_sort(rows.begin(), rows.end(), [&](std::size_t a, std::size_t b) {
            const std::string ka = shownKey(a), kb = shownKey(b);
            if (ka != kb) return ka < kb;
            return newerFirst(a, b);
        });
    } else if (order == Order::Oldest) {
        std::stable_sort(rows.begin(), rows.end(),
                         [&](std::size_t a, std::size_t b) { return entries[b].modified > entries[a].modified; });
    } else {
        std::stable_sort(rows.begin(), rows.end(), newerFirst);
    }
    return rows;
}

std::string copyTitle(const std::string &pattern, const std::string &title) {
    const auto cps = decode(title);
    const std::size_t keep = std::min<std::size_t>(180, cps.size());
    const std::string shown = encodeAll(std::vector<char32_t>(cps.begin(), cps.begin() + keep));
    const std::string marker = "{titre}";
    const auto at = pattern.find(marker);
    if (at == std::string::npos) return pattern + shown;
    return pattern.substr(0, at) + shown + pattern.substr(at + marker.size());
}

std::string cleanTitle(const std::string &title) {
    const auto first = title.find_first_not_of(" \t\r\n");
    if (first == std::string::npos) return {};
    const auto last = title.find_last_not_of(" \t\r\n");
    const auto cps = decode(title.substr(first, last - first + 1));
    const std::size_t keep = std::min<std::size_t>(200, cps.size());
    return encodeAll(std::vector<char32_t>(cps.begin(), cps.begin() + keep));
}

std::string fileStem(const std::string &title, const std::string &fallback) {
    std::vector<char32_t> cps = decode(title);
    for (auto &cp : cps) {
        if (isForbiddenInName(cp)) cp = '_';
    }
    std::string s = encodeAll(cps);
    // Espaces et points de bord : évite les noms vides ou cachés.
    const auto first = s.find_first_not_of(" .");
    if (first == std::string::npos) return fallback;
    s = s.substr(first);
    const auto last = s.find_last_not_of(" .");
    s = s.substr(0, last + 1);
    // 120 octets au plus, sans couper un caractère UTF-8.
    if (s.size() > 120) {
        std::size_t cut = 120;
        while (cut > 0 && (static_cast<unsigned char>(s[cut]) & 0xC0) == 0x80) --cut;
        s = s.substr(0, cut);
        const auto end = s.find_last_not_of(" .");
        s = end == std::string::npos ? std::string() : s.substr(0, end + 1);
    }
    return s.empty() ? fallback : s;
}

std::string uniqueName(const std::string &name, const std::vector<std::string> &taken) {
    auto isFree = [&](const std::string &candidate) {
        return std::find(taken.begin(), taken.end(), candidate) == taken.end();
    };
    if (isFree(name)) return name;
    const auto dot = name.rfind('.');
    const bool hasExt = dot != std::string::npos && dot > 0;
    const std::string stem = hasExt ? name.substr(0, dot) : name;
    const std::string ext = hasExt ? name.substr(dot) : std::string();
    for (int k = 2;; ++k) {
        const std::string candidate = stem + " (" + std::to_string(k) + ")" + ext;
        if (isFree(candidate)) return candidate;
    }
}

std::string projectsFolder(const std::string &configured, const std::string &home) {
    if (!configured.empty()) return configured;
    return home + "/Lectura/Projets";
}

namespace {
// Extension avec son point, telle qu'écrite (vide sans extension ou si le point est en tête).
std::string extensionOf(const std::string &name) {
    const auto dot = name.rfind('.');
    return dot == std::string::npos || dot == 0 ? std::string() : name.substr(dot);
}
}  // namespace

MediaKind mediaKind(const std::string &fileName) {
    std::string ext = extensionOf(fileName);
    for (auto &c : ext) c = char(std::tolower(static_cast<unsigned char>(c)));
    if (ext == ".mp4" || ext == ".webm") return MediaKind::Video;
    if (ext == ".mp3") return MediaKind::Audio;
    return MediaKind::Other;
}

std::string renamedFile(const std::string &fileName, const std::string &title, const std::vector<std::string> &taken) {
    return uniqueName(fileStem(title, "Export") + extensionOf(fileName), taken);
}

}  // namespace lectura::library
