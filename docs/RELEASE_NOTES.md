# PocketCheck v1.0.1 — GitHub Release preparation

Prepared 2026-12-11 for the Superteam Earn Long Tail Seeker submission.
The Release itself (browser upload) is done by the parent agent / user;
this file is the exact asset list and copy to use.

## Release to create

- Repository: https://github.com/yunsong790-cloud/pocketcheck-seeker
- Tag: `v1.0.1`
- Title: `PocketCheck v1.0.1`
- Release page (after creation):
  https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/tag/v1.0.1

## Assets to upload

| Asset | Local path | Size | SHA-256 |
|---|---|---|---|
| `pocketcheck.apk` | `pocketcheck.apk` (repo root, local only) | 32,523,462 bytes (32.5 MB) | `2f3521113cdf561b9fea6296cb1c636c5f96a969405c19b79b3a948bbe205f4f` |
| `demo-composite.mp4` | `docs/demo-composite.mp4` (local only) | 2,131,784 bytes, 85 seconds | `994f945c0a3cf207062492a37f6c154b478a20b71bbda523a360fb6f91343b5c` |

Public download URLs once uploaded (already linked from README):

- APK: https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/download/v1.0.1/pocketcheck.apk
- Demo: https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/download/v1.0.1/demo-composite.mp4

> ⚠️ Version note: source `versionName` was bumped to `1.0.1`
> (`versionCode` 2) in this commit. The local APK above was built
> before that bump and still reports version `1.0` internally.
> Rebuild the APK from this commit before uploading if the internal
> version must read 1.0.1; otherwise upload as-is and the mismatch is
> only the internal version string. Do not claim the uploaded binary
> is 1.0.1 unless it was rebuilt.

> Demo labeling: `demo-composite.mp4` is an 85-second composite demo,
> not a device screen recording. Keep that label in the submission.

## Release description (copy-paste)

```markdown
PocketCheck v1.0.1 — scan before you buy.

Native Android app for Solana Seeker: scan a QR or paste a token mint
and get a 0–100 safety score with a plain-English verdict, powered by
CoinGecko / GeckoTerminal market data, with Seeker Connect wallet
connection and message signing. No API key in the APK; trending pools
use the keyless public GeckoTerminal endpoint.

- pocketcheck.apk (32.5 MB, debug-signed, minSdk 26, package com.pocketcheck_app)
- demo-composite.mp4 (85-second composite demo, not a device recording)

Market data by CoinGecko / GeckoTerminal. Not financial advice.
```

## Upload steps (browser, parent agent)

1. Open https://github.com/yunsong790-cloud/pocketcheck-seeker/releases/new
2. Tag `v1.0.1`, title `PocketCheck v1.0.1`, paste the description above.
3. Attach `pocketcheck.apk` and `demo-composite.mp4` (exact filenames —
   README links depend on them).
4. Publish, then open both download URLs in a private window to verify
   they download without login.
5. Paste the Release / APK / demo URLs into the Superteam submission form.
