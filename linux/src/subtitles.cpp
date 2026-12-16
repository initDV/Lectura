#include "subtitles.hpp"

#include <algorithm>
#include <cstdio>
#include <regex>
#include <stdexcept>

namespace lectura::subtitles {
namespace {

const std::regex &timing() {
    static const std::regex re(
        R"((?:(\d+):)?(\d{1,2}):(\d{2})[.,](\d{1,3})\s*-->\s*(?:(\d+):)?(\d{1,2}):(\d{2})[.,](\d{1,3}))");
    return re;
}

bool isSpace(char c) { return c == ' ' || c == '\t' || c == '\n' || c == '\v' || c == '\f' || c == '\r'; }

// Heure d’une ligne de temps : groupes 1 à 4 pour le début, 5 à 8 pour la fin.
long long toMs(const std::smatch &m, int first) {
    const std::string h = m[first].matched ? m[first].str() : "0";
    const long long hours = std::stoll(h);
    const long long minutes = std::stoll(m[first + 1].str());
    const long long seconds = std::stoll(m[first + 2].str());
    std::string frac = m[first + 3].str() + "00";
    frac = frac.substr(0, 3);
    return ((hours * 60 + minutes) * 60 + seconds) * 1000 + std::stoll(frac);
}

// Retire les balises « <...> » comme la expression régulière d’Android (au moins un caractère entre < et >).
std::string stripTags(const std::string &s) {
    std::string out;
    for (std::size_t i = 0; i < s.size();) {
        if (s[i] == '<') {
            const auto close = s.find('>', i + 1);
            if (close != std::string::npos && close > i + 1) {
                i = close + 1;
                continue;
            }
        }
        out += s[i++];
    }
    return out;
}

// Espaces réduits à un seul, bords retirés.
std::string tidy(const std::string &s) {
    std::string out;
    bool pendingSpace = false;
    for (char c : s) {
        if (isSpace(c)) {
            pendingSpace = true;
            continue;
        }
        if (pendingSpace && !out.empty()) out += ' ';
        pendingSpace = false;
        out += c;
    }
    return out;
}

std::string stamp(long long t, bool vtt) {
    char buf[64];
    std::snprintf(buf, sizeof buf, "%02lld:%02lld:%02lld%c%03lld", t / 3600000, t / 60000 % 60, t / 1000 % 60,
                  vtt ? '.' : ',', t % 1000);
    return buf;
}

}  // namespace

std::vector<Cue> parse(const std::string &raw) {
    std::string input = raw;
    if (input.compare(0, 3, "\xEF\xBB\xBF") == 0) input.erase(0, 3);
    input.erase(std::remove(input.begin(), input.end(), '\r'), input.end());

    // Blocs séparés par au moins deux sauts de ligne.
    std::vector<std::string> blocks;
    std::string current;
    for (std::size_t i = 0; i < input.size();) {
        if (input[i] == '\n' && i + 1 < input.size() && input[i + 1] == '\n') {
            blocks.push_back(current);
            current.clear();
            while (i < input.size() && input[i] == '\n') ++i;
            continue;
        }
        current += input[i++];
    }
    blocks.push_back(current);

    std::vector<Cue> cues;
    for (const auto &block : blocks) {
        std::vector<std::string> lines;
        std::string line;
        for (char c : block) {
            if (c == '\n') {
                lines.push_back(line);
                line.clear();
            } else {
                line += c;
            }
        }
        lines.push_back(line);
        for (std::size_t i = 0; i < lines.size(); ++i) {
            std::smatch m;
            if (!std::regex_search(lines[i], m, timing())) continue;
            std::string joined;
            for (std::size_t k = i + 1; k < lines.size(); ++k) {
                if (k > i + 1) joined += ' ';
                joined += lines[k];
            }
            const std::string text = tidy(stripTags(joined));
            if (!text.empty()) {
                Cue cue;
                cue.text = text;
                cue.from = toMs(m, 1);
                cue.to = std::max(cue.from + 1, toMs(m, 5));
                cues.push_back(cue);
            }
            break;  // une seule ligne de temps par bloc, comme Android
        }
    }
    if (cues.empty()) {
        throw std::runtime_error("Aucun sous-titre lisible dans ce fichier (formats acceptés : .srt, .vtt).");
    }
    std::stable_sort(cues.begin(), cues.end(), [](const Cue &a, const Cue &b) { return a.from < b.from; });
    return cues;
}

bool spoken(const std::string &text) {
    return text.compare(0, 2, "$ ") != 0 && text.compare(0, 2, "# ") != 0;
}

std::string format(const std::vector<Cue> &cues, bool vtt) {
    std::string out = vtt ? "WEBVTT\n\n" : "";
    int index = 1;
    for (const auto &cue : cues) {
        if (!spoken(cue.text)) continue;
        if (!vtt) out += std::to_string(index++) + "\n";
        out += stamp(cue.from, vtt) + " --> " + stamp(cue.to, vtt) + "\n" + cue.text + "\n\n";
    }
    // Retire le dernier saut de ligne de la série, comme Android ; l’en-tête VTT seul est conservé.
    if (out.size() > (vtt ? 8u : 0u)) out.pop_back();
    return out;
}

std::string projectText(const std::vector<Cue> &cues) {
    std::string out;
    for (const auto &cue : cues) {
        if (!out.empty()) out += '\n';
        out += cue.text;
    }
    return out;
}

}  // namespace lectura::subtitles
