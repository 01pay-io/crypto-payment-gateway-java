package io.onepay;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/**
 * 01Pay API client for Java 11+ and Kotlin. No libraries needed. Create one and share it: it is thread-safe.
 *
 * <p>Safe by default: HTTPS only (except localhost), no redirects, 20 s timeout, responses capped at 1 MB,
 * ids checked before they go into a URL. Every call waits for the answer: on a game server run it off the main thread.
 */
public final class OnePay {
    public static final String VERSION = "1.7.0";
    public static final String DEFAULT_URL = "https://app.01pay.io";
    private static final int MAX_BYTES = 1 << 20;
    private static final Pattern KEY = Pattern.compile("(?:01p|cg)_(live|test)_[A-Za-z0-9_-]{40}");
    private static final Pattern ID = Pattern.compile("(?:inv|chk|po|pay|wl)_[A-Za-z0-9]{6,40}|c[a-z0-9]{20,30}");
    private static final Pattern IDEMPOTENCY = Pattern.compile("[A-Za-z0-9_-]{8,64}");
    private static final Pattern USD = Pattern.compile("[0-9]+(\\.[0-9]{1,2})?");

    private final String key;
    private final String base;
    private final Duration timeout;
    private final HttpClient http;

    /** @param apiKey 01p_live_… or 01p_test_… */
    public OnePay(String apiKey) { this(apiKey, DEFAULT_URL); }

    public OnePay(String apiKey, String baseUrl) { this(apiKey, baseUrl, Duration.ofSeconds(20)); }

