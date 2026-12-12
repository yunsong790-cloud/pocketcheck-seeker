# PocketCheck v1.1.4 release notes

- Evidence-driven risk analysis: NORMAL / RISK / UNKNOWN checks with values, explanations, sources and check time.
- Insufficient-data handling: missing liquidity stays UNKNOWN; critical unknowns trigger an insufficient-data verdict; many unknowns cap the score.
- Pool selection prefers the checked token as base; quote-side pools do not supply the other asset's market cap or FDV.
- Wallet: Seeker Connect connection and message signing; the app displays the signature returned by the wallet and does not independently verify it. Balance is Devnet (test network).
- APK: pocketcheck.apk, 32,923,009 bytes, SHA-256 87be8f09d735598ab91678bb50273d34b3d64ff8588d85c42f3d9034e28d0c11.
- Signing certificate SHA-256 fingerprint: 8D:01:E2:C9:44:90:C2:D8:35:CE:F0:2E:B2:14:DF:5D:AB:8B:51:87:1E:F8:62:C8:E7:85:A6:2F:EB:7A:0C:E3.
- Not yet verified: physical Seeker Seed Vault, camera QR scan against a second screen, notification tap on a real device.
