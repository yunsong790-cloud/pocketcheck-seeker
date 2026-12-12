# PocketCheck v1.1.3 release notes

- Evidence-driven risk analysis: NORMAL / RISK / UNKNOWN checks with values, explanations, sources and check time.
- Insufficient-data handling: missing liquidity stays UNKNOWN; critical unknowns trigger an insufficient-data verdict; many unknowns cap the score.
- Pool selection prefers the checked token as base; quote-side pools do not supply the other asset's market cap or FDV.
- Wallet: Seeker Connect connection and message signing; the app displays the signature returned by the wallet and does not independently verify it. Balance is Devnet (test network).
- APK: pocketcheck.apk, 32,923,013 bytes, SHA-256 4a8f9fbd5ca831b8c6fbb73b9de2505baf83b8be90671df506588ba269194f67.
- Signing certificate SHA-256 fingerprint: 1C:91:7D:AE:62:DA:49:D1:B4:66:65:E2:2E:BC:50:46:46:9E:4C:A8:35:6C:76:2D:52:39:00:F5:99:C7:7F:D6.
- Not yet verified: physical Seeker Seed Vault, camera QR scan against a second screen, notification tap on a real device.
