# Verification record (v1.1.4)

Verified on a real Android device:
- SOL check selects SOL / USDC Orca pool; evidence groups render.
- USDC check: 66/100 Review advised, 3 risk, 7 passed, 3 unknown (2026-12-12).
- Small token with incomplete data: unknown checks shown, not treated as safe.
- Fake Wallet connection and message signing; Devnet balance labelled as test network.
- Offline error message and repeated queries (v1.1.0, unchanged paths).
- Launcher adaptive icon complete, not clipped.

Unit tests: 28 tests passed in the v1.1.4 Kaggle build.

Not verified: physical Seeker Seed Vault, camera QR scan against a second screen, notification tap, Fake Wallet authorization-page identity verification (cause unknown).
