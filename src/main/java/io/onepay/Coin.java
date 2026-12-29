package io.onepay;

import java.math.BigDecimal;
import java.util.Map;

public final class Coin extends Data {
    Coin(Map<String, Object> raw) { super(raw); }

    /** Pass it as the network. */
    public String chain() { return text("chain"); }
    /** The name to show, for example "BNB Chain". */
    public String networkName() { return text("network"); }
    /** Pass it as the coin. */
    public String ticker() { return text("ticker"); }
    /** The coin to show, for example "USDT". */
    public String coin() { return text("coin"); }
    public BigDecimal minUsd() { return number("minUsd"); }
    /** Set on networks where the buyer must add a code to the transfer. */
    public String memo() { return text("memo"); }
}
