# PocketCheck — Demo Video Script (≤ 3 minutes)

Target length **2:40–2:55**. English voiceover, screen recording of the
real app on a Seeker (or emulator + MWA wallet). One take per segment;
cut on taps, not mid-sentence. Total spoken words ≈ 380 — comfortable
pace, no rushing.

> Fill in before recording: the two example token addresses below.
> Pick (1) an established, liquid Solana token and (2) a fresh/thin
> token that scores 🔴 — verify both scores in the app the same day,
> since liquidity and pool age change fast. Do not use a token you hold
> or are promoting.

---

## Script

### 0:00–0:15 — Hook

**On screen:** PocketCheck home screen, thumb hovering over "Paste token address".

**Say:**
> "Someone drops a token address in the chat. You have ten seconds to decide: is this interesting, or is this a trap? PocketCheck answers that on your Seeker — before you ape."

### 0:15–0:45 — The risky token (the core demo)

**On screen:** Paste the fresh/thin token address → tap Check → verdict screen appears. Slowly scroll the six checks.

**Say:**
> "I paste the mint address — or scan its QR code — and PocketCheck pulls live CoinGecko and GeckoTerminal data, plus on-chain checks. This one scores 82 out of 100: high risk. And it tells me why in plain English: liquidity is only a few thousand dollars, the pool is twenty minutes old, and the mint authority is still active — meaning supply can be inflated at any time. Every check shows its raw number, so I'm not trusting a black box."

*(Adjust the score/numbers to what is actually on screen. Never narrate numbers that differ from the recording.)*

### 0:45–1:10 — The established token (contrast)

**On screen:** Back → paste the established token → verdict screen, 🟢 band.

**Say:**
> "Compare an established token: deep liquidity, an old pool, mint and freeze authority revoked, holders spread out. Score in the green. PocketCheck never says 'safe' — it says fewer red flags, and shows its work: liquidity, pool age, authorities, holder concentration, sell pressure, and the GT Score."

### 1:10–1:35 — Trending pools

**On screen:** Trending tab → scroll → tap a pool → its token verdict opens.

**Say:**
> "Discovery works the other way too. Trending Solana pools, straight from GeckoTerminal — and one tap runs the same risk check before you even think about buying."

### 1:35–2:00 — Watchlist + alerts

**On screen:** Star a token from its verdict screen → Watchlist tab → show the alert threshold → (pre-triggered) local notification arrives / or show a notification already in the shade.

**Say:**
> "Star anything you're watching. PocketCheck keeps the watchlist on-device and sends a local notification when the price moves past your threshold. No account, no tracking, no server holding your list."

### 2:00–2:30 — Seeker Connect wallet

**On screen:** Wallet tab → Connect → wallet approval sheet → connected address + SOL balance → Sign message → wallet prompt → "signature returned by the wallet".

**Say:**
> "And it's built for Seeker. Connect with Seeker Connect, sign a message and show the signature your wallet returns — no transaction, no funds move — and see your SOL balance with its dollar value. Keys never leave the wallet."

### 2:30–2:50 — How it works + close

**On screen:** Back to home / verdict screen. Optional small overlay: "CoinGecko + GeckoTerminal data · Seeker Connect · key never in the APK".

**Say:**
> "Under the hood: CoinGecko's onchain data through a proxy, so the API key never ships inside the APK, and Solana RPC for authorities and holders. PocketCheck: paste, check, then decide. Thanks for watching."

**End card (2 s):** PocketCheck name + GitHub repo URL + "Market data by CoinGecko / GeckoTerminal".

---

## Recording checklist

**Before**
- [ ] Example tokens chosen and re-verified today: one 🟢/low score, one 🔴/high score; addresses saved in clipboard / notes for fast pasting (typing a mint on camera wastes 20 s).
- [ ] Proxy deployed and warmed: open Trending once so the first on-camera load is cached and fast.
- [ ] Wallet ready: Seeker Connect wallet installed, unlocked, small SOL balance visible (don't show a large balance; consider a fresh demo wallet).
- [ ] Watchlist pre-seeded with 2–3 tokens; one price-move notification pre-triggered or threshold set so it fires on cue.
- [ ] Phone: Do Not Disturb on, notifications from other apps off, battery > 50%, brightness up, font size default.
- [ ] Screen recorder set to portrait, highest resolution, mic test done (quiet room; voiceover can also be recorded after and laid over the screen capture — easier to hit the timing).
- [ ] No API keys, seed phrases, personal notifications, or private chats visible anywhere in frame.

**During**
- [ ] Speak the numbers that are actually on screen; if a score changed, re-record that segment.
- [ ] Pause ~1 s on each verdict screen so judges can read the score.
- [ ] Show real loading, but cut any wait longer than ~2 s in editing.
- [ ] Keep total runtime ≤ 3:00 including the end card — check the export, not the plan.

**After**
- [ ] Trim heads/tails, add captions/subtitles (many judges watch muted) — auto-captions reviewed for token names and numbers.
- [ ] End card with repo URL; description includes repo + APK links and "Market data by CoinGecko / GeckoTerminal".
- [ ] Upload unlisted/public per track rules; test the link in a private window (no login wall).
- [ ] Paste the final video URL into README "Download" section and the submission form.
