package io.onepay;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What to open a checkout for. The buyer picks the coin on the 01Pay page. */
public final class CheckoutParams {
    final Map<String, Object> body = new LinkedHashMap<>();

    public CheckoutParams(String orderId, BigDecimal amountUsd) {
        body.put("order_id", orderId);
        body.put("amount_usd", amountUsd);
    }

    /** @param amountUsd for example "49.90" */
    public CheckoutParams(String orderId, String amountUsd) { this(orderId, new BigDecimal(amountUsd)); }

    /** A price in your shop's own currency, for example 1000 "CZK". It is turned into dollars once, when the checkout is opened. */
    public CheckoutParams(String orderId, BigDecimal priceAmount, String priceCurrency) {
        body.put("order_id", orderId);
        body.put("price_amount", priceAmount);
        body.put("price_currency", priceCurrency);
    }

    /** @param priceAmount for example "1000" */
    public CheckoutParams(String orderId, String priceAmount, String priceCurrency) { this(orderId, new BigDecimal(priceAmount), priceCurrency); }

    public CheckoutParams description(String v) { return put("description", v); }
    /** Offer only these coins, "network:ticker", for example "tron:trc20/usdt". Every coin that is on by default. */
    public CheckoutParams coins(List<String> v) { return put("coins", v); }
    public CheckoutParams successUrl(String v) { return put("success_url", v); }
    public CheckoutParams cancelUrl(String v) { return put("cancel_url", v); }
    public CheckoutParams callbackUrl(String v) { return put("callback_url", v); }

    private CheckoutParams put(String k, Object v) {
        if (v == null) body.remove(k); else body.put(k, v);
        return this;
    }
}
