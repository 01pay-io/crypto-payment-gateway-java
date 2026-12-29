package io.onepay;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public final class Payout extends Data {
    Payout(Map<String, Object> raw) { super(raw); }

    public String id() { return text("id"); }
    /** review, queued, signing, sent, confirmed, failed or rejected. */
    public String status() { return text("status"); }
    public String network() { return text("network"); }
    public String coin() { return text("coin"); }
    public BigDecimal amount() { return number("amount"); }
    public BigDecimal fee() { return number("fee"); }
    public String address() { return text("address"); }
    public String txHash() { return text("tx_hash"); }
    public Instant createdAt() { return time("created_at"); }
}
