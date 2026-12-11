# PocketCheck verification (2026-12-11, v1.0.2)

Re-verified after Superteam submission at the user's request.

## Verified with evidence

- **Unit tests + Robolectric render tests**: Kaggle notebook
  `yunshen123/pocketcheck-verify2-build` v1 — `BUILD SUCCESSFUL`
  (testDebugUnitTest) and `BUILD SUCCESSFUL` (assembleRelease).
  Risk-score tests cover solid/rug shapes, address extraction
  (raw, `solana:` URI, URL, garbage), and share formatting.
- **Trending pools (live data)**: Robolectric screenshot shows real
  GeckoTerminal pools (TWO/SOL, Punch/SOL, bob/SOL…) with price,
  liquidity, volume, buy/sell counts; SOL price from CoinGecko.
  No 401. `docs/screenshots/07-robolectric-home-v102.png`
- **Risk score end-to-end (live data)**: tapping "Try USDC" in the
  rendered app fetched live GeckoTerminal data and produced
  **58/100 "Mostly OK"** with explainable reasons (GT Score 79,
  mint/freeze authority active, top-10 holders 40.9%, 9.7M holders,
  deep liquidity). `docs/screenshots/08-robolectric-usdc-v102.png`
- **Wallet screen**: renders "Connect with Seeker" (Seeker Connect /
  Mobile Wallet Adapter). Code path: `SeekerConnect.connect()` →
  `signMessages()` → Base58 signature shown; errors caught and shown
  as plain text; empty-account crash guarded (`firstOrNull`).
  `docs/screenshots/09-robolectric-wallet-v102.png`
- **Scanner screen**: permission-denied state renders with
  "Allow camera" / "Close scanner". Code: CameraX + ML Kit barcode,
  `extractAddress` on raw value, single-delivery via `AtomicBoolean`.
- **APK**: `pocketcheck.apk` v1.0.2 (versionCode 3, minSdk 26,
  package `com.pocketcheck_app`), 32,523,462 bytes,
  SHA-256 `a1962d11bc19be827ad1c64e6eacebd6a00612b1aabb339adea2ca4dcb632630`.
  No API key strings in the APK (checked dex contents).
- **Devnet RPC**: `getBalance` against `api.devnet.solana.com`
  returned a valid result (wallet balance path).

## Fixes in v1.0.2

- Holder/dev share no longer shows a "+" sign ("own 40.9%", was "+40.9%").
- Wallet dApp identity no longer the template placeholder
  (`yourdapp.com` → the public repo URL, name "PocketCheck").
- Scanner can no longer deliver a result twice.
- Corrupted watchlist storage no longer crashes the Watch tab.
- Internal version now matches the release (1.0.2 / code 3;
  the v1.0.1 asset still reported 1.0 internally).

## Not verified (honest limits)

- **Real-device install/launch of v1.0.2**: no KVM locally or on
  Kaggle; the earlier TCG software-emulator attempt booted but
  `adb install` failed (Broken pipe). The previous build was opened
  on the user's real phone; v1.0.2 changes are small and covered by
  the render/unit tests above, but that is not a device install.
- **Seeker Connect connect + sign on a real Seeker wallet**: needs
  the physical phone/wallet; only the UI and code path are verified.
- **Camera QR scan on a real camera**: only the permission screen
  and code path are verified; ML Kit decoding itself is Google's.
- Screenshots are Robolectric JVM renders with live network data,
  not device captures.
