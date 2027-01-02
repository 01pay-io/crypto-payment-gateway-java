[![Crypto payment gateway SDK for Java and Kotlin by 01Pay](.github/banner.png)](https://01pay.io)

# Crypto payment gateway SDK for Java and Kotlin

Accept USDT, USDC, Bitcoin, Ethereum, Solana and other coins from Java or Kotlin. The SDK opens a payment page or an invoice in a chosen coin and checks signed webhooks. Java 11+, no dependencies, works in Spring Boot and inside Minecraft server plugins.

[Download](https://github.com/01pay-io/crypto-payment-gateway-java/releases/latest) · [API reference](https://app.01pay.io/docs) · [Create an account](https://app.01pay.io/?lang=en#register) · [01pay.io](https://01pay.io)

## Install

- **Gradle:** put [`onepay-sdk-1.7.0.jar`](onepay-sdk-1.7.0.jar) into `libs/` and write `implementation(files("libs/onepay-sdk-1.7.0.jar"))`.
- **Maven:** clone this repository, run `mvn install` in it, then add the dependency `io.onepay:onepay-sdk:1.7.0`.
- Or copy the `src/main/java/io` folder into your sources.

## Take a payment

```java
import io.onepay.*;

// One client for the whole app
OnePay pay = new OnePay(System.getenv("ONEPAY_API_KEY"));

Checkout checkout = pay.createCheckout(new CheckoutParams("A-1001", "49.90")
    .description("Pro plan, 1 month")
    .successUrl("https://shop.example/thanks"));
// send the buyer to checkout.payUrl()
```

Kotlin:

```kotlin
val pay = OnePay(System.getenv("ONEPAY_API_KEY"))
val checkout = pay.createCheckout(CheckoutParams("A-1001", "49.90").successUrl("https://shop.example/thanks"))
```

## Prices in another currency

If your prices are not in dollars, send them as they are. 01Pay converts the price at the current rate when the order is opened, and the buyer sees your price and the exact amount in the coin.

```java
Checkout checkout = pay.createCheckout(new CheckoutParams("A-1002", "1000", "CZK"));
```

When the order is paid, compare `priceAmount()` and `priceCurrency()` of the payment with your order. `currencies()` lists the currencies available now.

## Handle the webhook (Spring Boot)

```java
@PostMapping("/hooks/01pay")
ResponseEntity<Void> hook(@RequestBody byte[] body, HttpServletRequest req) {
    Webhook ev;
    try { ev = Webhook.verify(body, req::getHeader, webhookSecret); }
    catch (OnePayException e) { return ResponseEntity.status(401).build(); }

    if (ev.type().equals("invoice.paid")) {
        // Ask the API again, then compare the amount with your order
        Invoice inv = pay.getInvoice(ev.invoice().id());
        if (inv.isPaid() && inv.amountUsd().compareTo(orderTotal(inv.orderId())) >= 0) markPaid(inv.orderId()); // must do nothing the second time
    }
    return ResponseEntity.ok().build();
}
```

## Show the address on your own page

```java
List<Coin> coins = pay.coins();
Invoice inv = pay.pickCoin(checkout.id(), "tron", "trc20/usdt");
// inv.address(), inv.amount(), inv.memo()
```

## A permanent address for every customer

```java
StaticWallet wallet = pay.staticWallet("user-42", "evm"); // or "tron"
// every transfer to wallet.addresses().get(0).address() arrives as a deposit.received webhook
```

## Minecraft and other game servers

Every call waits for the answer, so run it off the main thread, or the server freezes for that time:

```java
Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
    Checkout c = pay.createCheckout(new CheckoutParams(orderId, "5.00"));
    Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(c.payUrl()));
});
```

Keep the API key in the server's config, never in a client mod.

## Test without money

Create a test key (`01p_test_…`) in the [dashboard](https://app.01pay.io), under **API keys**. It comes with its own webhook secret. Create a payment as usual, then finish it with one request, or with a button on the payment page:

```bash
curl -s https://app.01pay.io/v1/test/payments/chk_… \
  -H "Authorization: Bearer $ONEPAY_TEST_KEY" -H "Content-Type: application/json" \
  -d '{"result":"paid"}'
```

You get the same signed webhook as for a real payment. Before you launch, replace both the key and the secret with live ones.

## All methods

| Task | Call | API |
|---|---|---|
| Open a hosted payment page | `createCheckout()` | `POST /v1/checkouts` |
| Read a checkout | `getCheckout()` | `GET /v1/checkouts/:id` |
| Pick a coin on your own page | `pickCoin()` | `POST /v1/checkouts/:id/coin` |
| Coins, networks and minimums | `coins()` | `GET /v1/coins` |
| Currencies a price may be in | `currencies()` | `GET /v1/currencies` |
| Invoice in a chosen coin (H2H) | `createInvoice()` | `POST /v1/invoices` |
| Read an invoice | `getInvoice()` | `GET /v1/invoices/:id` |
| Find invoices | `listInvoices()` | `GET /v1/invoices` |
| Permanent address for a customer | `staticWallet()` | `POST /v1/static-wallets` |
| Issued addresses of a customer | `getStaticWallet()` | `GET /v1/static-wallets` |
| Deposits to permanent addresses | `staticDeposits()` | `GET /v1/static-wallets/deposits` |
| Balance | `balances()` | `GET /v1/balances` |
| Saved withdrawal addresses | `addresses()` | `GET /v1/addresses` |
| Request a withdrawal | `createPayout()` | `POST /v1/payouts` |
| Withdrawal status | `getPayout()` | `GET /v1/payouts/:id` |

Withdrawals go only to addresses you saved in the dashboard and need a key with the "Withdraw" permission. Errors come as `OnePayException` with `status()` and `code()`. `raw()` on any answer has every field the API sent.

## Payment statuses

| Status | Meaning |
|---|---|
| `pending` | No confirmed payment yet |
| `partial` | Less arrived; the buyer can add the rest to the same address |
| `paid`, `overpaid` | Paid. Deliver the order |
| `expired` | The time to pay ran out |
| `late` | Money arrived after that: it is on your balance, the order is not paid |

## Three rules

- **The API key stays on your server.** Never in a browser, a mobile app or a public repository.
- **The buyer coming back is not proof of payment.** Ask the API.
- **Verify every webhook** against the raw body, before any JSON parsing. The function for it is in this SDK.

## Coins and minimum amounts

| Coin | Network | Invoices from |
|---|---|---|
| USDT, USDC | Polygon | $1 |
| USDT, USDC, BNB | BNB Smart Chain | $2 |
| USDT, USDC, SOL | Solana | $2 |
| USDC, ETH | Base | $1 / $2 |
| USDT | TRON (TRC-20) | $10 |
| BTC | Bitcoin Lightning | $1 |
| BTC | Bitcoin | $20 |
| LTC, DOGE, BCH, DASH | own networks | $5 |
| ETH | Ethereum | $20 |

The [full list](https://01pay.io/accept/) has more than 30 coins on 24 networks. `GET /v1/coins` returns the ones that are available now.

## FAQ

### Does it run on Android?

Do not call the API from the app: the key would be inside the APK. Call your server and open the payment page in a browser.

### How is the jar built?

With [`build.sh`](build.sh) in Docker, with a fixed date, so you can rebuild it and compare.

### How much does 01Pay cost?

The SDK is free. The fee is 0.4% of each credited payment, with no monthly cost. See [pricing](https://01pay.io/pricing/).

## Help

Bugs and ideas: open an issue, without API keys and customer data. Your account or a payment: [support@01pay.io](mailto:support@01pay.io). Vulnerabilities: see [SECURITY.md](SECURITY.md).

## More from 01Pay

- Shops: [WooCommerce](https://github.com/01pay-io/woocommerce-crypto-payment-gateway) · [PrestaShop](https://github.com/01pay-io/prestashop-crypto-payment-gateway) · [Magento 2](https://github.com/01pay-io/magento-2-crypto-payment-gateway) · [OpenCart](https://github.com/01pay-io/opencart-crypto-payment-gateway) · [Easy Digital Downloads](https://github.com/01pay-io/easy-digital-downloads-crypto-payment-gateway) · [Paid Memberships Pro](https://github.com/01pay-io/paid-memberships-pro-crypto-payment-gateway)
- Hosting billing: [WHMCS](https://github.com/01pay-io/whmcs-crypto-payment-gateway) · [Blesta](https://github.com/01pay-io/blesta-crypto-payment-gateway) · [WISECP](https://github.com/01pay-io/wisecp-crypto-payment-gateway) · [FOSSBilling](https://github.com/01pay-io/fossbilling-crypto-payment-gateway) · [Paymenter](https://github.com/01pay-io/paymenter-crypto-payment-gateway)
- Forums and game servers: [XenForo](https://github.com/01pay-io/xenforo-crypto-payment-gateway) · [Invision Community](https://github.com/01pay-io/invision-community-crypto-payment-gateway) · [Azuriom](https://github.com/01pay-io/azuriom-crypto-payment-gateway)
- SDKs: [Node.js and TypeScript](https://github.com/01pay-io/crypto-payment-gateway-nodejs) · [Python](https://github.com/01pay-io/crypto-payment-gateway-python) · [PHP](https://github.com/01pay-io/crypto-payment-gateway-php) · [Laravel](https://github.com/01pay-io/crypto-payment-gateway-laravel) · [Go](https://github.com/01pay-io/crypto-payment-gateway-go) · [C# and .NET](https://github.com/01pay-io/crypto-payment-gateway-dotnet) · [Ruby](https://github.com/01pay-io/crypto-payment-gateway-ruby)
- Telegram bots: [Python](https://github.com/01pay-io/telegram-crypto-payments-python) · [Node.js](https://github.com/01pay-io/telegram-crypto-payments-nodejs)
- [MCP server for AI agents](https://github.com/01pay-io/crypto-payments-mcp-server) · [Postman collection](https://github.com/01pay-io/crypto-payment-api-postman)

## License

[MIT](LICENSE). Made by [01Pay](https://01pay.io).
