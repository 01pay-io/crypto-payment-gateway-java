package io.onepay;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Map;
import java.util.function.Function;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** A webhook whose signature has been checked. Get one with {@link #verify}. */
public final class Webhook extends Data {
    private Webhook(Map<String, Object> raw) { super(raw); }

    /** Store it and ignore an id you have already handled. */
    public String id() { return text("id"); }
    /** For example "invoice.paid". */
    public String type() { return text("type"); }
    /** The invoice of an invoice.* event. */
    public Invoice invoice() { return new Invoice(data("invoice.")); }
    /** The deposit of a deposit.received event. */
    public Deposit deposit() { return new Deposit(data("deposit.")); }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(String prefix) {
        Object d = raw().get("data");
        if (type() == null || !type().startsWith(prefix) || !(d instanceof Map)) throw new OnePayException("Webhook: " + type() + " carries no such data.");
        return (Map<String, Object>) d;
    }

    /** {@link #verify(byte[], Function, String, long)} with a window of 5 minutes. */
    public static Webhook verify(byte[] rawBody, Function<String, String> header, String secret) { return verify(rawBody, header, secret, 300); }

    /**
     * Check a webhook and return its event, or throw {@link OnePayException}: answer 401 then.
     *
     * @param rawBody the request body, byte for byte, before any JSON parsing
     * @param header  gives a header by name: {@code request::getHeader}
     * @param secret  the webhook secret from the dashboard
     */
    public static Webhook verify(byte[] rawBody, Function<String, String> header, String secret, long toleranceSeconds) {
        if (secret == null || secret.isEmpty()) throw new OnePayException("Webhook: the secret is empty.");
        String ts = header.apply("X-01Pay-Timestamp");
        String sig = header.apply("X-01Pay-Signature");
        if (ts == null || !ts.matches("[0-9]{9,12}") || sig == null || !sig.startsWith("v1=")) throw new OnePayException("Webhook: missing signature headers.");
        if (Math.abs(System.currentTimeMillis() / 1000 - Long.parseLong(ts)) > toleranceSeconds) throw new OnePayException("Webhook: timestamp outside the allowed window.");
        StringBuilder want = new StringBuilder("v1=");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((ts + ".").getBytes(StandardCharsets.UTF_8));
            for (byte b : mac.doFinal(rawBody)) want.append(Character.forDigit((b >> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        } catch (GeneralSecurityException e) {
            throw new OnePayException("Webhook: HMAC-SHA256 is not available.", 0, null, e);
        }
        if (!MessageDigest.isEqual(want.toString().getBytes(StandardCharsets.UTF_8), sig.getBytes(StandardCharsets.UTF_8))) throw new OnePayException("Webhook: bad signature.");
        Webhook ev;
        try { ev = new Webhook(Json.object(new String(rawBody, StandardCharsets.UTF_8))); }
        catch (IllegalArgumentException e) { throw new OnePayException("Webhook: the body is not JSON.", 0, null, e); }
        if (ev.id() == null || !ev.id().equals(header.apply("X-01Pay-Event-Id"))) throw new OnePayException("Webhook: event id mismatch.");
        return ev;
    }
}
