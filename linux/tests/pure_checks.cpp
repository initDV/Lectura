// Contrôles sans Qt : bibliothèque de projets et sous-titres SRT/VTT.
// Compilé et lancé par CMake (cible lectura-pure-tests) ; sort en code 1 au premier échec.

#include "journal.hpp"
#include "library_core.hpp"
#include "subtitles.hpp"

#include <cstdio>
#include <stdexcept>

namespace lib = lectura::library;
namespace sub = lectura::subtitles;

static int failures = 0;

#define CHECK(cond)                                                             \
    do {                                                                        \
        if (!(cond)) {                                                          \
            std::fprintf(stderr, "ECHEC %s:%d : %s\n", __FILE__, __LINE__, #cond); \
            ++failures;                                                         \
        }                                                                       \
    } while (0)

static std::string repeat(const std::string &s, int n) {
    std::string out;
    for (int i = 0; i < n; ++i) out += s;
    return out;
}

static void checkMedia() {
    CHECK(lib::mediaKind("Scène.MP4") == lib::MediaKind::Video);
    CHECK(lib::mediaKind("clip.webm") == lib::MediaKind::Video);
    CHECK(lib::mediaKind("voix.mp3") == lib::MediaKind::Audio);
    CHECK(lib::mediaKind("image.png") == lib::MediaKind::Other);
    CHECK(lib::mediaKind("sans-extension") == lib::MediaKind::Other);
    CHECK(lib::renamedFile("Scène.mp4", "Leçon 1", {}) == "Leçon 1.mp4");
    CHECK(lib::renamedFile("a.mp4", "Autre", {"Autre.mp4"}) == "Autre (2).mp4");
    CHECK(lib::renamedFile("voix.mp3", "   ", {}) == "Export.mp3");
}

static void checkFold() {
    CHECK(lib::foldForSearch("Élève Ça") == "eleve ca");
    CHECK(lib::foldForSearch("ŒUF") == "oeuf");
    CHECK(lib::foldForSearch("Straße") == "strasse");
    CHECK(lib::foldForSearch("Ÿ") == "y");
    CHECK(lib::foldForSearch("e\xCC\x81t\xCC\x81" "e") == "ete");  // NFD : e + accent combinant
    CHECK(lib::foldForSearch("Noël") == "noel");
    CHECK(lib::foldForSearch("Ça") == lib::foldForSearch("ça"));
}

static void checkSearch() {
    CHECK(lib::titleMatches("Élève du lycée", "eleve"));
    CHECK(lib::titleMatches("Élève du lycée", "  LYCÉE  "));
    CHECK(lib::titleMatches("Élève du lycée", ""));
    CHECK(lib::titleMatches("Élève du lycée", "   "));
    CHECK(!lib::titleMatches("Élève du lycée", "maison"));
}

static void checkArrange() {
    std::vector<lib::Entry> e = {
        {"Zèbre", "2026-01-01T00:00:00Z"},  // 0
        {"alpha", "2026-03-01T00:00:00Z"},  // 1
        {"", "2026-02-01T00:00:00Z"},       // 2 : sans titre
        {"Éclair", "2026-02-15T00:00:00Z"}, // 3
    };
    const std::string untitled = "Sans titre";
    CHECK((lib::arrange(e, "", lib::Order::Recent, untitled) == std::vector<std::size_t>{1, 3, 2, 0}));
    CHECK((lib::arrange(e, "", lib::Order::Oldest, untitled) == std::vector<std::size_t>{0, 2, 3, 1}));
    CHECK((lib::arrange(e, "", lib::Order::Title, untitled) == std::vector<std::size_t>{1, 3, 2, 0}));
    CHECK((lib::arrange(e, "ec", lib::Order::Recent, untitled) == std::vector<std::size_t>{3}));
    CHECK((lib::arrange(e, "sans", lib::Order::Recent, untitled) == std::vector<std::size_t>{2}));
    CHECK(lib::arrange(e, "introuvable", lib::Order::Recent, untitled).empty());
}

static void checkNames() {
    CHECK(lib::copyTitle("{titre} (copie)", "Cours") == "Cours (copie)");
    CHECK(lib::copyTitle("{titre} (copie)", repeat("a", 300)) == repeat("a", 180) + " (copie)");
    CHECK(lib::cleanTitle("  Titre  ") == "Titre");
    CHECK(lib::cleanTitle("   ").empty());
    CHECK(lib::cleanTitle(repeat("b", 250)).size() == 200);
    CHECK(lib::fileStem("a/b:c*?", "Lectura") == "a_b_c__");
    CHECK(lib::fileStem("..  ", "Lectura") == "Lectura");
    CHECK(lib::fileStem(".caché", "x") == "caché");
    const std::string longStem = "a" + repeat("é", 130);  // 261 octets : la coupe ne doit pas casser un caractère
    const std::string cut = lib::fileStem(longStem, "x");
    CHECK(cut.size() <= 120);
    CHECK(cut.size() % 2 == 1);  // un « a » suivi de caractères de deux octets
    CHECK(lib::uniqueName("x.lectura", {"autre.lectura"}) == "x.lectura");
    CHECK(lib::uniqueName("x.lectura", {"x.lectura"}) == "x (2).lectura");
    CHECK(lib::uniqueName("x.lectura", {"x.lectura", "x (2).lectura"}) == "x (3).lectura");
    CHECK(lib::uniqueName("x", {"x"}) == "x (2)");
    CHECK(lib::projectsFolder("", "/home/u") == "/home/u/Lectura/Projets");
    CHECK(lib::projectsFolder("/mnt/projets", "/home/u") == "/mnt/projets");
}

static void checkParse() {
    const std::string srt =
        "1\n00:00:01,000 --> 00:00:03,500\nBonjour <i>le</i>  monde\n\n"
        "2\r\n00:00:04,250 --> 00:00:06,000\r\nLigne un\r\nligne deux\r\n\r\n"
        "3\n00:00:07,000 --> 00:00:07,000\nFin\n";
    const auto cues = sub::parse(srt);
    CHECK(cues.size() == 3);
    if (cues.size() == 3) {
        CHECK(cues[0].text == "Bonjour le monde" && cues[0].from == 1000 && cues[0].to == 3500);
        CHECK(cues[1].text == "Ligne un ligne deux" && cues[1].from == 4250 && cues[1].to == 6000);
        CHECK(cues[2].text == "Fin" && cues[2].from == 7000 && cues[2].to == 7001);  // fin = début + 1 ms au minimum
    }
    // VTT : BOM, CRLF, bloc NOTE, heures facultatives, fraction à un chiffre.
    const std::string vtt =
        "\xEF\xBB\xBFWEBVTT\r\n\r\nNOTE rien à lire\r\n\r\n"
        "intro\r\n00:01:00.5 --> 01:00:00.123\r\nX\r\n";
    const auto v = sub::parse(vtt);
    CHECK(v.size() == 1);
    if (v.size() == 1) {
        CHECK(v[0].from == 60500);
        CHECK(v[0].to == 3600123);
        CHECK(v[0].text == "X");
    }
    bool threw = false;
    try {
        sub::parse("pas de temps ici");
    } catch (const std::runtime_error &) {
        threw = true;
    }
    CHECK(threw);
    // Cas de bord alignés sur Script.importSubtitles (Android) :
    bool noFraction = false;  // horodatage sans fraction : bloc ignoré
    try {
        sub::parse("1\n00:00:01 --> 00:00:02\nSans fraction\n");
    } catch (const std::runtime_error &) {
        noFraction = true;
    }
    CHECK(noFraction);
    const auto kept = sub::parse("A\n00:00:01,000 --> 00:00:02,000\nA < B et C\n");
    CHECK(kept.size() == 1 && kept[0].text == "A < B et C");  // « < » sans fermeture conservé
    const auto blank = sub::parse("00:00:01.000 --> 00:00:02.000\n<b>\n\n00:00:03.000 --> 00:00:04.000\nOk\n");
    CHECK(blank.size() == 1 && blank[0].text == "Ok");  // bloc sans texte ignoré
}

static void checkJournal() {
    lectura::journal::Journal errors;
    CHECK(errors.size() == 0);
    CHECK(errors.text("vide") == "vide");
    errors.add("10:00", "Premier");
    errors.add("10:01", "Deuxième\nligne");
    CHECK(errors.size() == 2);
    // Les plus récentes d’abord, un retour à la ligne dans un message devient un espace.
    CHECK(errors.text("vide") == "10:01  Deuxième ligne\n10:00  Premier");
    for (int i = 0; i < 60; ++i) errors.add("t", "e" + std::to_string(i));
    CHECK(errors.size() == lectura::journal::Journal::kLimit);
    const auto text = errors.text("");
    CHECK(text.compare(0, 6, "t  e59") == 0);  // la plus récente est en tête
    CHECK(text.size() >= 6 && text.compare(text.size() - 6, 6, "t  e10") == 0);  // les 50 dernières : e10 à e59
    CHECK(text.find("t  e9\n") == std::string::npos);
    errors.clear();
    CHECK(errors.size() == 0 && errors.text("vide") == "vide");
}

static void checkFormat() {
    const std::vector<sub::Cue> cues = {
        {"Bonjour", 1000, 3500},
        {"$ ls -la", 4000, 4500},  // ligne de terminal : non écrite
        {"Fin", 7000, 7001},
    };
    CHECK(sub::format(cues, false) == "1\n00:00:01,000 --> 00:00:03,500\nBonjour\n\n2\n00:00:07,000 --> 00:00:07,001\nFin\n");
    CHECK(sub::format(cues, true) == "WEBVTT\n\n00:00:01.000 --> 00:00:03.500\nBonjour\n\n00:00:07.000 --> 00:00:07.001\nFin\n");
    CHECK(sub::format({}, false).empty());
    CHECK(sub::format({}, true) == "WEBVTT\n\n");
    CHECK(sub::projectText(cues) == "Bonjour\n$ ls -la\nFin");
    // Heures au-delà de 99 : pas de troncature.
    CHECK(sub::format({{"Long", 3723004, 3723500}}, false) == "1\n01:02:03,004 --> 01:02:03,500\nLong\n");
}

static void checkRoundTrip() {
    const std::vector<sub::Cue> cues = {
        {"Un", 0, 1200},
        {"Deux", 1500, 2750},
        {"Trois", 3000, 4001},
    };
    const auto back = sub::parse(sub::format(cues, false));
    CHECK(back.size() == cues.size());
    for (std::size_t i = 0; i < back.size() && i < cues.size(); ++i) {
        CHECK(back[i].text == cues[i].text);
        CHECK(back[i].from == cues[i].from);
        CHECK(back[i].to == cues[i].to);
    }
}

int main() {
    checkJournal();
    checkFold();
    checkMedia();
    checkSearch();
    checkArrange();
    checkNames();
    checkParse();
    checkFormat();
    checkRoundTrip();
    if (failures) {
        std::fprintf(stderr, "%d échec(s)\n", failures);
        return 1;
    }
    std::printf("lectura-pure-tests : tous les contrôles passent\n");
    return 0;
}
