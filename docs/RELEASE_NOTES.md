# PocketCheck v1.1.6 release notes

- Evidence-driven risk analysis: NORMAL / RISK / UNKNOWN checks with values, explanations, sources and check time.
- Insufficient-data handling: missing liquidity stays UNKNOWN; critical unknowns trigger an insufficient-data verdict; many unknowns cap the score.
- Pool selection prefers the checked token as base; quote-side pools do not supply the other asset's market cap or FDV.
- Wallet: Seeker Connect connection and message signing; the app displays the signature returned by the wallet and does not independently verify it. Balance is Devnet (test network).
- APK: pocketcheck.apk, 32,761,201 bytes, SHA-256 b5422b5c5a4f1d7d1a391cb84432f9b572422b1784bbb5c67367bd11582c0bfd.
- Signing certificate SHA-256 fingerprint: C3:88:6E:E0:F2:C9:ED:15:8E:F2:B8:2A:85:AD:C5:FD:BA:EC:D4:14:25:6C:5C:F3:DD:32:F0:BB:F6:99:DD:27.
- Not yet verified: physical Seeker Seed Vault, camera QR scan against a second screen, notification tap on a real device.