    public OnePay(String apiKey, String baseUrl, Duration timeout) {
        if (apiKey == null || !KEY.matcher(apiKey).matches()) throw new OnePayException("Malformed API key: expected 01p_live_… or 01p_test_….");
        URI u;
        try { u = URI.create(baseUrl); } catch (RuntimeException e) { throw new OnePayException("baseUrl is not a URL."); }
        String h = u.getHost();
        if (h == null || u.getScheme() == null) throw new OnePayException("baseUrl is not a URL.");
        boolean local = h.equals("localhost") || h.equals("127.0.0.1") || h.equals("[::1]");
        if (!u.getScheme().equals("https") && !(local && u.getScheme().equals("http"))) throw new OnePayException("baseUrl must be https://");
        if (u.getRawUserInfo() != null || u.getRawQuery() != null || u.getRawFragment() != null || !(u.getRawPath().isEmpty() || u.getRawPath().equals("/"))) throw new OnePayException("baseUrl must be a plain origin.");
        this.key = apiKey;
        this.base = u.getScheme() + "://" + h + (u.getPort() < 0 ? "" : ":" + u.getPort());
        this.timeout = timeout;
        this.http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(10)).build();
    }

    // ── coins ──

    public List<Coin> coins() { return get("/v1/coins").list("items", Coin::new); }

    /** The currencies a price may be in now. */
    public List<Currency> currencies() { return get("/v1/currencies").list("items", Currency::new); }

    // ── hosted checkout: send the buyer to payUrl() ──

    /** Open a checkout. The same order id returns the same checkout. */
    public Checkout createCheckout(CheckoutParams p) { return new Checkout(call("POST", "/v1/checkouts", p.body, null)); }

    public Checkout getCheckout(String id) { return new Checkout(get("/v1/checkouts/" + id(id)).raw()); }

    /** H2H: open the invoice for the coin the buyer picked on your own page. */
    public Invoice pickCoin(String checkoutId, String network, String coin) {
        return new Invoice(call("POST", "/v1/checkouts/" + id(checkoutId) + "/coin", map("network", network, "coin", coin), null));
    }

    // ── invoices (H2H with the coin chosen up front) ──

    public Invoice createInvoice(InvoiceParams p) { return new Invoice(call("POST", "/v1/invoices", p.body, null)); }

    public Invoice getInvoice(String id) { return new Invoice(get("/v1/invoices/" + id(id)).raw()); }

    /** The latest invoices. Pass null for a filter you do not need. */
    public List<Invoice> listInvoices(String orderId, String status, Integer limit) {
        return get("/v1/invoices" + query("order_id", orderId, "status", status, "limit", limit)).list("items", Invoice::new);
    }

    // ── permanent deposit addresses: one per customer, every deposit credited ──

    /** The customer's address on a network (tron, or evm for all EVM networks); always the same for the same customer. */
    public StaticWallet staticWallet(String customerId, String network) {
        return new StaticWallet(call("POST", "/v1/static-wallets", map("customer_id", customerId, "network", network), null));
    }

    public StaticWallet getStaticWallet(String customerId) {
        if (customerId == null || customerId.isEmpty()) throw new OnePayException("customerId is empty.");
        return new StaticWallet(get("/v1/static-wallets" + query("customer_id", customerId)).raw());
    }

    /** The latest deposits. Pass null for a filter you do not need. */
    public List<Deposit> staticDeposits(String customerId, Integer limit, Instant before) {
        return get("/v1/static-wallets/deposits" + query("customer_id", customerId, "limit", limit, "before", before)).list("items", Deposit::new);
    }

    // ── balance and withdrawals ──

    public Balances balances() { return new Balances(get("/v1/balances").raw()); }

    public List<PayoutAddress> addresses() { return get("/v1/addresses").list("items", PayoutAddress::new); }

    /**
     * Withdraw to one of your whitelisted addresses.
     *
     * @param amountUsd      for example "125.50"
     * @param idempotencyKey reuse the same one when you retry
     * @param coin           USDT, USDC or null
     */
    public Payout createPayout(String addressId, String amountUsd, String idempotencyKey, String coin) {
        if (idempotencyKey == null || !IDEMPOTENCY.matcher(idempotencyKey).matches()) throw new OnePayException("idempotencyKey: 8–64 letters, digits, - or _.");
        if (amountUsd == null || !USD.matcher(amountUsd).matches()) throw new OnePayException("amountUsd: a string like \"125.50\".");
        return new Payout(call("POST", "/v1/payouts", map("address_id", addressId, "amount_usd", amountUsd, "coin", coin), idempotencyKey));
    }

    public Payout getPayout(String id) { return new Payout(get("/v1/payouts/" + id(id)).raw()); }

    // ── inside ──

    private static String id(String id) {
        if (id == null || !ID.matcher(id).matches()) throw new OnePayException("Malformed id.");
        return id;
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) if (kv[i + 1] != null) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static String query(Object... kv) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Object> e : map(kv).entrySet())
            b.append(b.length() == 0 ? '?' : '&').append(e.getKey()).append('=').append(URLEncoder.encode(e.getValue().toString(), StandardCharsets.UTF_8));
        return b.toString();
    }

    private Data get(String path) { return new Data.Any(call("GET", path, null, null)); }

    private Map<String, Object> call(String method, String path, Map<String, Object> body, String idempotencyKey) {
        HttpRequest.Builder r = HttpRequest.newBuilder(URI.create(base + path)).timeout(timeout)
            .header("Authorization", "Bearer " + key).header("Accept", "application/json").header("User-Agent", "01pay-java/" + VERSION);
        if (body != null) r.header("Content-Type", "application/json");
        if (idempotencyKey != null) r.header("Idempotency-Key", idempotencyKey);
        r.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(Json.write(body)));

        Capped answer = new Capped();
        CompletableFuture<HttpResponse<byte[]>> sent = http.sendAsync(r.build(), info -> answer);
        HttpResponse<byte[]> res;
        try { res = sent.get(timeout.toMillis(), TimeUnit.MILLISECONDS); }
        catch (TimeoutException e) { sent.cancel(true); answer.stop(); throw new OnePayException("Network error: the request timed out.", 0, null, e); }
        catch (InterruptedException e) { sent.cancel(true); answer.stop(); Thread.currentThread().interrupt(); throw new OnePayException("Interrupted.", 0, null, e); }
        catch (ExecutionException e) { throw new OnePayException("Network error: " + e.getCause(), 0, null, e.getCause()); }

        int status = res.statusCode();
        Map<String, Object> data = null;
        try { data = Json.object(new String(res.body(), StandardCharsets.UTF_8)); } catch (IllegalArgumentException e) { /* handled below */ }
        if (status >= 400) {
            Object message = data == null ? null : data.get("message");
            Object code = data == null ? null : data.get("error");
            throw new OnePayException(message == null ? "HTTP " + status : message.toString(), status, code == null ? null : code.toString(), null);
        }
        if (status >= 300) throw new OnePayException("Redirects are not followed.", status, null, null);
        if (data == null) throw new OnePayException("Response is not JSON.", status, null, null);
        return data;
    }

    /** Reads the answer into memory and gives up past the cap. */
    private static final class Capped implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> done = new CompletableFuture<>();
        private final ByteArrayOutputStream buf = new ByteArrayOutputStream();
        private Flow.Subscription sub;
        private boolean stopped;

        @Override public CompletionStage<byte[]> getBody() { return done; }
        @Override public synchronized void onSubscribe(Flow.Subscription s) {
            sub = s;
            if (stopped) s.cancel(); else s.request(Long.MAX_VALUE);
        }
        /** Nobody waits for the answer any more: close the connection (Java 11 does not do it by itself). */
        synchronized void stop() {
            stopped = true;
            if (sub != null) sub.cancel();
        }
        @Override public void onNext(List<ByteBuffer> parts) {
            for (ByteBuffer p : parts) {
                if (buf.size() + p.remaining() > MAX_BYTES) { sub.cancel(); done.completeExceptionally(new java.io.IOException("the response is too large")); return; }
                byte[] b = new byte[p.remaining()];
                p.get(b);
                buf.write(b, 0, b.length);
            }
        }
        @Override public void onError(Throwable t) { done.completeExceptionally(t); }
        @Override public void onComplete() { done.complete(buf.toByteArray()); }
    }
}
