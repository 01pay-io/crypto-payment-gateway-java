package io.onepay;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A small strict JSON reader and writer, so that the SDK needs no libraries. Numbers are BigDecimal. */
final class Json {
    private static final int MAX_DEPTH = 64;
    private final String s;
    private int i;

    private Json(String s) { this.s = s; }

    static Object parse(String text) {
        Json j = new Json(text);
        Object v = j.value(0);
        j.space();
        if (j.i != text.length()) throw j.bad();
        return v;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> object(String text) {
        Object v = parse(text);
        if (!(v instanceof Map)) throw new IllegalArgumentException("not a JSON object");
        return (Map<String, Object>) v;
    }

    private IllegalArgumentException bad() { return new IllegalArgumentException("bad JSON at " + i); }

    private void space() {
        while (i < s.length() && " \t\r\n".indexOf(s.charAt(i)) >= 0) i++;
    }

    private char next() {
        if (i >= s.length()) throw bad();
        return s.charAt(i);
    }

    private Object value(int depth) {
        if (depth > MAX_DEPTH) throw bad();
        space();
        char c = next();
        if (c == '{') {
            Map<String, Object> m = new LinkedHashMap<>();
            i++;
            space();
            if (next() == '}') { i++; return m; }
            while (true) {
                space();
                String k = string();
                space();
                if (next() != ':') throw bad();
                i++;
                m.put(k, value(depth + 1));
                space();
                char e = next();
                i++;
                if (e == '}') return m;
                if (e != ',') throw bad();
            }
        }
        if (c == '[') {
            List<Object> l = new ArrayList<>();
            i++;
            space();
            if (next() == ']') { i++; return l; }
            while (true) {
                l.add(value(depth + 1));
                space();
                char e = next();
                i++;
                if (e == ']') return l;
                if (e != ',') throw bad();
            }
        }
        if (c == '"') return string();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        return number();
    }

    private BigDecimal number() {
        int from = i;
        if (next() == '-') i++;
        if (next() == '0') i++;
        else digits();
        if (i < s.length() && s.charAt(i) == '.') { i++; digits(); }
        if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
            i++;
            if (next() == '+' || next() == '-') i++;
            int e = i;
            digits();
            if (i - e > 3) throw bad();
        }
        return new BigDecimal(s.substring(from, i));
    }

    private void digits() {
        int from = i;
        while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
        if (i == from) throw bad();
    }

    private String string() {
        if (next() != '"') throw bad();
        i++;
        StringBuilder b = new StringBuilder();
        while (true) {
            char c = next();
            i++;
            if (c == '"') return b.toString();
            if (c < 0x20) throw bad();
            if (c != '\\') { b.append(c); continue; }
            char e = next();
            i++;
            switch (e) {
                case '"': case '\\': case '/': b.append(e); break;
                case 'b': b.append('\b'); break;
                case 'f': b.append('\f'); break;
                case 'n': b.append('\n'); break;
                case 'r': b.append('\r'); break;
                case 't': b.append('\t'); break;
                case 'u':
                    int cp = 0;
                    for (int n = 0; n < 4; n++) {
                        int d = "0123456789abcdef".indexOf(Character.toLowerCase(next()));
                        if (d < 0) throw bad();
                        cp = cp * 16 + d;
                        i++;
                    }
                    b.append((char) cp);
                    break;
                default: throw bad();
            }
        }
    }

    static String write(Object v) {
        StringBuilder b = new StringBuilder();
        write(b, v);
        return b.toString();
    }

    private static void write(StringBuilder b, Object v) {
        if (v == null || v instanceof Boolean) b.append(v);
        else if (v instanceof BigDecimal) b.append(((BigDecimal) v).toPlainString());
        else if (v instanceof Number) b.append(v);
        else if (v instanceof Map) {
            b.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
                if (!first) b.append(',');
                first = false;
                write(b, String.valueOf(e.getKey()));
                b.append(':');
                write(b, e.getValue());
            }
            b.append('}');
        } else if (v instanceof Iterable) {
            b.append('[');
            boolean first = true;
            for (Object x : (Iterable<?>) v) {
                if (!first) b.append(',');
                first = false;
                write(b, x);
            }
            b.append(']');
        } else {
            b.append('"');
            String t = v.toString();
            for (int n = 0; n < t.length(); n++) {
                char c = t.charAt(n);
                if (c == '"' || c == '\\') b.append('\\').append(c);
                else if (c < 0x20 || c == 0x2028 || c == 0x2029 || Character.isSurrogate(c)) b.append(String.format("\\u%04x", (int) c));
                else b.append(c);
            }
            b.append('"');
        }
    }
}
