package io.onepay;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** One deposit to a permanent address; also the data of the deposit.received webhook. Credit your customer once per {@link #id()}. */
public final class Deposit extends Data {
    Deposit(Map<String, Object> raw) { super(raw); }

    public String id() { return text("id"); }
    public String customerId() { return text("customer_id"); }
    public String network() { return text("network"); }
    public String networkName() { return text("network_name"); }
    public String coin() { return text("coin"); }
    public String address() { return text("address"); }
    public BigDecimal amount() { return number("amount"); }
    public BigDecimal amountUsd() { return number("amount_usd"); }
    public BigDecimal feeUsd() { return number("fee_usd"); }
    public BigDecimal netUsd() { return number("net_usd"); }
    public List<String> txids() { return texts("txids"); }
    public Instant createdAt() { return time("created_at"); }
}
