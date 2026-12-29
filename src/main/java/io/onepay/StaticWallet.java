package io.onepay;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Permanent deposit addresses of one customer. */
public final class StaticWallet extends Data {
    StaticWallet(Map<String, Object> raw) { super(raw); }

    public String customerId() { return text("customer_id"); }
    public Instant createdAt() { return time("created_at"); }
    public List<Address> addresses() { return list("addresses", Address::new); }

    public static final class Address extends Data {
        Address(Map<String, Object> raw) { super(raw); }
        public String network() { return text("network"); }
        public String networkName() { return text("network_name"); }
        public String address() { return text("address"); }
        public List<String> coins() { return texts("coins"); }
        public BigDecimal minAmountUsd() { return number("min_amount_usd"); }
    }
}
