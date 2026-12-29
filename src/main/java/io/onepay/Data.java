package io.onepay;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Base of every answer: the usual fields have methods, {@link #raw()} has everything the API sent. */
public abstract class Data {
    private final Map<String, Object> raw;

    Data(Map<String, Object> raw) { this.raw = Collections.unmodifiableMap(raw); }

    /** The whole JSON object. Numbers are BigDecimal, objects are Map, arrays are List. */
    public final Map<String, Object> raw() { return raw; }

    @Override public final String toString() { return getClass().getSimpleName() + Json.write(raw); }

    final String text(String k) { Object v = raw.get(k); return v == null ? null : v.toString(); }
    final boolean flag(String k) { return Boolean.TRUE.equals(raw.get(k)); }

    final BigDecimal number(String k) {
        Object v = raw.get(k);
        try { return v == null ? null : v instanceof BigDecimal ? (BigDecimal) v : new BigDecimal(v.toString()); }
        catch (NumberFormatException e) { throw new OnePayException("Unexpected answer: " + k + " is not a number."); }
    }

    final Instant time(String k) {
        try { return raw.get(k) == null ? null : Instant.parse(raw.get(k).toString()); }
        catch (DateTimeParseException e) { throw new OnePayException("Unexpected answer: " + k + " is not a time."); }
    }

    final List<String> texts(String k) {
        List<String> out = new ArrayList<>();
        if (raw.get(k) instanceof List) for (Object x : (List<?>) raw.get(k)) out.add(String.valueOf(x));
        return Collections.unmodifiableList(out);
    }

    @SuppressWarnings("unchecked")
    final <T> List<T> list(String k, Function<Map<String, Object>, T> make) {
        List<T> out = new ArrayList<>();
        if (raw.get(k) instanceof List) for (Object x : (List<?>) raw.get(k)) if (x instanceof Map) out.add(make.apply((Map<String, Object>) x));
        return Collections.unmodifiableList(out);
    }

    /** Any object of the answer, for lists. */
    static final class Any extends Data { Any(Map<String, Object> raw) { super(raw); } }
}
