#pragma once

// Journal d’erreurs (sans Qt, testable seul) : les 50 dernières erreurs affichées, gardées en mémoire seulement,
// comme le journal d’Android (D30). Rien n’est envoyé, rien n’est écrit sur le disque.

#include <cstddef>
#include <deque>
#include <string>

namespace lectura::journal {

class Journal {
public:
    static constexpr std::size_t kLimit = 50;

    // Ajoute une erreur ; au-delà de 50, la plus ancienne part. Les retours à la ligne deviennent des espaces.
    void add(const std::string &moment, const std::string &message);
    void clear() { lines.clear(); }
    std::size_t size() const { return lines.size(); }
    // Les plus récentes d’abord, une par ligne ; `empty` si le journal est vide.
    std::string text(const std::string &empty) const;

private:
    std::deque<std::string> lines;
};

}  // namespace lectura::journal
