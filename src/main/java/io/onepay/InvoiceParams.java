package io.onepay;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** An invoice in a coin chosen up front: {@link Coin#chain()} and {@link Coin#ticker()}. */
public final class InvoiceParams {
    final Map<String, Object> body = new LinkedHashMap<>();

    public InvoiceParams(String orderId, BigDecimal amountUsd, String network, String coin) {
        body.put("order_id", orderId);
        body.put("amount_usd", amountUsd);
        body.put("network", network);
        body.put("coin", coin);
    }

    /** @param amountUsd for example "49.90" */
    public InvoiceParams(String orderId, String amountUsd, String network, String coin) { this(orderId, new BigDecimal(amountUsd), network, coin); }

    /** A price in your shop's own currency, for example 1000 "CZK". It is turned into dollars once, when the invoice is opened. */
    public InvoiceParams(String orderId, BigDecimal priceAmount, String priceCurrency, String network, String coin) {
        body.put("order_id", orderId);
        body.put("price_amount", priceAmount);
        body.put("price_currency", priceCurrency);
        body.put("network", network);
        body.put("coin", coin);
    }

    /** @param priceAmount for example "1000" */
    public InvoiceParams(String orderId, String priceAmount, String priceCurrency, String network, String coin) { this(orderId, new BigDecimal(priceAmount), priceCurrency, network, coin); }

    public InvoiceParams description(String v) { return put("description", v); }
    public InvoiceParams successUrl(String v) { return put("success_url", v); }
    public InvoiceParams callbackUrl(String v) { return put("callback_url", v); }

    private InvoiceParams put(String k, Object v) {
        if (v == null) body.remove(k); else body.put(k, v);
        return this;
    }
}
