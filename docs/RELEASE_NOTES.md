# PocketCheck v1.1.8 release notes

Release pending publication (APK/video links in README point at v1.1.8).

Score caps (from independent deep review of v1.1.7):
- Honeypot caps at 29 (High risk) and the verdict is never masked by insufficient data.
- Zero liquidity caps at 29; under $1K caps at 39; under $10K caps at 54; missing reserve caps at 60.
- Three or more critical safety unknowns cap at 60.
- Unknown honeypot / developer holding / Token-2022 extensions score cautiously (small deduction), never as safe.
- Quote-side pool no longer shows the other token's 24h change in Market details.
- Data-insufficient reports no longer show a green "No risk signals".

New features:
- Share-to-check: ACTION_SEND text and solana: links open straight into a check.
- Wallet holdings health check (devnet): lists token holdings and scores each; empty state is shown honestly.
- Token-2022 extension check via Solana mainnet RPC getAccountInfo (jsonParsed); dangerous extensions cap the score; RPC failure is UNKNOWN.
- Trending pools show risk-score badges for the top pools (loaded after the list, non-blocking).
- Shareable result card (image + text) via the system share sheet.
- 24h hourly OHLCV mini chart via the CoinGecko proxy; hidden when data is unavailable.
- Report shows the checked mint address.
- Proxy: per-IP rate limit (90/min best-effort), strict query-param value allowlist against cache-busting, OHLCV route added.
- App icon replaced with the owner's artwork.

APK: pocketcheck.apk, 32,772,575 bytes, SHA-256 e6a7801eeb7c0557be88b8ede21039979be9a31ad000adf27d93a3b947f5a2af.
Signing certificate SHA-256 fingerprint: 5A:29:81:35:77:35:D0:27:E2:2F:CA:40:2E:F1:74:A2:5D:6A:BC:69:35:8F:43:84:4F:09:EC:26:E0:2A:0D:8B.
Unit tests: 34 passed in the v1.1.8 Kaggle build (kernel yunshen123/pocketcheck-apk-build v40).
Not yet verified: v1.1.8 on a real device, physical Seeker Seed Vault, notification tap.
