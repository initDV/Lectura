#include "holo_show.hpp"

#include <QHash>
#include <QMap>
#include <QRegularExpression>
#include <QStringList>
#include <QXmlStreamAttributes>
#include <QXmlStreamReader>
#include <QXmlStreamWriter>

#include <algorithm>
#include <array>
#include <cmath>
#include <limits>
#include <map>

namespace lectura::holo {
namespace {

constexpr double kNaN = std::numeric_limits<double>::quiet_NaN();

// Valeurs animées d’un élément. NaN : propriété non animée à cet instant.
struct Values {
    double opacity = kNaN, tx = kNaN, ty = kNaN, dash = kNaN;
};

struct Stop {
    double at = 0;
    QHash<QString, double> values;
};

struct Anim {
    double durationMs = 0;
    bool eased = false;
    double bezier[4] = {0, 0, 0, 0};
    QVector<Stop> stops;  // triées par position
};

const QRegularExpression &ruleRe() {
    static const QRegularExpression re(QStringLiteral("([^{}]+)\\{([^{}]*)\\}"));
    return re;
}

QHash<QString, double> declarations(const QString &text) {
    static const QRegularExpression opacity(QStringLiteral("opacity\\s*:\\s*(-?[\\d.]+)"));
    static const QRegularExpression tx(QStringLiteral("translateX\\(\\s*(-?[\\d.]+)(?:px)?\\s*\\)"));
    static const QRegularExpression ty(QStringLiteral("translateY\\(\\s*(-?[\\d.]+)(?:px)?\\s*\\)"));
    static const QRegularExpression dash(QStringLiteral("stroke-dashoffset\\s*:\\s*(-?[\\d.]+)"));
    QHash<QString, double> out;
    const std::pair<const QRegularExpression *, const char *> keys[] = {
        {&opacity, "opacity"}, {&tx, "tx"}, {&ty, "ty"}, {&dash, "dashoffset"}};
    for (const auto &[re, key] : keys) {
        const auto m = re->match(text);
        if (m.hasMatch()) out.insert(QString::fromLatin1(key), m.captured(1).toDouble());
    }
    return out;
}

QVector<Stop> parseStops(const QString &body) {
    QMap<double, Stop> byAt;
    auto it = ruleRe().globalMatch(body);
    while (it.hasNext()) {
        const auto rule = it.next();
        const auto values = declarations(rule.captured(2));
        for (const QString &part : rule.captured(1).split(QLatin1Char(','))) {
            const QString key = part.trimmed();
            double at = kNaN;
            if (key == QLatin1String("from")) at = 0;
            else if (key == QLatin1String("to")) at = 100;
            else if (key.endsWith(QLatin1Char('%'))) {
                bool ok = false;
                const double value = key.chopped(1).toDouble(&ok);
                if (ok) at = value;
            }
            if (std::isnan(at)) continue;
            Stop &stop = byAt[at];
            stop.at = at;
            for (auto v = values.cbegin(); v != values.cend(); ++v) stop.values.insert(v.key(), v.value());
        }
    }
    QVector<Stop> out;
    for (auto s = byAt.cbegin(); s != byAt.cend(); ++s) out.append(s.value());
    return out;
}

// Fonctions de temps CSS (cubic-bezier) des mots-clés connus ; linear n’a pas de courbe.
bool timing(const QString &name, double *b) {
    static const std::map<QString, std::array<double, 4>> curves = {
        {QStringLiteral("ease-in-out"), {0.42, 0, 0.58, 1}}, {QStringLiteral("ease-in"), {0.42, 0, 1, 1}},
        {QStringLiteral("ease-out"), {0, 0, 0.58, 1}}, {QStringLiteral("ease"), {0.25, 0.1, 0.25, 1}}};
    const auto it = curves.find(name);
    if (it == curves.end()) return false;
    std::copy(it->second.begin(), it->second.end(), b);
    return true;
}

double bezierAt(double p1, double p2, double t) {
    const double mt = 1 - t;
    return 3 * mt * mt * t * p1 + 3 * mt * t * t * p2 + t * t * t;
}

double ease(const Anim &a, double x) {
    if (!a.eased) return x;
    double lo = 0, hi = 1, t = x;
    for (int i = 0; i < 40; ++i) {
        t = (lo + hi) / 2;
        if (bezierAt(a.bezier[0], a.bezier[2], t) < x) lo = t;
        else hi = t;
    }
    return bezierAt(a.bezier[1], a.bezier[3], (lo + hi) / 2);
}

// Valeur d’une propriété à la phase (0 à 1) : interpolation entre les images clés qui la définissent.
double valueOf(const Anim &a, const QString &prop, double phase) {
    const Stop *first = nullptr, *last = nullptr;
    for (const Stop &s : a.stops) {
        if (!s.values.contains(prop)) continue;
        if (!first) first = &s;
        last = &s;
    }
    if (!first) return kNaN;
    const double p = phase * 100;
    if (p <= first->at) return first->values.value(prop);
    if (p >= last->at) return last->values.value(prop);
    const Stop *before = nullptr, *after = nullptr;
    for (const Stop &s : a.stops) {
        if (!s.values.contains(prop)) continue;
        if (s.at <= p) before = &s;
        if (s.at >= p && !after) after = &s;
    }
    if (!before || !after || after->at == before->at) return before ? before->values.value(prop) : kNaN;
    const double u = ease(a, (p - before->at) / (after->at - before->at));
    const double from = before->values.value(prop), to = after->values.value(prop);
    return from + (to - from) * u;
}

}  // namespace

struct HologramArt::Motion {
    // Clés : « atlas-motion » ou « atlas-motion.X » (règle la plus spécifique).
    QHash<QString, Anim> byClass;
};

namespace {


// Animation de l’élément : la règle .atlas-motion.X l’emporte sur .atlas-motion.
const Anim *resolve(const HologramArt::Motion &m, const QString &classes) {
    if (!classes.contains(QLatin1String("atlas-motion"))) return nullptr;
    const Anim *specific = nullptr;
    const QStringList names = classes.trimmed().split(QRegularExpression(QStringLiteral("\\s+")), Qt::SkipEmptyParts);
    for (const QString &name : names) {
        if (name == QLatin1String("atlas-motion")) continue;
        const auto it = m.byClass.constFind(QStringLiteral("atlas-motion.") + name);
        if (it != m.byClass.cend()) specific = &it.value();
    }
    if (specific) return specific;
    const auto it = m.byClass.constFind(QStringLiteral("atlas-motion"));
    return it == m.byClass.cend() ? nullptr : &it.value();
}

bool valuesAt(const HologramArt::Motion &m, const QString &classes, double ms, Values *v) {
    const Anim *a = resolve(m, classes);
    if (!a || a->stops.isEmpty() || a->durationMs <= 0) return false;
    const double d = a->durationMs;
    const double phase = std::fmod(std::fmod(ms, d) + d, d) / d;
    v->opacity = valueOf(*a, QStringLiteral("opacity"), phase);
    v->tx = valueOf(*a, QStringLiteral("tx"), phase);
    v->ty = valueOf(*a, QStringLiteral("ty"), phase);
    v->dash = valueOf(*a, QStringLiteral("dashoffset"), phase);
    return true;
}

HologramArt::Motion parseCss(QString css) {
    HologramArt::Motion motion;
    QHash<QString, QVector<Stop>> keyframes;
    // @keyframes name { stops } : parcours avec comptage des accolades.
    int i = 0;
    while ((i = css.indexOf(QStringLiteral("@keyframes"), i)) >= 0) {
        const int open = css.indexOf(QLatin1Char('{'), i);
        if (open < 0) break;
        const QString name = css.mid(i + 10, open - i - 10).trimmed();
        int depth = 0, end = open;
        for (; end < css.size(); ++end) {
            const QChar ch = css.at(end);
            if (ch == QLatin1Char('{')) ++depth;
            else if (ch == QLatin1Char('}') && --depth == 0) break;
        }
        keyframes.insert(name, parseStops(css.mid(open + 1, std::min<int>(end, css.size()) - open - 1)));
        i = end;
    }
    // Les @keyframes retirés, les règles .atlas-motion donnent l’animation, sa durée et sa fonction de temps.
    static const QRegularExpression keyframeBlock(
        QStringLiteral("@keyframes[^{]*\\{(?:[^{}]*\\{[^{}]*\\})*[^{}]*\\}"));
    static const QRegularExpression selectorRe(QStringLiteral("^\\.atlas-motion(\\.[\\w-]+)?$"));
    static const QRegularExpression animationRe(QStringLiteral(
        "animation\\s*:\\s*([\\w-]+)\\s+([\\d.]+)(ms|s)\\s+(linear|ease-in-out|ease-in|ease-out|ease)\\s+infinite"));
    const QString rules = QString(css).remove(keyframeBlock);
    auto it = ruleRe().globalMatch(rules);
    while (it.hasNext()) {
        const auto rule = it.next();
        const QString selector = rule.captured(1).trimmed();
        if (!selectorRe.match(selector).hasMatch()) continue;
        const auto anim = animationRe.match(rule.captured(2));
        if (!anim.hasMatch()) continue;
        const QString name = anim.captured(1);
        if (!keyframes.contains(name)) continue;
        Anim a;
        a.durationMs = anim.captured(2).toDouble() * (anim.captured(3) == QLatin1String("s") ? 1000 : 1);
        a.eased = timing(anim.captured(4), a.bezier);
        a.stops = keyframes.value(name);
        motion.byClass.insert(selector.mid(1), a);
    }
    return motion;
}

QString number(double value) { return QString::number(value, 'f', 3); }

}  // namespace

HologramArt::HologramArt(QByteArray bytes) : svg(std::move(bytes)) {
    QXmlStreamReader reader(svg);
    QString css;
    int styleDepth = 0;
    bool root = false, rootIsSvg = false;
    while (!reader.atEnd()) {
        reader.readNext();
        if (reader.isStartElement()) {
            if (!root) {
                root = true;
                rootIsSvg = reader.name() == QLatin1String("svg");
                if (!rootIsSvg) break;
            }
            if (reader.name() == QLatin1String("style")) ++styleDepth;
        } else if (reader.isEndElement()) {
            if (reader.name() == QLatin1String("style") && styleDepth > 0) --styleDepth;
        } else if (reader.isCharacters() && styleDepth > 0) {
            css += reader.text().toString();
        }
    }
    if (reader.hasError() || !rootIsSvg) return;
    motion = std::make_shared<const Motion>(parseCss(css));
    valid = true;
}

QByteArray HologramArt::at(double ms, bool reduce) const {
    if (!valid || reduce || !motion) return svg;
    QXmlStreamReader reader(svg);
    QByteArray out;
    QXmlStreamWriter writer(&out);
    writer.setAutoFormatting(false);
    // Par élément ouvert : vrai si un <g> de translation a été ouvert avant lui (refermé après lui).
    QVector<bool> wrapped;
    while (!reader.atEnd()) {
        reader.readNext();
        switch (reader.tokenType()) {
        case QXmlStreamReader::StartElement: {
            const QXmlStreamAttributes attributes = reader.attributes();
            Values v;
            const bool animated = valuesAt(*motion, attributes.value(QLatin1String("class")).toString(), ms, &v);
            // Opacité et tirets en style inline (il l’emporte sur la classe) ; translation sur un <g> englobant,
            // pour garder la transform propre à l’élément.
            QStringList extra;
            if (animated && !std::isnan(v.opacity)) extra << QStringLiteral("opacity:%1").arg(number(std::clamp(v.opacity, 0., 1.)));
            if (animated && !std::isnan(v.dash)) extra << QStringLiteral("stroke-dashoffset:%1").arg(number(v.dash));
            const bool moves = animated && (!std::isnan(v.tx) || !std::isnan(v.ty));
            if (moves) {
                writer.writeStartElement(QStringLiteral("g"));
                const double tx = std::isnan(v.tx) ? 0 : v.tx, ty = std::isnan(v.ty) ? 0 : v.ty;
                writer.writeAttribute(QStringLiteral("transform"), QStringLiteral("translate(%1 %2)").arg(number(tx), number(ty)));
            }
            writer.writeStartElement(reader.qualifiedName().toString());
            for (const auto &ns : reader.namespaceDeclarations()) {
                if (ns.prefix().isEmpty()) writer.writeDefaultNamespace(ns.namespaceUri().toString());
                else writer.writeNamespace(ns.namespaceUri().toString(), ns.prefix().toString());
            }
            bool styled = false;
            for (const auto &attribute : attributes) {
                QString value = attribute.value().toString();
                const QString name = attribute.qualifiedName().toString();
                if (name == QLatin1String("style") && !extra.isEmpty()) {
                    value = value.trimmed();
                    if (!value.isEmpty() && !value.endsWith(QLatin1Char(';'))) value += QLatin1Char(';');
                    value += extra.join(QLatin1Char(';'));
                    styled = true;
                }
                writer.writeAttribute(name, value);
            }
            if (!extra.isEmpty() && !styled) writer.writeAttribute(QStringLiteral("style"), extra.join(QLatin1Char(';')));
            wrapped.append(moves);
            break;
        }
        case QXmlStreamReader::EndElement:
            writer.writeEndElement();
            if (!wrapped.isEmpty() && wrapped.takeLast()) writer.writeEndElement();
            break;
        case QXmlStreamReader::Characters:
            if (reader.isCDATA()) writer.writeCDATA(reader.text().toString());
            else writer.writeCharacters(reader.text().toString());
            break;
        case QXmlStreamReader::Comment:
            writer.writeComment(reader.text().toString());
            break;
        case QXmlStreamReader::ProcessingInstruction:
            writer.writeProcessingInstruction(reader.processingInstructionTarget().toString(),
                                              reader.processingInstructionData().toString());
            break;
        default:
            break;
        }
    }
    // Un SVG mal formé n’est jamais rendu partiellement : on affiche la source.
    if (reader.hasError()) return svg;
    return out;
}

namespace {

// Position de la réplique qui contient le caractère pos (réplique parlée uniquement), ou null.
const Cue *ownerOf(const QVector<Cue> &cues, qsizetype pos) {
    for (const Cue &c : cues) {
        if (c.spoken && c.offset <= pos && pos < c.offset + c.text.size()) return &c;
    }
    return nullptr;
}

// Temps (ms) de la position pos dans la réplique, réparti sur la parole (même règle que HoloPlan.timeAt).
double timeAt(const Cue &c, qsizetype pos) {
    const double to = c.end;
    const double speechEnd = c.speechEnd > c.start ? c.speechEnd : to;
    const double spoken = std::max(0., std::min(to, speechEnd) - c.start);
    const double length = double(std::max<qsizetype>(1, c.text.size()));
    const double fraction = std::clamp(double(pos - c.offset) / length, 0., 1.);
    return c.start + spoken * fraction;
}

}  // namespace

std::vector<Show> timeline(const std::vector<Placement> &placements, const QVector<Cue> &cues,
                           const std::set<QString> &installed, double minDelayMs) {
    std::vector<Show> out;
    std::map<QString, double> lastShown;
    for (const Placement &p : placements) {
        const Cue *owner = ownerOf(cues, p.from);
        if (!owner || !installed.count(p.id)) continue;
        const double start = timeAt(*owner, p.from);
        const auto last = lastShown.find(p.id);
        if (last != lastShown.end() && start - last->second < minDelayMs) continue;
        const double end = timeAt(*owner, std::min<qsizetype>(p.to, owner->offset + owner->text.size()));
        const double to = std::max(end, start + kMinShowMs);
        if (!out.empty() && out.back().to > start) out.back().to = start;
        out.push_back(Show{p.id, p.title, start, to, {}});
        lastShown[p.id] = start;
    }
    return out;
}

QRectF placementRect(const QRectF &zone, double taille, double x, double y) {
    // Repères du SVG : 480 × 300, ajustés à la zone avec une marge de 4 %, comme HoloPlacement (Android).
    constexpr double kWidth = 480, kHeight = 300, kFit = 0.96;
    const double zw = zone.width(), zh = zone.height();
    const double fit = std::max(0., std::min(zw / kWidth, zh / kHeight) * kFit);
    const double scale = fit * std::clamp(taille, 50., 200.) / 100.;
    const double w = kWidth * scale, h = kHeight * scale;
    const double ox = std::clamp(x, -50., 50.) / 100. * zw, oy = std::clamp(y, -50., 50.) / 100. * zh;
    double cx = zone.left() + zw / 2 + ox, cy = zone.top() + zh / 2 + oy;
    cx = w <= zw ? std::max(zone.left() + w / 2, std::min(zone.right() - w / 2, cx)) : zone.left() + zw / 2;
    cy = h <= zh ? std::max(zone.top() + h / 2, std::min(zone.bottom() - h / 2, cy)) : zone.top() + zh / 2;
    return QRectF(cx - w / 2, cy - h / 2, w, h);
}

}  // namespace lectura::holo
