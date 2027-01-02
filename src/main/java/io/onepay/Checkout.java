package io.onepay;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class Checkout extends Data {
    Checkout(Map<String, Object> raw) { super(raw); }

    public String id() { return text("id"); }
    public String orderId() { return text("order_id"); }
    /** open, pending, confirming, partial, paid, overpaid, late, expired or underpaid_closed. */
    public String status() { return text("status"); }
    /** Paid in full. "late" and "partial" are not. */
    public boolean isPaid() { return "paid".equals(status()) || "overpaid".equals(status()); }
    public BigDecimal amountUsd() { return number("amount_usd"); }
    /** The order's own price when it was opened in another currency, or null. */
    public BigDecimal priceAmount() { return number("price_amount"); }
    public String priceCurrency() { return text("price_currency"); }
    /** Dollars for one unit of that currency, fixed when the order was opened. */
    public BigDecimal priceRate() { return number("price_rate"); }
    public String description() { return text("description"); }
    public List<String> coins() { return texts("coins"); }
    public boolean canChangeCoin() { return flag("can_change_coin"); }
    /** Send the buyer here. */
    public String payUrl() { return text("pay_url"); }
    public Instant expiresAt() { return time("expires_at"); }
    public Instant createdAt() { return time("created_at"); }
    public boolean isTest() { return flag("test"); }

    /** The invoice for the coin the buyer picked, or null while none is picked. */
    @SuppressWarnings("unchecked")
    public Invoice invoice() { Object v = raw().get("invoice"); return v instanceof Map ? new Invoice((Map<String, Object>) v) : null; }
}
