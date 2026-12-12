# PocketCheck v1.1.5 release notes

- Evidence-driven risk analysis: NORMAL / RISK / UNKNOWN checks with values, explanations, sources and check time.
- Insufficient-data handling: missing liquidity stays UNKNOWN; critical unknowns trigger an insufficient-data verdict; many unknowns cap the score.
- Pool selection prefers the checked token as base; quote-side pools do not supply the other asset's market cap or FDV.
- Wallet: Seeker Connect connection and message signing; the app displays the signature returned by the wallet and does not independently verify it. Balance is Devnet (test network).
- APK: pocketcheck.apk, 32,923,013 bytes, SHA-256 fcf9ab4963bba705a16330a2e522261349528cafd74bddd705ecf7ea4dbbb355.
- Signing certificate SHA-256 fingerprint: 79:05:4A:28:D2:D8:ED:71:56:2A:0E:C4:2A:D0:B0:8D:C4:82:57:D1:E0:7D:0D:4C:D3:0D:89:06:EB:62:05:AA.
- Not yet verified: physical Seeker Seed Vault, camera QR scan against a second screen, notification tap on a real device.
