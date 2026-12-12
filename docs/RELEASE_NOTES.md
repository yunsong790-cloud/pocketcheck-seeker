# PocketCheck v1.1.7 release notes

- Evidence-driven risk analysis: NORMAL / RISK / UNKNOWN checks with values, explanations, sources and check time.
- Insufficient-data handling: missing liquidity stays UNKNOWN; critical unknowns trigger an insufficient-data verdict; many unknowns cap the score.
- Pool selection prefers the checked token as base; quote-side pools do not supply the other asset's market cap or FDV.
- Wallet: Seeker Connect connection and message signing; the app displays the signature returned by the wallet and does not independently verify it. Balance is Devnet (test network).
- APK: pocketcheck.apk, 32,761,201 bytes, SHA-256 05110f5fae18479f66eb504299cfe07cf64961691a9fe4530593a727ba77416b.
- Signing certificate SHA-256 fingerprint: F0:C9:56:CE:4E:5F:5E:D0:C1:C2:7D:21:EA:AD:9F:F0:76:6F:B2:EC:61:FD:38:15:6B:68:97:D1:5A:EF:BF:1B.
- Not yet verified: physical Seeker Seed Vault, camera QR scan against a second screen, notification tap on a real device.
