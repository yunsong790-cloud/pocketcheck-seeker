# Verification record (v1.1.21)

Single current status. Historical results are labeled by version; nothing
below mixes versions.

## Current version
- versionCode 33, versionName 1.1.21.
- Build/tests: see `docs/RELEASE_NOTES.md` for the final APK size, SHA-256
  and unit-test count of this exact build.
- v1.1.21 device verification: not yet run (pending user install check).
- v1.1.19 emulator retest 2026-12-13: changed pages passed (chart Low/High chips, evidence wrap, watchlist quick-add, issuer banner, CTA contrast).
- v1.1.18 emulator retest 2026-12-13: 5 key fixes passed (USDC 73, watch add, scanner return, chart scale, no crash).
- v1.1.16 device-verified 2026-12-13 (per-tab icon colors on Check/Watch/Wallet screens; user then asked for a full Claude color review, addressed in v1.1.17).
- v1.1.17 emulator full test 2026-12-13 (InstaBox AVD, 22 screenshots, no crash; issues fixed in v1.1.18).
- v1.1.15 device-verified 2026-12-13 (premium redesign screens; user asked
  for distinct per-tab icon colors, addressed in v1.1.16).
- v1.1.14 result screen device-verified 2026-12-13 (one-line evidence,
  two-column market details, colored chart; user asked for a more premium
  look, addressed in v1.1.15 visual-only redesign).
- v1.1.13 home screen device-verified 2026-12-13 (badges shown).

## Device-verified in v1.1.12 (2026-12-13, real Android phone)
- Home Trending load and incremental Score badges on trending pools.
- Tapping a trending pool opens the report for that same pool.
- Full plain-English verdict shown on the report first screen.
- Launcher icon complete and centered.
- Mainnet holdings check on an empty wallet: honest empty state.
- Wallet connection and message signing (signature returned and shown).

## Device-verified in earlier versions
- USDC / BONK / small-token checks with evidence groups and UNKNOWN states.
- Camera QR scan (fast, no issues) and gallery QR import.
- Fake Wallet identity verification after certificate registration.
- Share sheet opens with result card.

## Not verified
- v1.1.21 on device (see above).
- Physical Seeker Seed Vault.
- Notification delivery/tap on device.
- Non-empty mainnet holdings list on device.
