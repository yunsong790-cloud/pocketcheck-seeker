/**
 * PocketCheck — CoinGecko API proxy (Cloudflare Worker)
 *
 * Why this exists: an API key shipped inside an APK can be extracted by
 * anyone. The app therefore calls this Worker, and the Worker — which
 * holds the CoinGecko key as a secret — forwards an allowlisted subset
 * of GET requests to CoinGecko.
 *
 * Security properties:
 *  - Only GET, only the exact path shapes PocketCheck uses (allowlist).
 *  - Any client-sent API-key headers are stripped; the server-side
 *    secret is the only key ever sent upstream.
 *  - Query strings are filtered to a small allowlist of parameters.
 *  - Short edge caching per path type to protect the plan's rate limit.
 *  - No request bodies, no cookies, no client headers forwarded.
 *
 * Secrets / vars (see README.md):
 *  - COINGECKO_API_KEY  (secret: `wrangler secret put COINGECKO_API_KEY`)
 *  - COINGECKO_PLAN     (var in wrangler.toml: "analyst" | "pro" | "demo")
 */

const UPSTREAMS = {
  // Paid plans (Analyst and above): pro host + pro header.
  analyst: { origin: "https://pro-api.coingecko.com", header: "x-cg-pro-api-key" },
  pro: { origin: "https://pro-api.coingecko.com", header: "x-cg-pro-api-key" },
  // Free Demo plan: public host + demo header. Onchain endpoints are
  // not available on Demo; PocketCheck needs Analyst or above.
  demo: { origin: "https://api.coingecko.com", header: "x-cg-demo-api-key" },
};

// Solana base58 address (32–44 chars, no 0 O I l).
const ADDR = "[1-9A-HJ-NP-Za-km-z]{32,44}";

/**
 * Allowlisted routes. `cacheTtl` = seconds of edge cache for that route.
 * Keep this list in sync with the "How CoinGecko API is used" table in
 * the top-level README — if the app doesn't call it, it isn't proxied.
 */
const ROUTES = [
  // Token overview: price, FDV/market cap, liquidity, volume.
  { pattern: new RegExp(`^/api/v3/onchain/networks/solana/tokens/${ADDR}$`), cacheTtl: 30 },
  // Pools for a token: liquidity, pool age, buy/sell counts.
  { pattern: new RegExp(`^/api/v3/onchain/networks/solana/tokens/${ADDR}/pools$`), cacheTtl: 30 },
  // Token info: GT Score, holders, etc. (changes slowly).
  { pattern: new RegExp(`^/api/v3/onchain/networks/solana/tokens/${ADDR}/info$`), cacheTtl: 300 },
  // Trending pools on Solana.
  { pattern: /^\/api\/v3\/onchain\/networks\/solana\/trending_pools$/, cacheTtl: 60 },
  // New pools on Solana.
  { pattern: /^\/api\/v3\/onchain\/networks\/solana\/new_pools$/, cacheTtl: 60 },
  // Pool OHLCV for the in-app mini chart.
  { pattern: new RegExp(`^/api/v3/onchain/networks/solana/pools/${ADDR}/ohlcv/(minute|hour|day)$`), cacheTtl: 300 },
  // Single pool detail.
  { pattern: new RegExp(`^/api/v3/onchain/networks/solana/pools/${ADDR}$`), cacheTtl: 30 },
  // SOL/USD price for wallet balance display.
  { pattern: /^\/api\/v3\/simple\/price$/, cacheTtl: 60 },
  // Health check passthrough (no key needed upstream, harmless).
  { pattern: /^\/api\/v3\/ping$/, cacheTtl: 0 },
];

// Only these query parameters may pass through. Everything else —
// including anything that looks like a key — is dropped.
// Param name -> allowed values (null = small numeric range check below).
// Strict values stop cache-busting: junk params can no longer mint endless
// distinct cache keys and burn the CoinGecko quota.
const ALLOWED_PARAMS = new Map([
  ["ids", new Set(["solana"])],
  ["vs_currencies", new Set(["usd"])],
  ["include", new Set(["market_cap", "24hr_vol", "24hr_change", "last_updated_at"])],
  ["page", null],
  ["duration", new Set(["24h"])],
  ["sort", new Set(["h24_volume_usd_desc", "h24_tx_count_desc"])],
  ["timeframe", new Set(["minute", "hour", "day"])],
  ["aggregate", null],
  ["limit", null],
  ["currency", new Set(["usd"])],
  ["token", new Set(["base", "quote"])],
  ["include_24hr_change", new Set(["true", "false"])],
]);

