# Verification record (v1.1.10)

> v1.1.10 fixes a v1.1.9 startup crash: `String?.toFiniteDoubleOrNull()` called itself recursively (StackOverflow when trending pools loaded). It now delegates to `toDoubleOrNull()`. Regression test: ParseNumberTest. 52 unit tests passed. Real-device validation pending.


v1.1.10 device verification: PENDING (not yet built or installed on a real device).
versionCode 22, versionName 1.1.10. Release pending publication:
https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/tag/v1.1.10

Corrections to earlier claims:
- The v1.1.8 launcher icon was **clipped on a real device**; the earlier
  "adaptive icon complete, not clipped" line described the v1.1.6/v1.1.7
  artwork and did not hold for the v1.1.8 owner artwork. In v1.1.10 the
  foreground is shrunk into the ~66% adaptive safe zone on a deep-blue
  background, legacy densities regenerated; simulated circle/rounded crops
  are in `docs/icon-preview-v119.png`. On-device confirmation still pending.
- Holdings health check previously read Devnet token accounts; v1.1.10 reads
  mainnet (`getTokenAccountsByOwner`, classic SPL + Token-2022). Not yet
  verified on device.

Verified on a real Android device in earlier versions (unchanged paths):
- USDC check with evidence groups; small-token unknowns shown, not treated as safe.
- Fake Wallet connection, identity verification and message signing; Devnet balance labelled.
- Camera QR scan and gallery QR import.

Unit tests: 50 defined in total; 16 new v1.1.10 counterexamples in
`V119FixesTest` (authority/unknown/top-10 caps, liquidity-cliff smoothness,
quote-chart guard, mint validation, same-pool selection, share spec,
signature extraction, NaN handling, fallback discount, holdings merging).
The v1.1.10 test suite has not been run yet in this change; the last run
result on record is 34 passed in the v1.1.8 Kaggle build (v40).

Not verified: v1.1.10 build and real-device run (icon, mainnet holdings,
Score badges, quote-pool chart note, share card thumbnail),
physical Seeker Seed Vault, notification tap.
