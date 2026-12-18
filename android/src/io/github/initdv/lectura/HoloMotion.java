package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Animations CSS des hologrammes de l’Atlas : lit les @keyframes et les règles .atlas-motion, puis calcule
 * l’état de chaque élément à un instant donné. Pur Java (pas d’Android) : testé sur la JVM.
 * Propriétés gérées : opacity, translateX, translateY, stroke-dashoffset. Le reste est ignoré.
 */
final class HoloMotion {
    /** Valeurs animées d’un élément à un instant donné. NaN = propriété non animée. */
    static final class Values {
        double opacity = Double.NaN, tx = Double.NaN, ty = Double.NaN, dashoffset = Double.NaN;
    }

    private static final class Stop {
        final double at;
        final Map<String, Double> values = new HashMap<>();
        Stop(double at) { this.at = at; }
    }

    private static final class Animation {
        final String name;
        final double durationMs;
        final double[] bezier;
        final List<Stop> stops = new ArrayList<>();
        Animation(String name, double durationMs, double[] bezier) {
            this.name = name;
            this.durationMs = durationMs;
            this.bezier = bezier;
        }
    }

    private static final Pattern RULE = Pattern.compile("([^{}]+)\\{([^{}]*)\\}");
    private static final Pattern ANIMATION = Pattern.compile(
        "animation\\s*:\\s*([\\w-]+)\\s+([\\d.]+)(ms|s)\\s+(linear|ease-in-out|ease-in|ease-out|ease)\\s+infinite");
    private static final Pattern TRANSLATE_X = Pattern.compile("translateX\\(\\s*(-?[\\d.]+)(?:px)?\\s*\\)");
    private static final Pattern TRANSLATE_Y = Pattern.compile("translateY\\(\\s*(-?[\\d.]+)(?:px)?\\s*\\)");
    private static final Pattern OPACITY = Pattern.compile("opacity\\s*:\\s*(-?[\\d.]+)");
    private static final Pattern DASHOFFSET = Pattern.compile("stroke-dashoffset\\s*:\\s*(-?[\\d.]+)");

    private final Map<String, Animation> byClass = new HashMap<>();

    private HoloMotion() {}

