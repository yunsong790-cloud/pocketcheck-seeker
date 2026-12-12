# PocketCheck

**Paste a Solana token. Get a plain-English risk verdict in seconds — before you ape.**

PocketCheck is a native Android app built for the Solana Seeker phone. Someone drops a token address in a group chat, you scan the QR or paste the mint, and PocketCheck answers the only question that matters first: *what could go wrong here?* It combines CoinGecko / GeckoTerminal market data with on-chain checks and turns them into one 0–100 safety score plus a short, human explanation — no charts to decode, no jargon wall.

Built for the Superteam Earn **Long Tail Seeker** track.

> ⚠️ PocketCheck is a risk-screening tool, not financial advice. A high score never means "safe" — it means fewer obvious red flags were found in the data available at that moment.

---

## Screenshots

| Trending pools | Risk verdict | Watchlist | Wallet |
|---|---|---|---|
| ![Trending](docs/screenshots/01-trending-pools.png) | ![Risk verdict](docs/screenshots/02-risk-verdict.png) | ![Watchlist](docs/screenshots/03-watchlist-alert.png) | ![Wallet](docs/screenshots/04-wallet.png) |

_Composite preview renders of the shipped UI with live market values from 2026-12-11 — labeled previews, not device captures. Replace with device captures before final submission if available._

<!-- Example once captured:
![Risk verdict](docs/screenshots/01-risk-verdict.png)
![Demo GIF](docs/screenshots/demo.gif)
-->

## Download

