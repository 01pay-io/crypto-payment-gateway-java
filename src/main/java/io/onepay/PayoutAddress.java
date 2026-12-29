package io.onepay;

import java.time.Instant;
import java.util.Map;

/** An address of your whitelist. */
public final class PayoutAddress extends Data {
    PayoutAddress(Map<String, Object> raw) { super(raw); }

    public String id() { return text("id"); }
    public String network() { return text("network"); }
    public String address() { return text("address"); }
    public String label() { return text("label"); }
    public Instant usableAt() { return time("usable_at"); }
}
