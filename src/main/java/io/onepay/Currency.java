package io.onepay;

import java.math.BigDecimal;
import java.util.Map;

/** A currency a price may be in. */
public final class Currency extends Data {
    Currency(Map<String, Object> raw) { super(raw); }

    /** "EUR" */
    public String code() { return text("currency"); }
    /** Dollars for one unit. */
    public BigDecimal usd() { return number("usd"); }
}
