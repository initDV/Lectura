#include "journal.hpp"

#include <utility>

namespace lectura::journal {

void Journal::add(const std::string &moment, const std::string &message) {
    std::string line = moment + "  " + message;
    for (auto &c : line) {
        if (c == '\n' || c == '\r') c = ' ';
    }
    lines.push_back(std::move(line));
    while (lines.size() > kLimit) lines.pop_front();
}

std::string Journal::text(const std::string &empty) const {
    if (lines.empty()) return empty;
    std::string out;
    bool first = true;
    for (auto it = lines.rbegin(); it != lines.rend(); ++it) {
        if (!first) out += '\n';
        out += *it;
        first = false;
    }
    return out;
}

}  // namespace lectura::journal
