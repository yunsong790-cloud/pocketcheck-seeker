# PocketCheck v1.1.11 release notes

versionCode 23, versionName 1.1.11. Release publication and demo video are
separate final steps; README links point at the v1.1.11 release.

APK built: 32,907,591 bytes, SHA-256
853d128da6bd0b79a02ea924dc9f4ff0d5aead1876e25b024fb7212e0207b671,
60 unit tests passed, 0 failed (Kaggle build v44).
Signing certificate SHA-256 fingerprint:
E1:65:17:F4:68:4D:0E:9B:09:95:49:78:63:E2:69:EA:DF:1D:BF:9F:C2:EF:43:FA:99:AF:01:0E:AF:7D:67:61
(appended to the identity worker; old fingerprints retained, 12 total,
verified live in assetlinks.json).

Third-round three-model review fixes (reasonable items):
- Single critical unknown caps at 79 (extensions now critical); explicit
  risk signals cap (1/2/3+ -> 89/79/69); developer holding caps
  (>20/40/60% -> 64/49/39); top-10 at exactly 60% caps.
- Verdict band always matches score band; full plain-English reason shown
  on report first screen and share card, with checks-available coverage.
- Home badges keyed by pool address, shown incrementally; SOL price no
  longer blocks Trending; malformed trending entries skipped individually.
- Missing buy/sell counts are UNKNOWN, never zero; out-of-range business
  values (negative %, GT>100, negative FDV, future pool) are UNKNOWN.
- Reserve/volume discount is continuous (no 100x cliff); unknown volume
  is not zero volume; malformed pools response is a fetch failure, not
  "no pool"; tapped pool missing from list is disclosed in the report.
- Mint/freeze authority read from the on-chain mint account when readable;
  Token-2022 missing extensions array is UNKNOWN; inert extension configs
  (0 fee, null hook/delegate) are not flagged; pausable/mint-close added.
- Camera scanner releases camera + ML Kit scanner on close.
- Wallet switch cancels holdings job; unparsed holding accounts make the
  list incomplete; holdings wording is by token quantity, not value.
- Editing the address invalidates the old report; repeat share of the same
  address re-triggers; watchlist stores pool address and background merge
  preserves user edits; OHLCV chart uses timestamps (last ~24h only).
- Docs unified: one verification status, no contradictory test counts.

Not changed (recorded): debug signing for hackathon installability,
rule-based score weights (not calibrated), GT Score weight.
Not verified: v1.1.11 on device, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.