function paramOk(key, value) {
  if (!ALLOWED_PARAMS.has(key)) return false;
  const allowed = ALLOWED_PARAMS.get(key);
  if (allowed) return allowed.has(value);
  const n = Number(value);
  return Number.isInteger(n) && n >= 1 && n <= 100;
}

// Best-effort per-IP rate limit (per isolate): 90 requests/minute.
// Edge cache hits count too, so a single client cannot hammer the Worker.
const RATE_LIMIT = 90;
const rateBuckets = new Map();
function rateLimited(ip) {
  const now = Date.now();
  const bucket = rateBuckets.get(ip);
  if (!bucket || now - bucket.start >= 60_000) {
    rateBuckets.set(ip, { start: now, count: 1 });
    if (rateBuckets.size > 5000) rateBuckets.clear();
    return false;
  }
  bucket.count += 1;
  return bucket.count > RATE_LIMIT;
}

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, OPTIONS",
  "Access-Control-Allow-Headers": "Accept, Content-Type",
};

function json(body, status) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json", ...CORS_HEADERS },
  });
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    // Root path: simple liveness/info response for humans checking the deploy.
    if (url.pathname === "/" || url.pathname === "/health") {
      return json({ ok: true, service: "pocketcheck-proxy" }, 200);
    }

    if (request.method !== "GET") {
      return json({ error: "method_not_allowed", message: "Only GET is proxied." }, 405);
    }

    if (rateLimited(request.headers.get("cf-connecting-ip") || "unknown")) {
      return json({ error: "rate_limited", message: "Too many requests. Slow down." }, 429);
    }

    const route = ROUTES.find((r) => r.pattern.test(url.pathname));
    if (!route) {
      return json(
        { error: "not_allowlisted", message: "This path is not proxied by PocketCheck." },
        404,
      );
    }

    const plan = (env.COINGECKO_PLAN || "analyst").toLowerCase();
    const upstream = UPSTREAMS[plan];
    if (!upstream) {
      return json({ error: "misconfigured", message: "Unknown COINGECKO_PLAN." }, 500);
    }
    if (!env.COINGECKO_API_KEY) {
      return json(
        { error: "misconfigured", message: "COINGECKO_API_KEY secret is not set." },
        500,
      );
    }

    // Rebuild the query string from the allowlist only.
    const params = new URLSearchParams();
    for (const [key, value] of url.searchParams) {
      if (paramOk(key, value)) params.set(key, value);
    }
    const qs = params.toString();
    const upstreamUrl = `${upstream.origin}${url.pathname}${qs ? `?${qs}` : ""}`;

    // Edge cache lookup (keyed by the cleaned upstream URL).
    const cache = caches.default;
    const cacheKey = new Request(upstreamUrl, { method: "GET" });
    if (route.cacheTtl > 0) {
      const hit = await cache.match(cacheKey);
      if (hit) return withCors(hit);
    }

    let upstreamResponse;
    try {
      upstreamResponse = await fetch(upstreamUrl, {
        method: "GET",
        headers: {
          Accept: "application/json",
          // The one and only key: from the Worker secret store.
          // Client-sent x-cg-*-api-key headers are never forwarded.
          [upstream.header]: env.COINGECKO_API_KEY,
        },
      });
    } catch {
      return json({ error: "upstream_unreachable" }, 502);
    }

    // Pass through status + body. Never forward upstream headers that
    // could echo credentials; keep only content type / rate-limit info.
    const headers = new Headers(CORS_HEADERS);
    headers.set(
      "Content-Type",
      upstreamResponse.headers.get("Content-Type") || "application/json",
    );
    for (const name of ["retry-after", "x-ratelimit-limit", "x-ratelimit-remaining"]) {
      const value = upstreamResponse.headers.get(name);
      if (value) headers.set(name, value);
    }
    if (route.cacheTtl > 0 && upstreamResponse.ok) {
      headers.set("Cache-Control", `public, max-age=${route.cacheTtl}`);
    } else {
      headers.set("Cache-Control", "no-store");
    }

    const response = new Response(upstreamResponse.body, {
      status: upstreamResponse.status,
      headers,
    });

    if (route.cacheTtl > 0 && upstreamResponse.ok) {
      ctx.waitUntil(cache.put(cacheKey, response.clone()));
    }
    return response;
  },
};

function withCors(response) {
  const headers = new Headers(response.headers);
  for (const [key, value] of Object.entries(CORS_HEADERS)) headers.set(key, value);
  return new Response(response.body, { status: response.status, headers });
}
