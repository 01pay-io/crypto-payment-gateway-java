package io.onepay;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public final class Invoice extends Data {
    Invoice(Map<String, Object> raw) { super(raw); }

    public String id() { return text("id"); }
    public String orderId() { return text("order_id"); }
    public String checkoutId() { return text("checkout_id"); }
    /** pending, partial, paid, overpaid, late, expired or underpaid_closed. */
    public String status() { return text("status"); }
    /** Paid in full. "late" and "partial" are not. */
    public boolean isPaid() { return "paid".equals(status()) || "overpaid".equals(status()); }
    public BigDecimal amountUsd() { return number("amount_usd"); }
    /** The order's own price when it was opened in another currency, or null. */
    public BigDecimal priceAmount() { return number("price_amount"); }
    public String priceCurrency() { return text("price_currency"); }
    /** Dollars for one unit of that currency, fixed when the order was opened. */
    public BigDecimal priceRate() { return number("price_rate"); }
    public String network() { return text("network"); }
    public String networkName() { return text("network_name"); }
    public String coin() { return text("coin"); }
    public String ticker() { return text("ticker"); }
    /** What the buyer must send, in the coin. Show it exactly as it is. */
    public String amount() { return text("amount"); }
    public String received() { return text("received"); }
    /** Seen on the network, not confirmed yet. */
    public String seen() { return text("seen"); }
    public String address() { return text("address"); }
    /** If set, the buyer must add it to the transfer. */
    public String memo() { return text("memo"); }
    public String memoName() { return text("memo_name"); }
    public String payUrl() { return text("pay_url"); }
    public Instant expiresAt() { return time("expires_at"); }
    public Instant paidAt() { return time("paid_at"); }
    public Instant createdAt() { return time("created_at"); }
    public boolean isTest() { return flag("test"); }
    /** In the invoice.paid webhook only. */
    public BigDecimal creditedUsd() { return number("credited_usd"); }
    /** In the invoice.paid webhook only. */
    public BigDecimal feeUsd() { return number("fee_usd"); }
    /** In the invoice.paid webhook only. */
    public BigDecimal netUsd() { return number("net_usd"); }
}
