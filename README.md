# PocketCheck


![PocketCheck cover](docs/cover.png)

**Paste a Solana token. Get a plain-English risk verdict in seconds — before you ape.**

PocketCheck is a native Android app built for the Solana Seeker phone. Someone drops a token address in a group chat, you scan the QR, choose a saved QR screenshot, or paste the mint, and PocketCheck answers the only question that matters first: *what could go wrong here?* It combines CoinGecko / GeckoTerminal market data with on-chain checks and turns them into one 0–100 safety score plus a short, human explanation — no charts to decode, no jargon wall.

Built for the Superteam Earn **Long Tail: Seeker Mobile Apps with CoinGecko Data** track.

## Quick start for judges

**▶ Demo (72 s, real Android device, public on X):** https://x.com/aogirlsy/status/2132426348014748122 · **APK v1.1.23:** https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/download/v1.1.23/pocketcheck.apk · **Release:** https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/tag/v1.1.23

Market data by **CoinGecko / GeckoTerminal** — trending pools, liquidity, trading activity, holder data and GT Score feed PocketCheck's own explainable safety score. No API key or developer setup is needed to try the published APK; CoinGecko credentials remain server-side behind a Cloudflare Worker proxy. Wallet connection and message signing were verified on a real Android phone using Solana Mobile's official Fake Wallet; physical Seeker Seed Vault verification remains pending (see [Known limitations](#known-limitations)).

### Track requirements at a glance

| Requirement | Where |
|---|---|
| Native Android (Kotlin + Jetpack Compose), no webview wrapper | `app/` |
| Official Solana Mobile template stack (Seeker Connect 0.2.0) | [How Solana Mobile is used](#how-solana-mobile-is-used) |
| Wallet connect + sign message | Wallet tab; demo video above |
| CoinGecko data is core + credited | Trending, report, chart, holdings; in-app credit; [How CoinGecko API is used](#how-coingecko-api-is-used) |
| No API key in APK or repo | Cloudflare Worker proxy, key held as a Worker secret (`proxy/`) |
| Public repo + README + APK on Release | Download section below |
| ≤3 min demo on X, public, wallet flow shown | https://x.com/aogirlsy/status/2132426348014748122 |
| X public share tagging @solanamobile @coingecko_api @superteam | Same X post as the demo above |

> ⚠️ PocketCheck is a risk-screening tool, not financial advice. A high score never means "safe" — it means fewer obvious red flags were found in the data available at that moment.

---

## Screenshots

| USDC evidence | Small-token unknowns | Wallet signature | Launcher icon |
|---|---|---|---|
| ![USDC evidence](docs/screenshots/final-usdc-evidence.jpg) | ![Small-token unknowns](docs/screenshots/final-small-token-unknown.jpg) | ![Wallet signature](docs/screenshots/final-wallet-signature.jpg) | ![Launcher icon](docs/screenshots/final-launcher-icon.png) |

_Real Android device captures from earlier validation flows. The official v1.1.23 demo video above shows the latest release interface. Market values and scores change over time._

## Download

- **APK:** `pocketcheck.apk` — version **1.1.23** (versionCode 35), release build,
  debug-signed, installable directly, package `com.pocketcheck_app`, minSdk 26.
  The APK binary is not committed to git; it is attached as a GitHub Release asset:
  https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/download/v1.1.23/pocketcheck.apk
  (Release page: https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/tag/v1.1.23 — see `docs/RELEASE_NOTES.md` for the APK size and SHA-256.)
  To build it yourself, see [Setup](#setup) below.
- **Demo video (72 seconds, real Android device, English narration and captions) — official demo and public X share post:**
  https://x.com/aogirlsy/status/2132426348014748122
  Backup MP4 (GitHub Release asset):
  https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/download/v1.1.23/pocketcheck-demo.mp4
- **Installing:** this hackathon build is debug-signed and each build uses a different signing certificate. If any older PocketCheck is installed, uninstall it first, otherwise Android will refuse the update ("App not installed").
- **Source:** https://github.com/yunsong790-cloud/pocketcheck-seeker (public).

## Features

- **Token risk check** — scan a QR code, choose a saved QR image, or paste any Solana token mint address.
  - One **0–100 safety score** (higher = fewer observed risk signals in the available data) with a traffic-light band: 🟢 Looks solid / 🟡 Review advised / 🟠 Risky / 🔴 High risk.
  - A **plain-English verdict** first ("Liquidity is thin and the mint authority is still active — the supply can be inflated at any time"), details second.
  - **Evidence-based risk analysis** — each check is grouped as **Risk evidence**, **Checks passed**, or **Unknown checks**, with its actual value, a plain-language reason, and its underlying data source (CoinGecko, GeckoTerminal or Solana RPC, as applicable). Unknown means the data was unavailable; it is never presented as a passed check.
  - Core checks include:
    1. **Liquidity** — USD liquidity in the selected pool.
    2. **Token age** — how long the token itself has existed (oldest on-chain activity / oldest known pool, shown as an "at least" lower bound — signature history alone never proves the creation date, and the evidence names its source; falls back to honestly labeled selected-pool age).
    3. **Mint & freeze authority** — whether additional tokens can still be minted or token accounts can be frozen.
    4. **Holder concentration** — share held by the largest wallets.
    5. **Sell pressure** — recent buy vs. sell transaction balance.
    6. **GT Score** — GeckoTerminal's composite token score, when available.
- **Trending pools** — what's hot on Solana right now (GeckoTerminal trending pools) with a **Score** badge on the top pools (safety score, higher = safer, scored on that exact pool), tap any pool to run a risk check on its token in the same pool.
- **Share-to-check** — share a token address from any app (or open a `solana:` link) and PocketCheck runs the check immediately.
- **Token-2022 extension check** — mainnet RPC `getAccountInfo` flags dangerous extensions (permanent delegate, non-transferable, transfer fee/hook) and caps the score. Only a real mint account owned by a token program can prove "no extensions"; anything else is shown as unknown.
- **24h mini chart + shareable result card** — hourly CoinGecko OHLCV sparkline on the report (hidden with an explanation when the selected pool quotes the token, since that history belongs to the other token), and one-tap sharing of the verdict as a compact vertical PNG card (score badge + ring + plain-English summary, CoinGecko credited) + text. The report opens with a one-sentence plain-English takeaway under the score ring.
- **Watchlist + price-move alerts** — star a token; PocketCheck stores it locally and posts a local notification when the price moves past your threshold. No account, no server-side tracking.
- **Seeker Connect wallet** — connect your Seeker wallet, sign a message and see the signature returned by your wallet, see your Devnet SOL balance, and run a **mainnet holdings health check** that lists the real mainnet tokens in the wallet (classic SPL + Token-2022) and sorts them by USD value (per-token quotes; unquotable holdings last as value unknown) and scores up to 10 holdings with the highest estimated USD value among those successfully priced (at most 50 holdings are quoted, largest quantities first; found/priced/value-unknown counts are shown, and an unquoted remainder is never claimed as a full-wallet top 10). Partial RPC failures are labeled incomplete, never shown as a complete list. PocketCheck never holds keys and never asks you to sign a transaction.

### How the risk score works

The score starts at 50 and known signals add or subtract points using the weights below. Each check is shown in the app with its value, status, reason, and data source, so the verdict is fully auditable in `Data.kt` (`scoreToken`). Missing, non-finite or out-of-range data is labeled unknown and caps the score; honeypot/dev/extension unknowns also subtract a few cautious points. Unknown is never a passed check.

Points alone can saturate, so **hard caps** sit on top of them — no amount of good signals can outvote a red flag:

| Cap | Ceiling |
|---|---|
| Mint **and** freeze authority both active — standard token rules | 39 |
| Mint **or** freeze authority active (single red flag) — standard token rules | 54 |
| Top-10 concentration | smooth ceiling: 40%→89, 50%→74, 60%→54, 80%→44 (no cliff at 60%) |
| One / two critical checks unknown (mint/freeze/honeypot/dev/top-10/extensions) | 74 / 69 (one unknown is never green) |
| Three / four critical checks unknown | 59 / 49 |
| Liquidity | smooth log-scale ceiling ($1K→39, $10K→54, $50K→69, $250K→84, $2M→100); no $10K cliff |
| Honeypot flagged / permanent delegate / non-transferable | 29 |
| Other dangerous Token-2022 extensions (fee/hook/pause/frozen-by-default) | 44 |
| Developer holding >20% / >40% / >60% | 64 / 49 / 39 |
| Any 1 / 2 / 3+ explicit risk signals | 89 / 79 / 69 |
| 1 / 2 / 3 / 4–5 / 6+ checks unknown overall | 94 / 89 / 84 / 74 / 54 (100 needs complete evidence) |
| 24h price change ≤ −40% / ≤ −80% (or > +100%) | 74 / 54 (smooth between −40% and −80%) |
| GT Score near 0 | smooth ceiling: GT 0→54, no cap from GT 50 |
| Pool data failed / no pool found | 59 / 54 |

**Recognized issuer-controlled stablecoins are the exception to the authority caps above.** Exact-mint recognized issuer stablecoins (Circle USDC, Tether USDT, Paxos PYUSD) are not subject to the mint/freeze authority caps; those authorities are labeled **Issuer-controlled** and explained as issuer trust, shown in a dedicated issuer-mechanism notice apart from the score. Other caps still apply — e.g. USDC in the demo lands at **74/100 ("Review advised")** because holder concentration and unavailable upstream checks cap the score, not because its Circle-controlled authorities are treated as memecoin red flags. Scores reflect the data available at check time and may change.

| Signal | Effect |
|---|---|
| GeckoTerminal GT Score | −20…+20 around the midpoint |
| GeckoTerminal verified | +8 (unverified −4) |
| Mint authority revoked / active | +8 / −10 |
| Freeze authority revoked / active | +6 / −8 |
| Top-10 holder concentration | +6 (≤20%) … −14 (>60%) |
| Holder count | +6 (>50k) … −8 (<500) |
| Selected-pool liquidity | smooth log scale, +10 (≥$1M) … −12 (≤$100) |
| Token age (pool-age fallback, labeled) | +6 (>180d) … −10 (<2d, exact only) |
| 1h buy/sell pressure | +4 buy-heavy (sells must have occurred) … −8 sell-heavy; zero sells earns no credit |
| FDV / liquidity ratio | +3 healthy … −8 (>100x) |
| Honeypot flag / dev holdings / extreme 24h move | −30 / up to −10 / up to −6 |

Bands: **75–100 🟢 Looks solid · 55–74 🟡 Review advised · 35–54 🟠 Risky · 0–34 🔴 High risk.**

### Reading the score

PocketCheck evaluates observable risk signals. It does not decide whether a token is legitimate, fraudulent, or suitable for investment. A mid-range score such as 58/100 with **Review advised** means several signals deserve a closer look; it does not mean the token is a scam. For example, official USDC can still receive 74/100 ("Review advised") when holder concentration and unavailable upstream checks cap the score, even though its Circle-controlled mint and freeze authorities are recognized as issuer controls rather than memecoin red flags (see the exception above).

The PocketCheck score and the GeckoTerminal GT Score are different systems. PocketCheck shows both instead of hiding one inside the other: the GT Score is one input, while PocketCheck also weighs authorities, holder concentration, selected-pool liquidity and age, recent trade counts, and the Solana FDV-to-liquidity ratio.

Market-cap scope is labeled in the app as **Reported market cap** (as returned by the data source; scope is not asserted beyond that), shown alongside **Solana FDV** from the selected pool when both are available. They are not expected to match. The score is a transparent rule-based screening score, not a calibrated probability of loss.

### Pool selection

PocketCheck does not blindly use the pool with the largest reported reserve. Upstream data can contain pools reporting a huge reserve with very little trading volume. Pools whose reserve is implausible versus their 24-hour volume are deprioritised; among plausible pools, PocketCheck selects the one with the largest reserve. Credited liquidity is discounted smoothly as reserve/volume grows (no cliff), approaching 5x volume at extreme ratios instead of counting the reported reserve in full. Whenever the credited figure is below the reported reserve, the report shows both numbers ("liquidity credited for scoring"), including in the FDV-ratio evidence, so every figure can be recomputed from the screen. Unknown volume is never treated as zero volume. The app therefore says **Selected pool**, not simply **Largest pool**. Tapping a trending pool pins the check to that exact pool, so the home Score badge, buys/sells, 24h change, and result score all describe the same pool.

### Known limitations

- Wallet connection, app identity verification and message signing were verified end to end on a real Android phone with Solana Mobile's official Fake Wallet, repeatedly on device. In the demo video the wallet shown is that official Fake Wallet on an Android phone — not a physical Seeker / Seed Vault. The app displays the signature returned by the wallet and does not independently verify it.
- Saved-image QR decoding and live camera QR scanning were both verified on a real Android phone (USDC/BONK images; live scan reported fast with no issues). In the demo recording the camera lens was covered for privacy (noted on screen) and the check shown uses QR-image import; live scanning was verified separately on device.
- Not yet device-verified: physical Seeker Seed Vault, notification-tap behavior, and a non-empty mainnet holdings health check.
- Market and holder data can lag, be incomplete for brand-new tokens, or change between checks. Always verify the mint address before buying.

## How CoinGecko API is used

The shipped v1.1.23 APK sends its onchain market calls through the project's Cloudflare Worker proxy to the **CoinGecko API** (onchain / GeckoTerminal endpoints, key held server-side — see [API key handling](#api-key-handling--never-in-the-apk)); the app itself contains no API key. The keyless public GeckoTerminal fallback exists only for self-builds without a proxy configured (CoinGecko's onchain trending endpoint requires a key and returns 401 keyless), and SOL price uses keyless CoinGecko.

| Endpoint | Used for |
|---|---|
| `GET api.geckoterminal.com/api/v2/networks/solana/trending_pools` (keyless public GeckoTerminal; via proxy: CoinGecko onchain equivalent) | Trending pools screen |
| `GET api.coingecko.com/api/v3/simple/price?ids=solana` | SOL/USD price chip on Trending (keyless) |
| `GET …/onchain/networks/solana/pools/{pool}/ohlcv/hour` (via proxy / GeckoTerminal) | 24h hourly-close mini chart |
| `GET …/onchain/networks/solana/tokens/{address}/info` (via proxy) or `api.geckoterminal.com/api/v2/networks/solana/tokens/{address}/info` (keyless fallback) | Name/symbol, GT Score, verified flag, holder count + top-10 distribution, mint/freeze authority, honeypot flag, dev holdings |
| `GET …/onchain/networks/solana/tokens/{address}/pools` (via proxy) or GeckoTerminal equivalent | Selected pool: price, liquidity (reserve), Solana FDV / reported market cap, pool age, 1h/24h buys vs sells, volume, price change |

Complementary **Solana RPC** calls (public RPC, no key): devnet `getBalance` reads the connected wallet's Devnet SOL balance, while mainnet `getAccountInfo` checks Token-2022 extensions and mainnet `getTokenAccountsByOwner` (classic SPL + Token-2022 programs) lists real holdings for the health check, per-token CoinGecko prices value-sort them, and mainnet `getSignaturesForAddress` (bounded, time-budgeted, cached walk) proves an "at least" token-age lower bound.

Data attribution: **Market data by [CoinGecko](https://www.coingecko.com) / [GeckoTerminal](https://www.geckoterminal.com).** Attribution is also shown in-app on data screens.

## How Solana Mobile is used

- Built on the official **Solana Mobile Seeker Connect** Android template stack for this track — Kotlin + Jetpack Compose with `com.solanamobile:seeker-connect` and `seeker-connect-compose` (0.2.0) — extended with native screens for token screening, QR input, watchlists and read-only holdings analysis.
- **Wallet connection** uses Seeker Connect (Mobile Wallet Adapter under the hood) — the user approves the connection in their wallet; PocketCheck only receives the public address.
- **Sign-message** asks the wallet to sign a human-readable message and displays the signature returned by the wallet. The app does not independently verify the signature.
- **SOL balance** is read via Solana Devnet RPC and labeled as test tokens with no market value; the holdings health check separately reads mainnet.
- **App identity** is served from `https://pocketcheck-app.yunsong790.workers.dev`, including `favicon.ico` and `/.well-known/assetlinks.json` for wallet verification of the Android package and signing certificate.
- Designed phone-first for Seeker: camera and saved-image QR scanning for token addresses, one-thumb verdict screen, local notifications for watchlist alerts. No seed phrase ever touches the app; keys stay in the wallet / Seed Vault.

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

**For judges and APK users:** just download and install the published APK above. No Android Studio, CoinGecko API key or Cloudflare account is required — the v1.1.23 APK is configured to use the project's public proxy, with credentials server-side. The steps below are only for developers building from source.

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
v1.1.23 APK is built against the project's public proxy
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
docs/screenshots/     Real-device validation screenshots
.env.example          Every config variable, no real secrets
```

## Tech stack

Kotlin · Jetpack Compose (Material 3) · Seeker Connect 0.2.0 · CoinGecko / GeckoTerminal API · Solana JSON-RPC · Cloudflare Workers

## License

MIT — see [LICENSE](LICENSE).

---

Market data by [CoinGecko](https://www.coingecko.com) and [GeckoTerminal](https://www.geckoterminal.com). PocketCheck is not affiliated with CoinGecko, GeckoTerminal, Solana Mobile, or Superteam. Nothing here is financial advice.