- **APK:** `pocketcheck.apk` — version **1.0.6**, **32.5 MB**, release build,
  debug-signed, installable directly, package `com.pocketcheck_app`, minSdk 26.
  The APK binary is not committed to git; it is attached as a GitHub Release asset:
  https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/download/v1.0.6/pocketcheck.apk
  (Release page: https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/tag/v1.0.6).
  To build it yourself, see [Setup](#setup) below.
- **Demo video (85 seconds, composite demo of the previous UI — not a device recording):**
  https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/download/v1.0.6/demo-composite.mp4
- **Source:** https://github.com/yunsong790-cloud/pocketcheck-seeker (public).

## Features

- **Token risk check** — scan a QR code or paste any Solana token mint address.
  - One **0–100 safety score** (higher = safer) with a traffic-light band: 🟢 Looks solid / 🟡 Caution / 🔴 High risk.
  - A **plain-English verdict** first ("Liquidity is thin and the mint authority is still active — the supply can be inflated at any time"), details second.
  - Six checks, each shown with its raw value so you can judge for yourself:
    1. **Liquidity** — total USD liquidity across the token's pools.
    2. **Pool age** — how long the oldest/main pool has existed.
    3. **Mint & freeze authority** — whether the creator can still mint new tokens or freeze your account.
    4. **Holder concentration** — share held by the largest wallets.
    5. **Sell pressure** — recent buy vs. sell transaction balance.
    6. **GT Score** — GeckoTerminal's composite token score, when available.
- **Trending pools** — what's hot on Solana right now (GeckoTerminal trending pools), tap any pool to run a risk check on its token.
- **Watchlist + price-move alerts** — star a token; PocketCheck stores it locally and posts a local notification when the price moves past your threshold. No account, no server-side tracking.
- **Seeker Connect wallet** — connect your Seeker wallet, prove ownership by signing a message, and see your SOL balance. PocketCheck never holds keys and never asks you to sign a transaction.

### How the risk score works

The score starts at 50 and every signal adds or subtracts points; each adjustment is shown in the app as a plain-English reason, so the verdict is fully auditable in `Data.kt` (`scoreToken`).

| Signal | Effect |
|---|---|
| CoinGecko GT Score | −20…+20 around the midpoint |
| GeckoTerminal verified | +8 (unverified −4) |
| Mint authority revoked / active | +8 / −10 |
| Freeze authority revoked / active | +6 / −8 |
| Top-10 holder concentration | +6 (≤20%) … −14 (>60%) |
| Holder count | +6 (>50k) … −8 (<500) |
| Top-pool liquidity | +10 (>$1M) … −12 (<$20k) |
| Pool age | +6 (>180d) … −10 (<2d) |
| 1h buy/sell pressure | +4 buy-heavy … −8 sell-heavy |
| FDV / liquidity ratio | +3 healthy … −8 (>100x) |
| Honeypot flag / dev holdings / extreme 24h move | −30 / up to −10 / up to −6 |

Bands: **75–100 🟢 Looks solid · 55–74 Mostly OK · 35–54 🟡 Risky · 0–34 🔴 High risk.**

## How CoinGecko API is used

PocketCheck uses **CoinGecko** (including its onchain / GeckoTerminal data) as the market-data source. The app itself contains no API key. With a proxy configured, token calls go through it (see [API key handling](#api-key-handling--never-in-the-apk)); without one, trending pools and token data fall back to the keyless public GeckoTerminal endpoints (CoinGecko's onchain trending endpoint requires a key and returns 401 keyless), while SOL price uses keyless CoinGecko so judges can run the APK with zero setup.

| Endpoint | Used for |
|---|---|
| `GET api.geckoterminal.com/api/v2/networks/solana/trending_pools` (keyless public GeckoTerminal; via proxy: CoinGecko onchain equivalent) | Trending pools screen |
| `GET api.coingecko.com/api/v3/simple/price?ids=solana` | SOL/USD price for wallet balance (keyless) |
| `GET …/onchain/networks/solana/tokens/{address}/info` (via proxy) or `api.geckoterminal.com/api/v2/networks/solana/tokens/{address}/info` (keyless fallback) | Name/symbol, GT Score, verified flag, holder count + top-10 distribution, mint/freeze authority, honeypot flag, dev holdings |
| `GET …/onchain/networks/solana/tokens/{address}/pools` (via proxy) or GeckoTerminal equivalent | Top pool: price, liquidity (reserve), FDV/market cap, pool age, 1h/24h buys vs sells, volume, price change |

A complementary **Solana RPC** call (devnet public RPC, no key) reads the connected wallet's SOL balance (`getBalance`).

Data attribution: **Market data by [CoinGecko](https://www.coingecko.com) / [GeckoTerminal](https://www.geckoterminal.com).** Attribution is also shown in-app on data screens.

## How Solana Mobile is used

- Built on the **Solana Mobile Seeker Connect** template stack: Kotlin + Jetpack Compose, `com.solanamobile:seeker-connect` and `seeker-connect-compose` (0.2.0).
- **Wallet connection** uses Seeker Connect (Mobile Wallet Adapter under the hood) — the user approves the connection in their wallet; PocketCheck only receives the public address.
- **Sign-message** proves wallet ownership without moving funds: the app asks the wallet to sign a human-readable message and displays the returned signature.
- **SOL balance** is read via Solana RPC for the connected address and displayed with its USD value.
- Designed phone-first for Seeker: QR scanning for token addresses, one-thumb verdict screen, local notifications for watchlist alerts. No seed phrase ever touches the app; keys stay in the wallet / Seed Vault.

## API key handling — never in the APK

The CoinGecko API key is **not** shipped in the app. Anything inside an APK can be extracted, so:

```
PocketCheck app ──▶ Cloudflare Worker proxy (proxy/) ──▶ CoinGecko API
                    · holds the key as a Worker secret
                    · allowlists only the GET paths above
                    · strips any client-sent key headers
                    · short edge cache to protect rate limits
```

- Deploy the proxy first: see [`proxy/README.md`](proxy/README.md).
- The app is configured with only the proxy's public URL (`PROXY_BASE_URL`) — safe to ship.
- `.env.example` documents every variable; real values live in Cloudflare secrets / your local `.env`, which is git-ignored. Never commit a real key.

## Setup

### Prerequisites

- Android Studio (recent stable) with Android SDK platform 37
- JDK 17
- A Solana Seeker device or any Android device/emulator (API 26+) with a Mobile Wallet Adapter–compatible wallet for the wallet features
- A CoinGecko API key + free Cloudflare account — only for the optional proxy; the APK also runs keyless

### 1. Deploy the proxy

```bash
cd proxy
npm install
npx wrangler login
npx wrangler secret put COINGECKO_API_KEY   # paste your key; stored as a secret, never in git
npm run deploy
```

Full instructions, plan/header details, and local-dev mode: [`proxy/README.md`](proxy/README.md).

### 2. Configure the app

```bash
cp .env.example .env   # for your own reference; .env is git-ignored
```

Set the proxy URL the app should call (public URL, not a secret). In `local.properties` (git-ignored):

```properties
proxy.base.url=https://pocketcheck-proxy.<your-subdomain>.workers.dev/api/v3
```

The `/api/v3` suffix is required: the app appends `/onchain/...` paths and
the proxy allowlist expects the full `/api/v3/onchain/...` form. The shipped
v1.0.6 APK was built against the project's public proxy
`https://pocketcheck-proxy.yunsong790.workers.dev/api/v3` (public URL, safe
to share; the CoinGecko key stays in the Worker's secret store).

> `proxy.base.url` is read in `app/build.gradle.kts` into `BuildConfig.PROXY_BASE_URL`. Leave it unset for the keyless fallback. Never put a CoinGecko key in the app, in any form.

### 3. Build & run

```bash
./gradlew assembleDebug          # debug APK: app/build/outputs/apk/debug/
./gradlew test                   # unit tests
```

Or open the project in Android Studio and run the `app` configuration on your Seeker / emulator.

Release build:

```bash
./gradlew assembleRelease        # sign with your own keystore before distributing
```

### Project structure

```
app/                  Android app (Kotlin + Jetpack Compose, Seeker Connect)
proxy/                Cloudflare Worker proxy for the CoinGecko API (key stays server-side)
docs/DEMO_SCRIPT.md   ≤3-minute demo video script + recording checklist
docs/SUBMISSION_CHECKLIST.md  Track submission checklist
docs/screenshots/     Screenshot / GIF placeholders
.env.example          Every config variable, no real secrets
```

## Tech stack

Kotlin · Jetpack Compose (Material 3) · Seeker Connect 0.2.0 · CoinGecko / GeckoTerminal API · Solana JSON-RPC · Cloudflare Workers

## License

MIT — see [LICENSE](LICENSE).

---

Market data by [CoinGecko](https://www.coingecko.com) and [GeckoTerminal](https://www.geckoterminal.com). PocketCheck is not affiliated with CoinGecko, GeckoTerminal, Solana Mobile, or Superteam. Nothing here is financial advice.