    /** Lit les balises style d’un SVG complet. */
    static HoloMotion fromSvg(String svg) {
        Matcher m = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL).matcher(svg);
        StringBuilder css = new StringBuilder();
        while (m.find()) css.append(m.group(1));
        return parse(css.toString());
    }

    /** Lit le CSS d’un SVG (contenu des balises style). */
    static HoloMotion parse(String css) {
        HoloMotion motion = new HoloMotion();
        Map<String, Map<String, Stop>> keyframes = new HashMap<>();
        // @keyframes name { stops } : parcours avec comptage des accolades.
        int i = 0;
        while ((i = css.indexOf("@keyframes", i)) >= 0) {
            int open = css.indexOf('{', i);
            if (open < 0) break;
            String name = css.substring(i + "@keyframes".length(), open).trim();
            int depth = 0, end = open;
            for (; end < css.length(); end++) {
                char ch = css.charAt(end);
                if (ch == '{') depth++;
                else if (ch == '}' && --depth == 0) break;
            }
            String body = css.substring(open + 1, Math.min(end, css.length()));
            keyframes.put(name, parseStops(body));
            i = end;
        }
        // Règles .atlas-motion et .atlas-motion.X : animation + durée + fonction de temps.
        Matcher rule = RULE.matcher(css.replaceAll("@keyframes[^{]*\\{(?:[^{}]*\\{[^{}]*\\})*[^{}]*\\}", ""));
        while (rule.find()) {
            String selector = rule.group(1).trim();
            if (!selector.matches("\\.atlas-motion(\\.[\\w-]+)?")) continue;
            Matcher anim = ANIMATION.matcher(rule.group(2));
            if (!anim.find()) continue;
            double duration = Double.parseDouble(anim.group(2)) * ("s".equals(anim.group(3)) ? 1000 : 1);
            double[] bezier = bezierOf(anim.group(4));
            Animation a = new Animation(anim.group(1), duration, bezier);
            Map<String, Stop> stops = keyframes.get(a.name);
            if (stops == null) continue;
            a.stops.addAll(stops.values());
            a.stops.sort((x, y) -> Double.compare(x.at, y.at));
            motion.byClass.put(selector.substring(1), a);
        }
        return motion;
    }

    private static Map<String, Stop> parseStops(String body) {
        Map<String, Stop> out = new HashMap<>();
        Matcher m = RULE.matcher(body);
        while (m.find()) {
            Map<String, Double> values = declarations(m.group(2));
            for (String key : m.group(1).split(",")) {
                String k = key.trim();
                double at = "from".equals(k) ? 0 : "to".equals(k) ? 100 : k.endsWith("%") ? Double.parseDouble(k.substring(0, k.length() - 1)) : Double.NaN;
                if (Double.isNaN(at)) continue;
                Stop stop = out.computeIfAbsent(String.valueOf(at), s -> new Stop(at));
                stop.values.putAll(values);
            }
        }
        return out;
    }

    private static Map<String, Double> declarations(String text) {
        Map<String, Double> out = new HashMap<>();
        Matcher m = OPACITY.matcher(text);
        if (m.find()) out.put("opacity", Double.parseDouble(m.group(1)));
        m = TRANSLATE_X.matcher(text);
        if (m.find()) out.put("tx", Double.parseDouble(m.group(1)));
        m = TRANSLATE_Y.matcher(text);
        if (m.find()) out.put("ty", Double.parseDouble(m.group(1)));
        m = DASHOFFSET.matcher(text);
        if (m.find()) out.put("dashoffset", Double.parseDouble(m.group(1)));
        return out;
    }

    /** Vrai si l’élément (attribut class) porte une animation. */
    boolean animates(String classes) {
        return resolve(classes) != null;
    }

    /** Animation de l’élément : la règle la plus spécifique (.atlas-motion.X) l’emporte sur .atlas-motion. */
    private Animation resolve(String classes) {
        if (classes == null || !classes.contains("atlas-motion")) return null;
        Animation specific = null;
        for (String c : classes.trim().split("\\s+")) {
            if (c.isEmpty() || c.equals("atlas-motion")) continue;
            Animation a = byClass.get("atlas-motion." + c);
            if (a != null) specific = a;
        }
        return specific != null ? specific : byClass.get("atlas-motion");
    }

    /** Valeurs de l’élément à {@code ms} millisecondes depuis le début de l’animation ; null si non animé. */
    Values at(String classes, double ms) {
        Animation a = resolve(classes);
        if (a == null || a.stops.isEmpty() || a.durationMs <= 0) return null;
        double phase = ((ms % a.durationMs) + a.durationMs) % a.durationMs / a.durationMs;
        Values v = new Values();
        v.opacity = value(a, "opacity", phase);
        v.tx = value(a, "tx", phase);
        v.ty = value(a, "ty", phase);
        v.dashoffset = value(a, "dashoffset", phase);
        return v;
    }

    /** Valeur d’une propriété : interpolation entre les images clés qui la définissent, avec la fonction de temps. */
    private static double value(Animation a, String prop, double phase) {
        Stop before = null, after = null;
        double beforeValue = Double.NaN, afterValue = Double.NaN;
        Stop first = null, last = null;
        for (Stop s : a.stops) {
            if (!s.values.containsKey(prop)) continue;
            if (first == null) first = s;
            last = s;
        }
        if (first == null) return Double.NaN;
        double p = phase * 100;
        if (p <= first.at) return first.values.get(prop);
        if (p >= last.at) return last.values.get(prop);
        for (Stop s : a.stops) {
            if (!s.values.containsKey(prop)) continue;
            if (s.at <= p) { before = s; beforeValue = s.values.get(prop); }
            if (s.at >= p && after == null) { after = s; afterValue = s.values.get(prop); }
        }
        if (before == null || after == null || after.at == before.at) return beforeValue;
        double u = (p - before.at) / (after.at - before.at);
        u = ease(a.bezier, u);
        return beforeValue + (afterValue - beforeValue) * u;
    }

    private static double[] bezierOf(String timing) {
        switch (timing) {
            case "ease-in-out": return new double[] {0.42, 0, 0.58, 1};
            case "ease-in": return new double[] {0.42, 0, 1, 1};
            case "ease-out": return new double[] {0, 0, 0.58, 1};
            case "ease": return new double[] {0.25, 0.1, 0.25, 1};
            default: return null; // linear
        }
    }

    /** Fonction de temps CSS cubic-bezier(x1, y1, x2, y2) : résolution de x par dichotomie, puis lecture de y. */
    static double ease(double[] b, double x) {
        if (b == null) return x;
        double lo = 0, hi = 1, t = x;
        for (int i = 0; i < 40; i++) {
            t = (lo + hi) / 2;
            double bx = bezier(b[0], b[2], t);
            if (bx < x) lo = t; else hi = t;
        }
        return bezier(b[1], b[3], (lo + hi) / 2);
    }

    private static double bezier(double p1, double p2, double t) {
        double mt = 1 - t;
        return 3 * mt * mt * t * p1 + 3 * mt * t * t * p2 + t * t * t;
    }
}
