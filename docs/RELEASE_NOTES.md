# PocketCheck v1.1.10 release notes

> v1.1.10 fixes a v1.1.9 startup crash: `String?.toFiniteDoubleOrNull()` called itself recursively (StackOverflow when trending pools loaded). It now delegates to `toDoubleOrNull()`. Regression test: ParseNumberTest. 52 unit tests passed. Real-device validation pending.


Release pending publication. versionCode 22, versionName 1.1.10.
APK/video links in README point at v1.1.10
(https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/tag/v1.1.10);
the v1.1.10 APK is built (32,891,207 bytes, SHA-256 589d49b5a992a707ce98705fc4a87b2d58dfd1805ff73b8f696925dbc9809edf, 52 unit tests passed) but the Release is not published yet.

Fixes from the morning audit + real-device findings:

- **Score saturation caps.** Points can no longer outvote red flags:
  mint+freeze authority both active caps at 39 (was able to reach ~95);
  a single active authority caps at 54; top-10 holders over 60% caps at 54
  (over 80%: 44); two critical unknowns cap at 74 (never 100 / never
  "Looks solid"), three at 59, four at 49. The liquidity ceiling is now a
  smooth log scale ($1K→39, $10K→54, $50K→69, $250K→84, $2M→100) with no
  $10K cliff, and liquidity points are smoothed the same way. Home badges
  use the same capped score.
- **Holdings health check is mainnet.** It reads mainnet token accounts via
  `getTokenAccountsByOwner` for both classic SPL and Token-2022 programs,
  merges duplicate mints, scores each holding, labels partial RPC failure
  as incomplete, and shows an honest empty state. The Devnet SOL balance is
  labeled separately.
- **Quote-pool chart.** When the selected pool quotes the checked token,
  the 24h chart is replaced with an explanation instead of drawing the
  other token's price.
- **Launcher icon.** Owner artwork re-centered inside the adaptive-icon
  safe zone (~66%, deep-blue background); legacy mipmap densities
  regenerated. Preview with circle/rounded crops: `docs/icon-preview-v119.png`.
- **Badge wording.** "Risk N" is now "Score N" (higher = safer) on trending
  pools and holdings.
- **Token extensions.** `getAccountInfo` results are validated by account
  owner/program and parsed type: only a real mint owned by a token program
  can prove "no extensions"; a token account or other account is unknown.
  Evidence label shortened to "Token extensions" with a fixed-width value
  column so rows no longer fold awkwardly.
- **Same-pool consistency.** Tapping a trending pool pins badge scoring and
  the result page to that exact pool, so buys/sells and 24h change match;
  the badge is only shown when the scored pool is the displayed pool.
- **Share card.** The PNG share intent now carries `image/png` plus a
  ClipData read grant through the chooser, so receiving apps can open and
  thumbnail the image instead of showing a "?" placeholder.
- **P1 hardening.** Shared-text address extraction no longer truncates a
  long base58 signature into a fake address; badge/holdings scoring is
  limited to 4 concurrent requests; NaN/Infinity inputs are treated as
  unknown everywhere (scoring and formatting); fallback-pool reserves are
  discounted (credited at most 5x 24h volume), never counted in full.

Unit tests: 50 defined (16 new counterexamples in `V119FixesTest`);
v1.1.10 tests have not been run yet in this change.
Not yet verified: v1.1.10 build, real-device run (icon, mainnet holdings,
badges, chart, share card), physical Seeker Seed Vault, notification tap.
