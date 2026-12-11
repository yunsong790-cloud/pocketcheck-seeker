# PocketCheck — Superteam Earn Long Tail Seeker: Submission Checklist

Work top to bottom. Items marked ⏰ are hard deadlines — do those first,
even before the app is finished.

---

## ⏰ Time-critical

- [ ] **CoinGecko Analyst key application form — deadline Dec 12, 23:59 UTC**
      (= Dec 13, 07:59 Beijing time). Submit the form before this even
      if the app is still in progress; a missed form cannot be fixed later.
      - [ ] Form submitted, confirmation screenshot/email saved.
      - [ ] Key received → stored ONLY as the proxy secret
            (`cd proxy && npx wrangler secret put COINGECKO_API_KEY`).
            Never in the APK, never in git, never in chat/screenshots.
      - [ ] `COINGECKO_PLAN=analyst` confirmed in `proxy/wrangler.toml`.
- [ ] **KYC ready** — prize payout typically requires identity
      verification. Prepare ID documents in advance and complete KYC as
      soon as the platform asks; don't let payout verification become
      the bottleneck after judging. (Use only the platform's official
      KYC flow — never send ID documents to anyone over chat/email.)
- [ ] Track submission deadline noted with timezone conversion, and a
      personal deadline set **at least 6 hours earlier** for upload problems.

## App completeness

- [ ] Paste token address → risk score + plain-English verdict works end-to-end on a real device.
- [ ] QR scan path works (camera permission requested gracefully, denial handled).
- [ ] All six checks display real values: liquidity, pool age, mint/freeze authority, holder concentration, sell pressure, GT Score. Missing data shows "unknown", never a fake 0.
- [ ] Trending pools load; tapping a pool opens that token's verdict.
- [ ] Watchlist: add/remove persists across app restarts; price-move local notification fires (test with a low threshold).
- [ ] Seeker Connect: connect wallet, sign message, signature verified, SOL balance (+ USD) shown; disconnect works.
- [ ] Error states are human: invalid address, token not found, no pools, offline, proxy/rate-limit error — no crashes, no raw stack traces.
- [ ] CoinGecko / GeckoTerminal attribution visible in-app on data screens.
- [ ] "Not financial advice" disclaimer visible on the verdict screen.
- [ ] Tested on Seeker hardware if available; otherwise emulator + MWA wallet, and noted honestly in the submission.

## Proxy & secrets

- [ ] Proxy deployed (`proxy/README.md`); `/health`, trending pools, and `simple/price` verified with `curl`.
- [ ] Non-allowlisted path returns 404 (verified with `curl`).
- [ ] App points at the production proxy URL (`PROXY_BASE_URL`), not localhost.
- [ ] **No API key in the APK:** unzip/inspect the release APK and grep for the key and for `x-cg-` header strings — must be absent.
- [ ] **No secrets in git history:** `.env`, `.dev.vars`, `local.properties`, keystores are git-ignored; grep the repo for `CG-` before pushing.
- [ ] `.env.example` present, placeholder values only.

## GitHub (public repo)

- [ ] Repository is **public** and opens in a private/incognito window without login.
- [ ] README complete: what it does, screenshots, APK link, setup steps that actually work from a clean clone.
- [ ] README sections present: **How CoinGecko API is used**, **How Solana Mobile is used**.
- [x] 4 screenshots in `docs/screenshots/`, linked from README (composite preview renders, labeled as such; replace with device captures if available).
- [ ] LICENSE file added.
- [x] No leftover TODO placeholders in README (APK + demo links point at the v1.0.1 GitHub Release assets; see `docs/RELEASE_NOTES.md`).
- [ ] Clean-clone test: `git clone` → follow README setup → app builds.

## APK

- [ ] Release APK built (`./gradlew assembleRelease`), signed, installs on a clean device.
- [ ] APK hosted at a public link (GitHub Release v1.0.1, assets prepared in `docs/RELEASE_NOTES.md`) — upload + private-window test pending (parent agent browser step).
- [ ] APK link pasted into README and the submission form.
- [ ] Version name/code bumped appropriately; app label/icon are PocketCheck-branded, not template defaults.

## Demo video (≤ 3 minutes)

- [x] Demo file ready: `docs/demo-composite.mp4`, 85 seconds (composite demo, labeled not a device recording).
- [ ] Shows: risky-token verdict, established-token contrast, trending pools, watchlist alert, Seeker Connect connect + sign message + SOL balance.
- [ ] Captions/subtitles added and checked.
- [ ] Uploaded; link opens without login (tested in private window).
- [ ] Video link pasted into README and the submission form.

## Submission form

- [ ] Project name, one-line pitch, and description written (reuse README intro; mention CoinGecko data + Seeker Connect explicitly).
- [ ] Links all filled and re-tested after pasting: GitHub repo, APK, demo video.
- [ ] Track/category = Long Tail Seeker; any required tags/fields completed.
- [ ] Team X account: @aogirlsy (provided by user 2026-12-11).
- [ ] Wallet address for payout double-checked character by character (paste, don't type).
- [ ] Submitted **before** the personal early deadline; confirmation screenshot saved.
- [ ] After submitting: re-open the public submission page and click every link as a judge would.
