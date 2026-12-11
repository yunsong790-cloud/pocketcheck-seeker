# PocketCheck Proxy — CoinGecko API key stays server-side

A tiny Cloudflare Worker that sits between the PocketCheck app and the
CoinGecko API:

```
PocketCheck app ──▶ this Worker ──▶ CoinGecko API
                    · key in Worker secret store
                    · GET-only path allowlist
                    · query-param allowlist
                    · short edge cache
```

**Why:** anything inside an APK can be extracted. If the CoinGecko key
shipped in the app, anyone could pull it out and burn the plan quota.
The app only knows this Worker's public URL — which is safe to ship.

## What it allows

Only the exact `GET` paths PocketCheck calls (Solana onchain token /
pools / token-info / trending & new pools / single pool, plus
`simple/price` and `ping`). Everything else returns `404 not_allowlisted`.
Client-sent API-key headers are stripped, never forwarded; the only key
sent upstream comes from the Worker secret. Responses are edge-cached
30–300 s depending on the route to protect rate limits.

Plan handling (`COINGECKO_PLAN` var in `wrangler.toml`):

| Plan | Upstream | Header |
|---|---|---|
| `analyst` / `pro` | `https://pro-api.coingecko.com` | `x-cg-pro-api-key` |
| `demo` | `https://api.coingecko.com` | `x-cg-demo-api-key` |

> Onchain (GeckoTerminal) endpoints require a paid plan — Analyst or
> above. The Demo plan will not serve PocketCheck's core screens.

## Deploy (one time, ~5 minutes)

Prerequisites: a free Cloudflare account and Node.js 18+.

```bash
cd proxy
npm install
npx wrangler login

# Store the key as a secret — you will be prompted to paste it.
# It is encrypted by Cloudflare and never appears in git or wrangler.toml.
npx wrangler secret put COINGECKO_API_KEY

npm run deploy
```

Wrangler prints your Worker URL, e.g.
`https://pocketcheck-proxy.<your-subdomain>.workers.dev`.
Put that URL in the app config as `PROXY_BASE_URL` (see the top-level
README / `.env.example`). That URL is public and safe in the APK.

## Verify

```bash
# Liveness
curl https://pocketcheck-proxy.<your-subdomain>.workers.dev/health

# Trending Solana pools (allowlisted)
curl "https://pocketcheck-proxy.<your-subdomain>.workers.dev/api/v3/onchain/networks/solana/trending_pools"

# SOL price (allowlisted)
curl "https://pocketcheck-proxy.<your-subdomain>.workers.dev/api/v3/simple/price?ids=solana&vs_currencies=usd"

# Anything else must be rejected
curl -i "https://pocketcheck-proxy.<your-subdomain>.workers.dev/api/v3/coins/bitcoin"
# -> 404 {"error":"not_allowlisted", ...}
```

## Local development

```bash
cd proxy
cp .dev.vars.example .dev.vars   # then put your real key in .dev.vars (git-ignored)
npm run dev                      # http://localhost:8787
```

Point the app's `PROXY_BASE_URL` at your machine's LAN IP while testing
on a physical Seeker (the phone cannot reach your computer's `localhost`).

## Operations notes

- **Rotate the key:** `npx wrangler secret put COINGECKO_API_KEY` again
  with the new value — no redeploy or app update needed.
- **Abuse protection:** the allowlist + edge cache already bound the
  damage, but before a public launch add a Cloudflare WAF rate-limiting
  rule on the Worker hostname (e.g. 60 requests/minute/IP). A shared
  "app token" header would not add real security — it would be
  extractable from the APK just like a key would.
- **Logs:** `npm run tail` streams live logs. The key is never logged.
- **Cost:** comfortably inside the Workers free tier for hackathon /
  early-launch traffic.
