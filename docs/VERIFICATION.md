# Verification record (v1.1.11)

Single current status. Historical results are labeled by version; nothing
below mixes versions.

## Current version
- versionCode 23, versionName 1.1.11.
- Build/tests: see `docs/RELEASE_NOTES.md` for the final APK size, SHA-256
  and unit-test count of this exact build.
- v1.1.11 device verification: not yet run (pending user install check:
  cold start, home badges, report verdict text, wallet holdings).

## Device-verified in v1.1.10 (2026-12-13, real Android phone)
- Cold start and home Trending load (v1.1.9 startup crash fixed).
- Launcher icon complete and centered.
- Score badges on trending pools.
- Wallet connection and message signing (signature returned and shown).
- Mainnet holdings check on an empty wallet: honest empty state.

## Device-verified in earlier versions
- USDC / BONK / small-token checks with evidence groups and UNKNOWN states.
- Camera QR scan (fast, no issues) and gallery QR import.
- Fake Wallet identity verification after certificate registration.
- Share sheet opens with result card.

## Not verified
- Physical Seeker Seed Vault.
- Notification delivery/tap on device.
- Non-empty mainnet holdings list on device.
- v1.1.11 on device (see above).
