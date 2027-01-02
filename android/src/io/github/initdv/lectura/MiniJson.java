package io.github.initdv.lectura;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lecteur JSON minimal (objets, tableaux, chaînes, nombres, booléens, null), sans dépendance :
 * fonctionne à l’identique sur Android et sur le JDK seul (contrôles hôte).
 * Valeurs : Map&lt;String,Object&gt;, List&lt;Object&gt;, String, Double, Boolean, null.
 */
final class MiniJson {
    private final String s;
    private int i;

    private MiniJson(String s) { this.s = s; }

    static Object parse(String text) {
        MiniJson p = new MiniJson(text);
        p.ws();
        Object v = p.value();
        p.ws();
        if (p.i != p.s.length()) throw new IllegalArgumentException("JSON : texte après la valeur à " + p.i);
        return v;
    }

    private void ws() {
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') i++; else break;
        }
    }

    private Object value() {
        if (i >= s.length()) throw new IllegalArgumentException("JSON : fin inattendue");
        char c = s.charAt(i);
        switch (c) {
            case '{': return object();
            case '[': return array();
            case '"': return string();
            case 't': expect("true"); return Boolean.TRUE;
            case 'f': expect("false"); return Boolean.FALSE;
            case 'n': expect("null"); return null;
            default: return number();
        }
    }

    private void expect(String word) {
        if (!s.startsWith(word, i)) throw new IllegalArgumentException("JSON : attendu " + word + " à " + i);
        i += word.length();
    }

    private Map<String, Object> object() {
        Map<String, Object> out = new LinkedHashMap<>();
        i++;
        ws();
        if (peek() == '}') { i++; return out; }
        while (true) {
            ws();
            String key = string();
            ws();
            if (peek() != ':') throw new IllegalArgumentException("JSON : ':' attendu à " + i);
            i++;
            ws();
            out.put(key, value());
            ws();
            char c = next();
            if (c == '}') return out;
            if (c != ',') throw new IllegalArgumentException("JSON : ',' ou '}' attendu à " + (i - 1));
        }
    }

    private List<Object> array() {
        List<Object> out = new ArrayList<>();
        i++;
        ws();
        if (peek() == ']') { i++; return out; }
        while (true) {
            ws();
            out.add(value());
            ws();
            char c = next();
            if (c == ']') return out;
            if (c != ',') throw new IllegalArgumentException("JSON : ',' ou ']' attendu à " + (i - 1));
        }
    }

    private String string() {
        if (peek() != '"') throw new IllegalArgumentException("JSON : chaîne attendue à " + i);
        i++;
        StringBuilder b = new StringBuilder();
        while (true) {
            char c = next();
            if (c == '"') return b.toString();
            if (c != '\\') { b.append(c); continue; }
            char e = next();
            switch (e) {
                case '"': b.append('"'); break;
                case '\\': b.append('\\'); break;
                case '/': b.append('/'); break;
                case 'b': b.append('\b'); break;
                case 'f': b.append('\f'); break;
                case 'n': b.append('\n'); break;
                case 'r': b.append('\r'); break;
                case 't': b.append('\t'); break;
                case 'u':
                    if (i + 4 > s.length()) throw new IllegalArgumentException("JSON : \\u incomplet");
                    b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    i += 4;
                    break;
                default: throw new IllegalArgumentException("JSON : échappement inconnu à " + (i - 1));
            }
        }
    }

    private Double number() {
        int start = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (start == i) throw new IllegalArgumentException("JSON : valeur inattendue à " + i);
        return Double.valueOf(s.substring(start, i));
    }

    private char peek() {
        if (i >= s.length()) throw new IllegalArgumentException("JSON : fin inattendue");
        return s.charAt(i);
    }

    private char next() {
        char c = peek();
        i++;
        return c;
    }
}
