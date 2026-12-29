package io.onepay;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class Balances extends Data {
    Balances(Map<String, Object> raw) { super(raw); }

    public List<Balance> items() { return list("items", Balance::new); }
    /** The coins and networks you can withdraw in. */
    public List<WithdrawOption> withdraw() { return list("withdraw", WithdrawOption::new); }

    public static final class Balance extends Data {
        Balance(Map<String, Object> raw) { super(raw); }
        public String currency() { return text("currency"); }
        public BigDecimal amount() { return number("amount"); }
    }

    public static final class WithdrawOption extends Data {
        WithdrawOption(Map<String, Object> raw) { super(raw); }
        public String network() { return text("network"); }
        public String coin() { return text("coin"); }
        public BigDecimal feeUsd() { return number("fee_usd"); }
        public BigDecimal minUsd() { return number("min_usd"); }
    }
}
