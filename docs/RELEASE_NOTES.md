# PocketCheck v1.1.20 release notes

versionCode 32, versionName 1.1.20. Release publication and demo video are
separate final steps; README links point at the v1.1.20 release.

APK built: 32,944,243 bytes, SHA-256
2bde95a2cfeb364146ce9b272e08185230d5d5dba6fa371327eb21d441f30270,
86 unit tests passed, 0 failed (Kaggle build v60,
yunshen123/pocketcheck-apk-build).
Signing certificate SHA-256 fingerprint:
81:1E:76:3A:A4:AF:71:9A:A0:99:6E:8F:64:D6:3E:F8:5E:E7:82:10:EB:28:0C:FF:92:2D:94:EF:D7:F6:14:88
(appended to the identity worker; old fingerprints retained, 22 total,
verified live in assetlinks.json).

v1.1.20 Gemini polish (zero big changes, visual + one summary sentence;
no scoring changes):
- Score ring: faint same-color halo under a gradient arc with round caps
  (StrokeCap.Round) — a risk gauge, not a plain progress ring.
- Card hierarchy by lightness: core verdict card lifted with a faint
  diagonal gradient (#1E2438 -> #141927) and slightly stronger border;
  secondary cards (evidence, chart, market details) sit darker
  (#11141F) with fainter borders instead of hard border separation.
- One plain-English sentence under the score ring ("IN PLAIN ENGLISH"):
  concentrated + thin pool is blunt ("getting out could be hard"),
  recognized stablecoins say issuer controls are normal and not to judge
  them like a new memecoin, honeypot/unknown/solid cases each get one
  honest line that never contradicts the score band.
- Share card is now a compact vertical 1080x1350 image: PocketCheck
  header, Score badge pill, token + short mint/pool, score ring with
  halo, verdict band, plain-English summary, checks/unknown counts and
  "Data by CoinGecko" credit — readable on X / group chats.
- Demo-video config gains the pain-point opening scene (first 10s:
  long-tail rug / shallow-pool hook before cutting to the app).

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key,
launcher-icon artwork change.
Not verified: v1.1.20 on device/emulator, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.19 release notes

versionCode 31, versionName 1.1.19. Release publication and demo video are
separate final steps; README links point at the v1.1.19 release.

APK built: 32,944,239 bytes, SHA-256
5a7413f3cc7a24bbb3659022c9588354d99dd2028f5a240d08ec5e9d2a300eb2,
82 unit tests passed, 0 failed (Kaggle build v59,
yunshen123/pocketcheck-apk-build; v58 was superseded before delivery).
Signing certificate SHA-256 fingerprint:
37:BD:66:1E:1D:3A:37:72:EC:4A:7C:F4:D7:FB:AC:7F:88:02:AF:BD:15:D8:79:E6:F9:B4:63:EF:D5:06:8A:CB
(appended to the identity worker; old fingerprints retained, 21 total,
verified live in assetlinks.json).

v1.1.19 UI-review polish (visual only, no scoring changes):
- Sparkline scale: "24h ago / Now" on its own row; Low and High are
  separate left/right chips with ellipsis guard, no more run-together
  overflow on tiny prices.
- Evidence rows: titles wrap to 2 lines instead of truncating (Trade
  counts), value column narrowed, shared 20sp line height and fixed
  chevron slot so icon/label/value baselines match across
  risk/passed/unknown; Check screen gains bottom padding so the last
  row is not half-covered by the nav bar.
- Watchlist empty state: quick-add USDC / BONK example buttons fill the
  space and lower first-use cost.
- Recognized issuer stablecoins (USDC/USDT/PYUSD) get a separate cyan
  issuer-mechanism banner apart from the score, explaining why the
  verdict may still be yellow (holder concentration / unknowns).
- Primary CTA buttons are taller (52dp), semibold, explicit indigo;
  secondary outlined buttons use dimmer border and secondary text.
- Tabular figures (tnum) on every type style so numeric metrics align
  vertically; card borders are restrained low-alpha cold violet;
  maxLines/softWrap guards on key labels.

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key,
launcher-icon artwork change.
Not verified: v1.1.19 on device/emulator, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.18 release notes

versionCode 30, versionName 1.1.18. Release publication and demo video are
separate final steps; README links point at the v1.1.18 release.

APK built: 32,927,855 bytes, SHA-256
b3b38f94a97f80f0f698bdb92fa937d5912c24ce6f66d5d3f60f3e284e405d21,
81 unit tests passed, 0 failed (Kaggle build v57,
yunshen123/pocketcheck-apk-build; v55/v56 had 2 test failures, fixed).
Signing certificate SHA-256 fingerprint:
0D:19:6E:DB:F0:0A:C6:B3:6F:F5:AF:D5:0F:DF:98:2F:FC:FA:F6:51:3C:BE:B2:B5:7A:CA:1D:5A:82:7B:48:3A
(appended to the identity worker; old fingerprints retained, 20 total,
verified live in assetlinks.json).

v1.1.18 fixes every issue from the v1.1.17 emulator full test:
- Scoring: exact-mint recognized issuer stablecoins (Circle USDC, Tether
  USDT, Paxos PYUSD) no longer get memecoin authority caps; issuer
  mint/freeze is labeled Issuer-controlled with issuer-trust wording.
  Official USDC no longer scores 39/Risky below a new memecoin.
  Quote-pool trade/price/FDV unknowns count once toward the coverage cap
  (one scope limitation), not three times.
- Data consistency: sparkline headline % is the same pool 24h change as
  evidence/market details; checked line shows seconds and source scope;
  chart gains 24h-ago/now and low/high labels.
- Watch entry: "Watch this token" now sits right under the verdict;
  Watchlist empty state says where to add.
- Navigation: Check screen state survives tab switches and scanner
  close (scanner is an overlay); closing the scanner no longer
  re-checks a stale token over the last result.
- Polish: evidence values wrap instead of truncating, extension values
  shortened with names in the explanation, report shows short mint,
  wallet footer bottom padding, accessibility descriptions on evidence
  and empty-state icons, singular/plural age ("1 day"), capitalized
  verdict reasons.

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key,
launcher-icon artwork change.
Not verified: v1.1.18 on device/emulator, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.17 release notes

versionCode 29, versionName 1.1.17. Release publication and demo video are
separate final steps; README links point at the v1.1.17 release.

APK built: 32,927,855 bytes, SHA-256
5e5bbf3d1308893b6d756e39b0bdf6ccdf02b79672d7d4a8bb1a632ff60bd290,
77 unit tests passed, 0 failed (Kaggle build v54,
yunshen123/pocketcheck-apk-build).
Signing certificate SHA-256 fingerprint:
48:84:E5:C5:74:D0:80:88:43:35:9C:7B:49:49:FF:01:67:67:91:8D:73:81:71:72:BF:45:60:2C:40:AA:C9:BD
(appended to the identity worker; old fingerprints retained, 19 total,
verified live in assetlinks.json).

v1.1.17 Claude color-review redesign (visual only, no logic changes):
- Palette: background #0B0D14, card #151925, border #232838, brand indigo
  #7C7FF5, accent cyan #56C2D6, text #EDEEF3/#A3A8B8/#6B7183, success
  #3DD68C, warning #F2B544, danger #F2555A. Green means safety/up only;
  primary buttons are indigo with dark text.
- No outer glow, no hard-edged background blobs (one faint 8% top glow),
  no gradient hero or gradient score ring; layering by surface lightness
  plus hairline borders. Example chips neutral, SOL chip cyan.
- Empty-state icons: 64dp low-alpha container (14%) + 24% ring + linear
  icon in page color (Check indigo, Watch amber, Wallet cyan). Header
  uses the indigo-to-cyan shield mark with no circle badge; launcher
  icon artwork unchanged.
- Type: Semibold (600) max, tabular numbers, card corner 16, button/input
  corner 12, button height 48, card padding 16, bottom bar solid with
  hairline top border and indigo selection, header divider removed.

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key,
launcher-icon artwork change.
Not verified: v1.1.17 on device, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.16 release notes

versionCode 28, versionName 1.1.16. Release publication and demo video are
separate final steps; README links point at the v1.1.16 release.

APK built: 32,923,975 bytes, SHA-256
7f0c36234df260c6dd55a47518a6dd7106be78fa8d37b5eaf0aeae072b5ca651,
77 unit tests passed, 0 failed (Kaggle build v52,
yunshen123/pocketcheck-apk-build).
Signing certificate SHA-256 fingerprint:
DA:EB:DD:8C:E4:E5:0F:0B:E7:8D:49:0F:05:8D:5C:75:75:B6:8A:C8:7D:91:25:9A:63:59:EC:21:D1:90:06:71
(appended to the identity worker; old fingerprints retained, 17 total,
verified live in assetlinks.json).

v1.1.16 per-tab icon identity (visual only, no logic changes):
- Large empty-state icons now have distinct theme colors: Check = blue
  gradient (shield), Watch = orange gradient (bell), Wallet = violet
  gradient (wallet), each with a matching ring; home keeps blue-violet.

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key.
Not verified: v1.1.16 on device, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.15 release notes

versionCode 27, versionName 1.1.15. Release publication and demo video are
separate final steps; README links point at the v1.1.15 release.

APK built: 32,923,975 bytes, SHA-256
4ee724501fdcfb11326c8aee03e89f5e0500564fa87cbb9d3c38d27964ac4973,
77 unit tests passed, 0 failed (Kaggle build v51,
yunshen123/pocketcheck-apk-build).
Signing certificate SHA-256 fingerprint:
E0:C3:63:63:D7:84:1E:3C:52:BC:49:F0:17:22:44:D5:31:AE:80:33:55:9B:49:26:A8:59:10:F8:DB:63:44:60
(appended to the identity worker; old fingerprints retained, 16 total,
verified live in assetlinks.json).

v1.1.15 premium visual redesign (visual only, no logic changes):
- Palette matched to the blue-violet shield launcher icon: deep-space
  blue base with ambient blue/violet glows; mint reserved for the primary
  action and pass/positive states.
- Glass-style cards: translucent surfaces, gradient hairline borders,
  soft violet shadows, unified 22dp corners.
- Score ring: gradient arc (score color into violet) with a soft glow,
  larger tabular score number.
- Stronger type hierarchy (extra-bold tight headlines, tabular figures),
  roomier spacing and padding throughout.
- Frosted bottom navigation with violet selection indicator; home hero
  uses a three-stop blue-violet gradient; share card backdrop matches.

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key.
Not verified: v1.1.15 on device, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.14 release notes

versionCode 26, versionName 1.1.14. Release publication and demo video are
separate final steps; README links point at the v1.1.14 release.

APK built: 32,923,975 bytes, SHA-256
3baf7f08160bb9a6709e157d4383ca5bb5234172a18092dc18c8cea0bdf4389c,
77 unit tests passed, 0 failed (Kaggle build v50,
yunshen123/pocketcheck-apk-build).
Signing certificate SHA-256 fingerprint:
E8:B4:76:D4:F4:F5:B4:54:8B:E1:B2:C7:04:57:08:51:C1:4C:53:2B:34:4C:9A:E6:10:2D:22:5E:40:13:54:E4
(appended to the identity worker; old fingerprints retained, 15 total,
verified live in assetlinks.json).

v1.1.14 UI declutter (Jupiter safety-card / Phantom reference):
- Evidence checks are one line each (icon + name + value); explanation
  expands on tap; sources merge into one footer line per card.
- Score card keeps one verdict sentence plus one meta line
  (checks count / risk signals / unknown), no repeated lines.
- Market details is a two-column grid of big numbers with small labels
  (liquidity, 24h volume, 24h change, pool age).
- Price chart shows colored 24h change and an area fill under the line.
- Home copy shortened; list prices use compact ~4-significant-figure
  formatting (full precision stays in reports).
- Wallet disconnected state fills the blank with an "After connecting"
  card; copy shortened. No scoring or data logic changed.

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key.
Not verified: v1.1.14 on device, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.13 release notes

versionCode 25, versionName 1.1.13. Release publication and demo video are
separate final steps; README links point at the v1.1.13 release.

APK built: 32,923,975 bytes, SHA-256
477e58f08da52f0d12c5cad9acbb5d7e0a5546b88909c9ff28cbc6c66fe1b15c,
76 unit tests passed, 0 failed (Kaggle build v49,
yunshen123/pocketcheck-apk-build; v48 had 2 test failures, fixed and rerun).
Test sources are in `app/src/test/java/com/pocketcheck_app/` (13 files,
including `V1113ReviewFixesTest.kt` covering the new caps/smoothing below);
run with `./gradlew :app:testDebugUnitTest`. The APK was assembled from the
same source tree in the same Kaggle run (`:app:assembleRelease`).
Signing certificate SHA-256 fingerprint:
50:14:71:6D:52:2B:56:0A:6E:54:F3:10:3F:F2:70:0D:34:2B:02:F8:77:15:1E:05:27:A9:52:0E:A8:23:7A:40
(appended to the identity worker; old fingerprints retained, 14 total,
verified live in assetlinks.json).

v1.1.13 fixes (GPT v1.1.12 review, reasonable items F02-F27 + F29):
- Scoring credibility: one critical UNKNOWN caps at 74 (never green);
  unknown-count ceiling 94/89/84/74/54 (100 needs complete evidence);
  24h crash caps smoothly (-40%->74, -80%->54), pump >100% caps at 74;
  zero/near-zero sells earn no credit and are flagged; Top-10 ceiling is
  smooth (40%->89, 50%->74, 60%->54, no 60% cliff); GT Score near 0 caps
  smoothly (GT 0->54).
- Token age is always an "at least" lower bound with a named source
  (signature history never proves creation); liquidity credited for scoring
  is disclosed whenever below the reported reserve, including FDV evidence.
- Query state: clearing/editing during a check invalidates the request and
  re-enables the button; notification taps keep the monitored pool;
  background score-drop alerts distinguish missing data from new risk and
  do not overwrite the baseline with thinner data.
- Holdings: found/priced/value-unknown coverage shown; at most 50 quoted
  (largest quantities first) with progress, never claimed as a full-wallet
  top 10 when unquoted holdings remain.
- Share card shows shortened mint (and pool) address; extension wording
  distinguishes configuration presence from confirmed effect; invalid
  price changes (<-100%) are UNKNOWN on every screen.
- Performance: info/pools/mint fetched in parallel; token-age walk is
  time-budgeted, cached, skipped when the oldest pool already proves
  >180d, and lighter for home badges.
- Docs: v1.1.12 real-device results recorded in VERIFICATION.md.

Not done in this version (separate final steps / decisions): GitHub Release,
demo video, Superteam submission update, formal release signing key.
Not verified: v1.1.13 on device, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---

# PocketCheck v1.1.12 release notes

versionCode 24, versionName 1.1.12. Release publication and demo video are
separate final steps; README links point at the v1.1.12 release.

APK built: 32,907,591 bytes, SHA-256
ada5bf93622bd89305e75b6aeb84a713c2f1bdd1d0c78521064f6f369bd05849,
65 unit tests passed, 0 failed (Kaggle build v47).
Signing certificate SHA-256 fingerprint:
FF:88:FF:1F:C4:0D:C7:F6:35:E4:94:9F:9B:82:CD:1D:5C:73:5F:12:1B:BE:B2:4B:A3:17:6F:AB:45:72:9B:46
(appended to the identity worker; old fingerprints retained, 13 total,
verified live in assetlinks.json).

v1.1.12 fixes (last two reasonable review items):
- Mainnet holdings are quoted per token and sorted by USD value; the top
  10 by value are scored/shown. Holdings whose price cannot be quoted sort
  last and display "value unknown" (never $0).
- Token age replaces pool age in scoring: bounded mainnet
  getSignaturesForAddress walk plus oldest-known-pool lower bound, shown
  as "at least" when exact creation cannot be proven. A lower bound can
  earn credit but never a brand-new penalty; unproven token age falls
  back to selected-pool age, honestly labeled as pool age.

Not verified: v1.1.12 on device, physical Seeker Seed Vault,
notification tap, non-empty mainnet holdings on device.

---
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
