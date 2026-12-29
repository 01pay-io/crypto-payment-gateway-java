import io.onepay.OnePay;
import io.onepay.OnePayException;
import io.onepay.Webhook;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Offline: no account, no network. */
public class JavaTest {
    static final String SECRET = "test-secret-not-real", BODY = "{\"id\":\"evt_1\",\"type\":\"invoice.paid\",\"data\":{\"order_id\":\"A-1\"}}";

    static Map<String, String> sign(long time) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder hex = new StringBuilder("v1=");
        for (byte b : mac.doFinal((time + "." + BODY).getBytes(StandardCharsets.UTF_8))) hex.append(String.format("%02x", b));
        return new HashMap<>(Map.of("X-01Pay-Timestamp", String.valueOf(time), "X-01Pay-Event-Id", "evt_1", "X-01Pay-Signature", hex.toString()));
    }

    static void refused(String name, Runnable run) {
        try { run.run(); } catch (OnePayException e) { return; }
        throw new AssertionError(name + " was accepted");
    }

    static Webhook verify(String body, Map<String, String> headers, String secret) { return Webhook.verify(body.getBytes(StandardCharsets.UTF_8), headers::get, secret); }

    public static void main(String[] args) throws Exception {
        long now = System.currentTimeMillis() / 1000;
        Map<String, String> good = sign(now), old = sign(now - 900), other = sign(now);
        other.put("X-01Pay-Event-Id", "evt_2");
        if (!verify(BODY, good, SECRET).type().equals("invoice.paid")) throw new AssertionError("a good webhook");
        refused("a changed body", () -> verify(BODY + " ", good, SECRET));
        refused("an old webhook", () -> verify(BODY, old, SECRET));
        refused("another event id", () -> verify(BODY, other, SECRET));
        refused("no headers", () -> verify(BODY, new HashMap<>(), SECRET));
        refused("an empty secret", () -> verify(BODY, good, ""));
        refused("a malformed key", () -> new OnePay("nope"));
        refused("a path in an id", () -> new OnePay("01p_test_" + "x".repeat(40)).getInvoice("../../admin"));
        System.out.println("ok");
    }
}
