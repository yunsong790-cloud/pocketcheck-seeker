package com.pocketcheck_app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

internal fun Double?.finiteOrNull(): Double? = this?.takeIf { it.isFinite() }
internal fun String?.toFiniteDoubleOrNull(): Double? = this?.toDoubleOrNull()?.takeIf { it.isFinite() }
// Business-range validation: finite is not enough. Out-of-range = UNKNOWN.
internal fun Double?.validPctOrNull(): Double? = finiteOrNull()?.takeIf { it in 0.0..100.0 }
internal fun Double?.validPositiveOrNull(): Double? = finiteOrNull()?.takeIf { it > 0 }
internal fun Double?.validNonNegativeOrNull(): Double? = finiteOrNull()?.takeIf { it >= 0 }
internal fun org.json.JSONObject?.optTradeCount(key: String): Int? {
    val o = this ?: return null
    if (!o.has(key) || o.isNull(key)) return null
    val v = o.opt(key)
    val n = when (v) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull(); else -> null } ?: return null
    return if (n.isFinite() && n >= 0 && n == kotlin.math.floor(n)) n.toInt() else null
}
internal fun org.json.JSONObject.optStrictBoolean(key: String): Boolean? =
    if (!has(key) || isNull(key)) null else opt(key) as? Boolean
internal fun org.json.JSONArray.optStrictDoubleAt(i: Int): Double? =
    (opt(i) as? Number)?.toDouble()?.finiteOrNull()
internal fun org.json.JSONObject.optStrictDouble(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    return when (val v = opt(key)) { is Number -> v.toDouble().finiteOrNull(); is String -> v.toFiniteDoubleOrNull(); else -> null }
}

// CoinGecko data layer.
// - Market/trending data: CoinGecko public API (keyless, rate-limited).
// - Token security data: GeckoTerminal public API (CoinGecko's onchain API,
//   same JSON shape as CoinGecko /onchain endpoints).
// - If a proxy is configured (BuildConfig.PROXY_BASE_URL), token calls go
//   through it so a CoinGecko Analyst/Demo key never ships inside the APK.
//   See proxy/ in the repo root.
object Api {
    private const val CG = "https://api.coingecko.com/api/v3"
    private const val GT = "https://api.geckoterminal.com/api/v2"

    private suspend fun get(url: String): JSONObject = withContext(Dispatchers.IO) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PocketCheck/1.0 (Seeker hackathon)")
        }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        if (code !in 200..299) throw ApiException(code, body.take(200))
        JSONObject(body)
    }

    class ApiException(val code: Int, msg: String) : Exception("HTTP $code $msg")

    private suspend fun getWithFallback(primary: String, fallback: String?): JSONObject {
        return try { get(primary) } catch (e: Exception) {
            if (fallback == null || fallback == primary) throw e
            get(fallback)
        }
    }

    suspend fun solPriceUsd(): Double? = try {
        get("$CG/simple/price?ids=solana&vs_currencies=usd&include_24hr_change=true")
            .getJSONObject("solana").getDouble("usd").takeIf { it.isFinite() && it > 0 }
    } catch (e: Exception) { null }

    suspend fun trendingPools(): List<Pool> {
        // CoinGecko /onchain requires an API key (401 keyless, seen on device).
        // GeckoTerminal is CoinGecko's onchain API with the same JSON shape and
        // works keyless; with a proxy configured, trending goes through it so
        // the Analyst key stays server-side.
        val proxy = BuildConfig.PROXY_BASE_URL.trimEnd('/')
        val url = if (proxy.isNotEmpty())
            "$proxy/onchain/networks/solana/trending_pools"
        else "$GT/networks/solana/trending_pools"
        val root = getWithFallback(url, if (proxy.isNotEmpty()) "$GT/networks/solana/trending_pools" else null)
        val arr = root.optJSONArray("data") ?: throw ApiException(0, "Malformed trending response")
        return (0 until arr.length()).mapNotNull { i -> try {
            val p = arr.getJSONObject(i)
            val a = p.getJSONObject("attributes")
            val rel = p.getJSONObject("relationships")
            Pool(
                name = a.optString("name").replace("\n", " ").trim(),
                address = a.optString("address"),
                baseToken = rel.getJSONObject("base_token").getJSONObject("data")
                    .optString("id").removePrefix("solana_"),
                priceUsd = a.optString("base_token_price_usd").toFiniteDoubleOrNull().validPositiveOrNull(),
                reserveUsd = a.optString("reserve_in_usd").toFiniteDoubleOrNull().validNonNegativeOrNull(),
                volume24h = a.optJSONObject("volume_usd")?.optString("h24")?.toFiniteDoubleOrNull().validNonNegativeOrNull(),
                change24h = a.optJSONObject("price_change_percentage")?.optString("h24")?.toFiniteDoubleOrNull(),
                change1h = a.optJSONObject("price_change_percentage")?.optString("h1")?.toFiniteDoubleOrNull(),
                createdAt = a.optString("pool_created_at"),
                buys1h = a.optJSONObject("transactions")?.optJSONObject("h1").optTradeCount("buys"),
                sells1h = a.optJSONObject("transactions")?.optJSONObject("h1").optTradeCount("sells"),
                dex = rel.optJSONObject("dex")?.optJSONObject("data")?.optString("id") ?: "",
            ).takeIf { it.address.isNotBlank() && it.baseToken.isNotBlank() }
        } catch (e: Exception) { null } }
    }

    suspend fun tokenReport(address: String, preferredPoolAddress: String? = null): TokenReport {
        val proxy = BuildConfig.PROXY_BASE_URL.trimEnd('/')
        val infoUrl = if (proxy.isNotEmpty())
            "$proxy/onchain/networks/solana/tokens/$address/info"
        else "$GT/networks/solana/tokens/$address/info"
        val poolsUrl = if (proxy.isNotEmpty())
            "$proxy/onchain/networks/solana/tokens/$address/pools?page=1"
        else "$GT/networks/solana/tokens/$address/pools?page=1"

        val info = getWithFallback(infoUrl, if (proxy.isNotEmpty()) "$GT/networks/solana/tokens/$address/info" else null).getJSONObject("data").getJSONObject("attributes")
        var poolsFetchFailed = false
        val poolsRoot = try { getWithFallback(poolsUrl, if (proxy.isNotEmpty()) "$GT/networks/solana/tokens/$address/pools?page=1" else null) } catch (e: Exception) { poolsFetchFailed = true; null }

        val candidates = mutableListOf<PoolCandidate>()
        if (poolsRoot != null) {
            val arr = poolsRoot.optJSONArray("data")
            if (arr == null) poolsFetchFailed = true
            if (arr != null) for (i in 0 until arr.length()) { try {
                val p = arr.getJSONObject(i)
                val a = p.getJSONObject("attributes")
                val rel = p.getJSONObject("relationships")
                val base = rel.getJSONObject("base_token").getJSONObject("data")
                    .optString("id").removePrefix("solana_")
                val quote = rel.getJSONObject("quote_token").getJSONObject("data")
                    .optString("id").removePrefix("solana_")
                if (base != address && quote != address) continue
                val reserve = a.optString("reserve_in_usd").toFiniteDoubleOrNull()
                candidates += PoolCandidate(
                    isBase = base == address,
                    pool = Pool(
                        name = a.optString("name").replace("\n", " ").trim(),
                        address = a.optString("address"),
                        baseToken = base,
                        priceUsd = null,
                        reserveUsd = reserve.validNonNegativeOrNull(),
                        volume24h = a.optJSONObject("volume_usd")?.optString("h24")?.toFiniteDoubleOrNull().validNonNegativeOrNull(),
                        change24h = a.optJSONObject("price_change_percentage")?.optString("h24")?.toFiniteDoubleOrNull(),
                        change1h = a.optJSONObject("price_change_percentage")?.optString("h1")?.toFiniteDoubleOrNull(),
                        createdAt = a.optString("pool_created_at"),
                        buys1h = a.optJSONObject("transactions")?.optJSONObject("h1").optTradeCount("buys"),
                        sells1h = a.optJSONObject("transactions")?.optJSONObject("h1").optTradeCount("sells"),
                        dex = rel.optJSONObject("dex")?.optJSONObject("data")?.optString("id") ?: "",
                    ),
                    priceUsd = (if (base == address)
                        a.optString("base_token_price_usd").toFiniteDoubleOrNull()
                    else a.optString("quote_token_price_usd").toFiniteDoubleOrNull()).validPositiveOrNull(),
                    fdvUsd = if (base == address) a.optString("fdv_usd").toFiniteDoubleOrNull().validPositiveOrNull() else null,
                    marketCapUsd = if (base == address) a.optString("market_cap_usd").toFiniteDoubleOrNull().validPositiveOrNull() else null,
                )
            } catch (e: Exception) { poolsFetchFailed = true } }
        }
        val selected = selectPoolCandidate(candidates, preferredPoolAddress)
        val best = selected?.pool
        val price = selected?.priceUsd
        val fdv = selected?.fdvUsd
        val mcap = selected?.marketCapUsd

        val mintInfo = mintAccountInfo(address)
        val extensions = mintInfo?.extensions
        val holders = info.optJSONObject("holders")
        val dist = holders?.optJSONObject("distribution_percentage")
        return TokenReport(
            address = address,
            name = info.optString("name", "Unknown"),
            symbol = info.optString("symbol", "?"),
            imageUrl = info.optString("image_url"),
            gtScore = info.optStrictDouble("gt_score")?.takeIf { it in 0.0..100.0 },
            gtVerified = info.optStrictBoolean("gt_verified"),
            holdersCount = holders?.optStrictDouble("count")?.takeIf { it > 0 }?.toLong(),
            top10Pct = dist?.optString("top_10")?.toFiniteDoubleOrNull().validPctOrNull()?.takeIf { it > 0 },
            // On-chain mint account is authoritative when readable; CoinGecko is fallback.
            mintAuthority = mintInfo?.mintAuthority ?: info.optString("mint_authority"),
            freezeAuthority = mintInfo?.freezeAuthority ?: info.optString("freeze_authority"),
            isHoneypot = info.optString("is_honeypot"),
            devHoldingPct = info.optStrictDouble("developer_holding_percentage").validPctOrNull(),
            priceUsd = price,
            fdvUsd = fdv,
            marketCapUsd = mcap,
            topPool = best,
            poolsFetchFailed = poolsFetchFailed,
            poolIsQuote = selected != null && !selected.isBase,
            poolLiquidityDiscounted = selected?.reserveSuspect == true,
            checkedAtEpochMs = System.currentTimeMillis(),
            tokenExtensions = extensions,
            requestedPoolUnavailable = !preferredPoolAddress.isNullOrBlank() &&
                candidates.none { it.pool.address == preferredPoolAddress },
            authoritySource = if (mintInfo?.mintAuthority != null) "Solana mainnet RPC (mint account)" else "CoinGecko token info",
            oldestPoolCreatedAt = candidates.map { it.pool.createdAt }.filter { it.isNotBlank() }.minOrNull(),
            tokenAge = tokenAge(address, candidates.map { it.pool.createdAt }.filter { it.isNotBlank() }.minOrNull()),
        )
    }


    private suspend fun rpc(url: String, body: String): JSONObject = withContext(Dispatchers.IO) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true
            connectTimeout = 15000; readTimeout = 20000
            setRequestProperty("Content-Type", "application/json")
        }
        conn.outputStream.use { it.write(body.toByteArray()) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        if (code !in 200..299) throw ApiException(code, text.take(200))
        JSONObject(text)
    }

    // Token-2022 extension check via mainnet RPC getAccountInfo (jsonParsed).
    // Only a real mint account owned by the classic SPL Token program or the
    // Token-2022 program can prove "no extensions". Any other owner, a token
    // account (or other parsed type), an unparsed account, or an RPC error is
    // UNKNOWN (null) — never a fake "None".
    suspend fun mintAccountInfo(address: String): MintAccountInfo? = try {
        val root = rpc(
            "https://api.mainnet-beta.solana.com",
            """{"jsonrpc":"2.0","id":1,"method":"getAccountInfo","params":["$address",{"encoding":"jsonParsed"}]}""",
        )
        if (root.has("error") && !root.isNull("error")) null else {
            val value = root.optJSONObject("result")?.optJSONObject("value")
            val owner = value?.optString("owner")?.takeIf { it.isNotBlank() }
            val parsed = value?.optJSONObject("data")?.optJSONObject("parsed")
            val parsedType = parsed?.optString("type")?.takeIf { it.isNotBlank() }
            val info = parsed?.optJSONObject("info")
            if (parsedType != "mint" || info == null ||
                (owner != SPL_TOKEN_PROGRAM_ID && owner != TOKEN_2022_PROGRAM_ID)) null
            else {
                fun authority(key: String): String? = when {
                    !info.has(key) -> null
                    info.isNull(key) -> "no"
                    info.optString(key).isNotBlank() -> "yes"
                    else -> null
                }
                val exts = info.optJSONArray("extensions")
                val names: List<String>? = when {
                    owner == SPL_TOKEN_PROGRAM_ID -> emptyList()
                    exts == null -> null // missing array != confirmed none
                    else -> {
                        val out = mutableListOf<String>()
                        var bad = false
                        for (i in 0 until exts.length()) {
                            val e = exts.optJSONObject(i)
                            val name = e?.optString("extension")?.takeIf { it.isNotBlank() }
                            if (e == null || name == null) { bad = true; break }
                            val state = e.optJSONObject("state")
                            // Inert configurations are not dangerous.
                            val inert = when (name) {
                                "transferFeeConfig" -> {
                                    val newer = state?.optJSONObject("newerTransferFee")
                                    val older = state?.optJSONObject("olderTransferFee")
                                    fun bps(o: org.json.JSONObject?) = o?.optStrictDouble("transferFeeBasisPoints")
                                    (bps(newer) ?: bps(older) ?: -1.0) == 0.0
                                }
                                "transferHook" -> state != null &&
                                    (state.isNull("programId") || state.optString("programId").isBlank())
                                "permanentDelegate" -> state != null &&
                                    (state.isNull("delegate") || state.optString("delegate").isBlank())
                                else -> false
                            }
                            if (!inert) out += name
                        }
                        if (bad) null else out
                    }
                }
                MintAccountInfo(names, authority("mintAuthority"), authority("freezeAuthority"))
            }
        }
    } catch (e: Exception) { null }

    // Wallet token holdings on MAINNET (real tokens), via
    // getTokenAccountsByOwner for both the classic SPL Token program and
    // Token-2022. This is deliberately separate from the Devnet SOL balance:
    // the wallet connection is Devnet, but a holdings health check is only
    // meaningful against mainnet mints that market data can score.
    // Null = both programs failed; HoldingsResult.isComplete=false means one
    // program failed and the list may be incomplete (never shown as complete).
    suspend fun walletHoldings(owner: String): HoldingsResult? {
        val programs = listOf(SPL_TOKEN_PROGRAM_ID, TOKEN_2022_PROGRAM_ID)
        val found = mutableListOf<Holding>()
        var failed = 0
        var unparsed = 0
        for (program in programs) {
            try {
                val root = rpc(
                    "https://api.mainnet-beta.solana.com",
                    """{"jsonrpc":"2.0","id":1,"method":"getTokenAccountsByOwner","params":["$owner",{"programId":"$program"},{"encoding":"jsonParsed"}]}""",
                )
                if (root.has("error") && !root.isNull("error")) { failed++; continue }
                val arr = root.optJSONObject("result")?.optJSONArray("value")
                if (arr == null) { failed++; continue }
                for (i in 0 until arr.length()) {
                    val info = arr.optJSONObject(i)?.optJSONObject("account")
                        ?.optJSONObject("data")?.optJSONObject("parsed")?.optJSONObject("info")
                    if (info == null) { unparsed++; continue }
                    val mint = info.optString("mint")
                    val amount = info.optJSONObject("tokenAmount")?.optStrictDouble("uiAmount")
                    if (mint.isBlank() || amount == null || amount < 0) { unparsed++; continue }
                    if (amount > 0) found += Holding(mint, amount)
                }
            } catch (e: Exception) { failed++ }
        }
        if (failed == programs.size) return null
        return HoldingsResult(
            holdings = aggregateHoldings(found),
            isComplete = failed == 0 && unparsed == 0,
            failedPrograms = failed,
            unparsedAccounts = unparsed,
            totalPrograms = programs.size,
        )
    }

    // Per-token USD price for holdings valuation. Null = quote failed;
    // such holdings sort last and are shown as value unknown, never $0.
    suspend fun tokenPriceUsd(mint: String): Double? = try {
        val proxy = BuildConfig.PROXY_BASE_URL.trimEnd('/')
        val primary = if (proxy.isNotEmpty()) "$proxy/onchain/networks/solana/tokens/$mint"
            else "$GT/networks/solana/tokens/$mint"
        val fallback = if (proxy.isNotEmpty()) "$GT/networks/solana/tokens/$mint" else null
        getWithFallback(primary, fallback)
            .optJSONObject("data")?.optJSONObject("attributes")
            ?.optString("price_usd")?.toFiniteDoubleOrNull().validPositiveOrNull()
    } catch (e: Exception) { null }

    // Token age from chain history: walk getSignaturesForAddress for the
    // mint backwards (bounded pages). Reaching the end proves the oldest
    // signature ~ creation (exact). Hitting the page cap only proves a
    // lower bound. The oldest known pool also proves the token existed
    // then, so it raises the lower bound. Null = nothing proven; scoring
    // then falls back to selected-pool age, honestly labeled as pool age.
    suspend fun tokenAge(address: String, oldestPoolCreatedAt: String?): TokenAge? {
        var sigAgeDays: Double? = null
        var sigExact = false
        try {
            var before: String? = null
            var oldestBlockTime: Long? = null
            for (page in 0 until 5) {
                val opts = if (before == null) """{"limit":1000}"""
                    else """{"limit":1000,"before":"$before"}"""
                val root = rpc(
                    "https://api.mainnet-beta.solana.com",
                    """{"jsonrpc":"2.0","id":1,"method":"getSignaturesForAddress","params":["$address",$opts]}""",
                )
                if (root.has("error") && !root.isNull("error")) break
                val arr = root.optJSONArray("result") ?: break
                if (arr.length() == 0) { sigExact = oldestBlockTime != null; break }
                val last = arr.optJSONObject(arr.length() - 1)
                val bt = last?.optLong("blockTime", 0L)?.takeIf { it > 0 }
                if (bt != null) oldestBlockTime = bt
                before = last?.optString("signature")?.takeIf { it.isNotBlank() }
                if (arr.length() < 1000) { sigExact = oldestBlockTime != null; break }
                if (before == null) break
            }
            val bt = oldestBlockTime
            if (bt != null) {
                sigAgeDays = ((Instant.now().epochSecond - bt) / 86400.0)
                    .takeIf { it.isFinite() && it >= 0 }
            }
        } catch (e: Exception) { /* fall through to pool lower bound */ }
        val poolAgeDays = try {
            oldestPoolCreatedAt?.let {
                ((Instant.now().epochSecond - Instant.parse(it).epochSecond) / 86400.0)
                    .takeIf { d -> d.isFinite() && d >= 0 }
            }
        } catch (e: Exception) { null }
        return resolveTokenAge(sigAgeDays, sigExact, poolAgeDays)
    }

    // 24h hourly closes for the mini chart, via the proxy (key stays server-side)
    // with GeckoTerminal fallback. Empty list = unavailable, chart stays hidden.
    suspend fun poolOhlcvCloses(poolAddress: String): List<Double> {
        if (poolAddress.isBlank()) return emptyList()
        val proxy = BuildConfig.PROXY_BASE_URL.trimEnd('/')
        val path = "/onchain/networks/solana/pools/$poolAddress/ohlcv/hour?aggregate=1&limit=24"
        val primary = if (proxy.isNotEmpty()) proxy + path else "$GT/networks/solana/pools/$poolAddress/ohlcv/hour?aggregate=1&limit=24"
        val fallback = if (proxy.isNotEmpty()) "$GT/networks/solana/pools/$poolAddress/ohlcv/hour?aggregate=1&limit=24" else null
        return try {
            val list = getWithFallback(primary, fallback)
                .optJSONObject("data")?.optJSONObject("attributes")?.optJSONArray("ohlcv_list")
                ?: return emptyList()
            val nowSec = System.currentTimeMillis() / 1000
            (0 until list.length()).mapNotNull { i ->
                val row = list.optJSONArray(i) ?: return@mapNotNull null
                val ts = row.optStrictDoubleAt(0) ?: return@mapNotNull null
                val close = row.optStrictDoubleAt(4)?.takeIf { it > 0 } ?: return@mapNotNull null
                if (ts < nowSec - 25 * 3600 || ts > nowSec + 3600) null else ts to close
            }.sortedBy { it.first }.map { it.second }
        } catch (e: Exception) { emptyList() }
    }

    suspend fun solBalance(address: String): Double? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("https://api.devnet.solana.com").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use {
                it.write("""{"jsonrpc":"2.0","id":1,"method":"getBalance","params":["$address"]}""".toByteArray())
            }
            val body = conn.inputStream.bufferedReader().readText()
            val root = JSONObject(body)
            if (root.has("error") && !root.isNull("error")) null
            else root.getJSONObject("result").getLong("value") / 1_000_000_000.0
        } catch (e: Exception) { null }
    }
}

data class Pool(
    val name: String,
    val address: String,
    val baseToken: String,
    val priceUsd: Double?,
    val reserveUsd: Double?,
    val volume24h: Double?,
    val change24h: Double?,
    val change1h: Double?,
    val createdAt: String,
    val buys1h: Int?,
    val sells1h: Int?,
    val dex: String,
) {
    val ageDays: Double? get() = try {
        ((Instant.now().epochSecond - Instant.parse(createdAt).epochSecond) / 86400.0)
            .takeIf { it.isFinite() && it >= 0 }
    } catch (e: Exception) { null }
}

internal data class PoolCandidate(
    val isBase: Boolean = true,
    val pool: Pool,
    val priceUsd: Double?,
    val fdvUsd: Double?,
    val marketCapUsd: Double?,
    // True when this pool was only picked as a fallback (or was the tapped
    // trending pool) despite a reserve that is implausible vs its volume.
    // Its reported reserve must not be counted at full value when scoring.
    val reserveSuspect: Boolean = false,
)

// A reserve is implausible when it dwarfs actual trading: more than 100x the
// 24h volume, or a positive reserve with no reported volume at all.
internal fun reserveIsSuspect(reserveUsd: Double?, volume24h: Double?): Boolean {
    val reserve = reserveUsd.finiteOrNull() ?: return false
    if (reserve <= 0.0) return false
    val volume = volume24h.finiteOrNull() ?: return true
    return volume <= 0.0 || reserve / volume > 100.0
}

// Liquidity actually credited in scoring. A suspect reserve is discounted to
// at most 5x the pool's 24h volume instead of being counted in full, so a
// fallback pool reporting $1M reserve on $1K of trades cannot look deep.
internal fun effectiveLiquidityUsd(reserveUsd: Double?, volume24h: Double?, discounted: Boolean): Double? {
    val reserve = reserveUsd.validNonNegativeOrNull() ?: return null
    val volume = volume24h.validNonNegativeOrNull()
    // Unknown volume is not zero volume: credit nothing beyond a cautious
    // cap via liquidityScoreCap(null-path) by returning null (unknown).
    if (volume == null) return if (discounted) null else reserve
    // Continuous discount: credited liquidity is reserve scaled down smoothly
    // as reserve/volume grows past 20x, approaching 5x volume asymptotically.
    // No cliff at 100x: $1 of volume change moves the result by ~$1.
    val v = volume ?: 0.0
    if (v <= 0.0) return 0.0
    val ratio = reserve / v
    if (ratio <= 20.0) return reserve
    val creditedRatio = 20.0 + 80.0 * (1.0 - kotlin.math.exp(-(ratio - 20.0) / 80.0))
    // At extreme ratios this tends to 100x volume; cap credit at 5x volume
    // only via smooth min-like blend below.
    val smoothCap = v * (5.0 + 95.0 * kotlin.math.exp(-(ratio - 20.0) / 40.0))
    return minOf(reserve, maxOf(v * 5.0, minOf(v * creditedRatio, smoothCap)))
}

// Pick the largest plausible pool. Upstream data can contain pools whose
// reported reserve is thousands of times their daily volume (for example a
// near-$10B reserve with only ~$100K of 24h volume). Treating that reserve
// as real liquidity would mislead the risk score, so first ignore pools
// whose reserve is more than 100x their 24h volume. If every pool is
// filtered out (a genuinely illiquid token), fall back to the pool with the
// most actual trading volume instead of the largest reported reserve, and
// mark that reserve suspect so scoring discounts it.
//
// When the user tapped a specific trending pool, preferredPoolAddress pins
// selection to that exact pool (when it is among the token's pools), so the
// home badge, the result page's buys/sells and 24h change, and the score all
// describe the same pool instead of silently switching pools.
internal fun selectPoolCandidate(
    candidates: List<PoolCandidate>,
    preferredPoolAddress: String? = null,
): PoolCandidate? {
    if (candidates.isEmpty()) return null
    if (!preferredPoolAddress.isNullOrBlank()) {
        val preferred = candidates.filter { it.pool.address == preferredPoolAddress }
        val pick = preferred.firstOrNull { it.isBase } ?: preferred.firstOrNull()
        if (pick != null) {
            return pick.copy(
                reserveSuspect = reserveIsSuspect(pick.pool.reserveUsd, pick.pool.volume24h),
            )
        }
    }
    val baseCandidates = candidates.filter { it.isBase }
    val pool = if (baseCandidates.isNotEmpty()) baseCandidates else candidates
    val plausible = pool.filter { candidate ->
        val reserve = candidate.pool.reserveUsd.finiteOrNull() ?: 0.0
        val volume = candidate.pool.volume24h.finiteOrNull() ?: 0.0
        reserve > 0.0 && volume > 0.0 && reserve / volume <= 100.0
    }
    plausible.maxByOrNull { it.pool.reserveUsd.finiteOrNull() ?: 0.0 }
        ?.let { return it.copy(reserveSuspect = false) }
    return pool.maxByOrNull { it.pool.volume24h.finiteOrNull() ?: 0.0 }
        ?.copy(reserveSuspect = true)
}

data class Holding(val mint: String, val amount: Double, val priceUsd: Double? = null) {
    // Null when the quote failed: unknown value, never treated as $0.
    val valueUsd: Double? get() = priceUsd.validPositiveOrNull()?.let { p ->
        (amount * p).takeIf { it.isFinite() && it >= 0 }
    }
}

// Holdings sorted by USD value descending; unknown-value holdings last
// (among themselves by quantity). This decides which 10 get scored/shown.
internal fun sortHoldingsByValue(holdings: List<Holding>): List<Holding> =
    holdings.sortedWith(
        compareBy<Holding> { it.valueUsd == null }
            .thenByDescending { it.valueUsd ?: 0.0 }
            .thenByDescending { it.amount },
    )

// Token age in days. exact=false means a proven lower bound ("at least").
data class TokenAge(val days: Double, val exact: Boolean)

internal fun resolveTokenAge(sigAgeDays: Double?, sigExact: Boolean, oldestPoolAgeDays: Double?): TokenAge? {
    val sig = sigAgeDays?.takeIf { it.isFinite() && it >= 0 }
    val pool = oldestPoolAgeDays?.takeIf { it.isFinite() && it >= 0 }
    if (sig != null && sigExact) return TokenAge(maxOf(sig, pool ?: 0.0), exact = true)
    val lower = listOfNotNull(sig, pool).maxOrNull() ?: return null
    return TokenAge(lower, exact = false)
}
data class MintAccountInfo(val extensions: List<String>?, val mintAuthority: String?, val freezeAuthority: String?)

// Mainnet holdings plus completeness: isComplete=false means one token
// program could not be read, so the list may be missing holdings.
data class HoldingsResult(
    val holdings: List<Holding>,
    val isComplete: Boolean,
    val failedPrograms: Int,
    val totalPrograms: Int = 2,
    val unparsedAccounts: Int = 0,
)

// One wallet can hold the same mint in several token accounts; merge them so
// each mint is scored once. Non-finite / non-positive amounts are dropped.
internal fun aggregateHoldings(raw: List<Holding>): List<Holding> =
    raw.filter { it.mint.isNotBlank() && it.amount.isFinite() && it.amount > 0 }
        .groupBy { it.mint }
        .map { (mint, list) -> Holding(mint, list.sumOf { it.amount }) }
        .sortedByDescending { it.amount }

internal const val SPL_TOKEN_PROGRAM_ID = "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
internal const val TOKEN_2022_PROGRAM_ID = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb"

// Decide what a getAccountInfo result proves about Token-2022 extensions.
// Only a parsed mint owned by a token program proves anything: classic SPL
// mints have no extensions by construction; Token-2022 mints report theirs.
// A token account, a pool/program account, or anything unparsed proves
// nothing and stays UNKNOWN (null), never "no extensions".
internal fun classifyMintExtensions(
    owner: String?,
    parsedType: String?,
    extensionNames: List<String>?,
): List<String>? = when {
    parsedType != "mint" -> null
    owner == SPL_TOKEN_PROGRAM_ID -> emptyList()
    owner == TOKEN_2022_PROGRAM_ID -> extensionNames
    else -> null
}

// The 24h chart plots the pool's BASE token. When the checked token is the
// quote side, the closes belong to the other token and must not be drawn.
internal fun shouldShowSparkline(poolIsQuote: Boolean, closesCount: Int): Boolean =
    !poolIsQuote && closesCount >= 2

// Share-sheet contract for the result card image. The chooser needs the same
// read grant (via ClipData) or receiving apps show a "?" placeholder icon.
internal data class ShareImageSpec(val mimeType: String, val grantReadPermission: Boolean)
internal fun shareImageSpec(): ShareImageSpec = ShareImageSpec("image/png", true)

data class TokenReport(
    val address: String,
    val name: String,
    val symbol: String,
    val imageUrl: String,
    val gtScore: Double?,
    val gtVerified: Boolean?,
    val holdersCount: Long?,
    val top10Pct: Double?,
    val mintAuthority: String,
    val freezeAuthority: String,
    val isHoneypot: String,
    val devHoldingPct: Double?,
    val priceUsd: Double?,
    val fdvUsd: Double?,
    val marketCapUsd: Double?,
    val topPool: Pool?,
    val poolsFetchFailed: Boolean = false,
    val poolIsQuote: Boolean = false,
    // Selected pool's reported reserve was implausible vs volume (fallback or
    // tapped pool); scoring credits only discounted effective liquidity.
    val poolLiquidityDiscounted: Boolean = false,
    val checkedAtEpochMs: Long = System.currentTimeMillis(),
    val tokenExtensions: List<String>? = null,
    val requestedPoolUnavailable: Boolean = false,
    val authoritySource: String = "CoinGecko token info",
    val oldestPoolCreatedAt: String? = null,
    val tokenAge: TokenAge? = null,
)

enum class EvidenceStatus { NORMAL, RISK, UNKNOWN }

data class RiskEvidence(
    val title: String,
    val value: String,
    val explanation: String,
    val status: EvidenceStatus,
    val source: String,
)

data class RiskResult(
    val score: Int, val verdict: String, val evidence: List<RiskEvidence>,
    val checksAvailable: Int = evidence.count { it.status != EvidenceStatus.UNKNOWN },
    val checksTotal: Int = evidence.size,
)

// Smooth (log-scale) liquidity cap: no cliff at $10K. $9,999 and $10,001
// cap almost identically; the ceiling rises gradually as liquidity deepens.
// Anchors: $1K->39, $10K->54, $50K->69, $250K->84, $2M->100.
internal fun liquidityScoreCap(effectiveLiquidityUsd: Double?): Int {
    val liq = effectiveLiquidityUsd.finiteOrNull() ?: return 60
    if (liq <= 1.0) return 29
    val anchors = listOf(
        1.0 to 29.0, 10.0 to 31.0, 100.0 to 34.0, 1_000.0 to 39.0,
        5_000.0 to 49.0, 10_000.0 to 54.0, 25_000.0 to 62.0, 50_000.0 to 69.0,
        100_000.0 to 76.0, 250_000.0 to 84.0, 500_000.0 to 90.0,
        1_000_000.0 to 96.0, 2_000_000.0 to 100.0,
    )
    if (liq >= anchors.last().first) return 100
    val (x0, y0) = anchors.last { it.first <= liq }
    val (x1, y1) = anchors.first { it.first > liq }
    val t = (log10(liq) - log10(x0)) / (log10(x1) - log10(x0))
    return (y0 + t * (y1 - y0)).roundToInt().coerceIn(0, 100)
}

// Smooth liquidity points on the same log scale, so crossing $20K/$100K/$1M
// no longer jumps the score by a whole step at once.
internal fun liquidityPoints(effectiveLiquidityUsd: Double): Int {
    val liq = effectiveLiquidityUsd.finiteOrNull() ?: return 0
    if (liq <= 100.0) return -12
    val anchors = listOf(
        100.0 to -12.0, 1_000.0 to -10.0, 10_000.0 to -6.0, 20_000.0 to -2.0,
        100_000.0 to 5.0, 1_000_000.0 to 10.0,
    )
    if (liq >= anchors.last().first) return 10
    val (x0, y0) = anchors.last { it.first <= liq }
    val (x1, y1) = anchors.first { it.first > liq }
    val t = (log10(liq) - log10(x0)) / (log10(x1) - log10(x0))
    return (y0 + t * (y1 - y0)).roundToInt().coerceIn(-12, 10)
}

// Transparent, explainable safety score 0-100 (higher = safer).
// Points alone can saturate: a token with every other signal perfect could
// still reach 95+ with mint+freeze authority active. Hard caps therefore sit
// on top of the points — a single red flag (active mint OR freeze authority,
// top-10 concentration over 60%) caps at 54, both authorities cap at 39,
// and unknown critical checks cap well below 100. Missing/non-finite data is
// UNKNOWN, never silently safe or risky.
fun scoreToken(r: TokenReport): RiskResult {
    var score = 50
    val evidence = mutableListOf<RiskEvidence>()
    fun add(delta: Int, status: EvidenceStatus, title: String, value: String, explanation: String, source: String) {
        score += delta
        evidence += RiskEvidence(title, value, explanation, status, source)
    }
    val tokenInfo = "CoinGecko token info"
    val poolData = "CoinGecko pool data"

    val gtScore = r.gtScore.finiteOrNull()?.takeIf { it in 0.0..100.0 }
    if (gtScore == null) {
        add(0, EvidenceStatus.UNKNOWN, "GT Score", "Unavailable", "CoinGecko did not return a GT Score for this token.", tokenInfo)
    } else {
        val value = gtScore
        val d = ((value - 50) / 2.5).toInt().coerceIn(-20, 20)
        add(
            d,
            if (value >= 50) EvidenceStatus.NORMAL else EvidenceStatus.RISK,
            "GT Score",
            "${value.toInt()}/100",
            if (value >= 50) "At or above PocketCheck's 50-point review threshold." else "Below PocketCheck's 50-point review threshold.",
            tokenInfo,
        )
    }

    when (r.gtVerified) {
        true -> add(8, EvidenceStatus.NORMAL, "Token info verification", "Verified", "Token information is verified by GeckoTerminal.", tokenInfo)
        false -> add(-4, EvidenceStatus.RISK, "Token info verification", "Not verified", "Token information is not verified by GeckoTerminal.", tokenInfo)
        null -> add(0, EvidenceStatus.UNKNOWN, "Token info verification", "Unavailable", "CoinGecko did not return the verification status.", tokenInfo)
    }

    when (r.mintAuthority.lowercase()) {
        "no" -> add(8, EvidenceStatus.NORMAL, "Mint authority", "Revoked", "Additional tokens cannot be minted.", r.authoritySource)
        "yes" -> add(-10, EvidenceStatus.RISK, "Mint authority", "Active", "Additional tokens can be minted.", r.authoritySource)
        else -> add(0, EvidenceStatus.UNKNOWN, "Mint authority", "Unavailable", "CoinGecko did not confirm whether mint authority is active.", tokenInfo)
    }
    when (r.freezeAuthority.lowercase()) {
        "no" -> add(6, EvidenceStatus.NORMAL, "Freeze authority", "Revoked", "Token accounts cannot be frozen.", r.authoritySource)
        "yes" -> add(-8, EvidenceStatus.RISK, "Freeze authority", "Active", "Token accounts can be frozen.", r.authoritySource)
        else -> add(0, EvidenceStatus.UNKNOWN, "Freeze authority", "Unavailable", "CoinGecko did not confirm whether freeze authority is active.", tokenInfo)
    }

    when {
        r.isHoneypot.equals("yes", true) ->
            add(-30, EvidenceStatus.RISK, "Honeypot check", "Flagged", "Flagged as a possible honeypot.", tokenInfo)
        r.isHoneypot.equals("no", true) ->
            add(0, EvidenceStatus.NORMAL, "Honeypot check", "Not flagged", "CoinGecko did not flag this token as a honeypot.", tokenInfo)
        else ->
            add(-5, EvidenceStatus.UNKNOWN, "Honeypot check", "Unavailable", "CoinGecko did not return a honeypot result, so this is scored cautiously, not as safe.", tokenInfo)
    }

    val devHoldingPct = r.devHoldingPct.validPctOrNull()
    if (devHoldingPct == null) {
        add(-3, EvidenceStatus.UNKNOWN, "Developer holding", "Unavailable", "CoinGecko did not return the developer holding percentage, so this is scored cautiously, not as safe.", tokenInfo)
    } else {
        val value = devHoldingPct
        when {
            value > 40 -> add(-18, EvidenceStatus.RISK, "Developer holding", fmtShare(value), "The developer holds over 40% of supply.", tokenInfo)
            value > 20 -> add(-14, EvidenceStatus.RISK, "Developer holding", fmtShare(value), "The developer holds over 20% of supply.", tokenInfo)
            value > 10 -> add(-10, EvidenceStatus.RISK, "Developer holding", fmtShare(value), "The developer holds more than 10% of supply.", tokenInfo)
            value > 0 -> add(-3, EvidenceStatus.RISK, "Developer holding", fmtShare(value), "The developer still holds part of the supply.", tokenInfo)
            else -> add(0, EvidenceStatus.NORMAL, "Developer holding", "0%", "No developer holding was reported.", tokenInfo)
        }
    }

    val top10Pct = r.top10Pct.validPctOrNull()?.takeIf { it > 0 }
    if (top10Pct == null) {
        add(0, EvidenceStatus.UNKNOWN, "Top 10 holders", "Unavailable", "CoinGecko did not return holder concentration.", tokenInfo)
    } else {
        val value = top10Pct
        when {
            value >= 60 -> add(-14, EvidenceStatus.RISK, "Top 10 holders", fmtShare(value), "Supply is very concentrated in the top 10 holders.", tokenInfo)
            value > 40 -> add(-7, EvidenceStatus.RISK, "Top 10 holders", fmtShare(value), "The top 10 holders control a large share of supply.", tokenInfo)
            value > 20 -> add(2, EvidenceStatus.NORMAL, "Top 10 holders", fmtShare(value), "Holder concentration is within PocketCheck's review range.", tokenInfo)
            else -> add(6, EvidenceStatus.NORMAL, "Top 10 holders", fmtShare(value), "Supply is comparatively well distributed.", tokenInfo)
        }
    }

    if (r.holdersCount == null) {
        add(0, EvidenceStatus.UNKNOWN, "Holder count", "Unavailable", "CoinGecko did not return the number of holders.", tokenInfo)
    } else {
        val value = r.holdersCount
        when {
            value > 50_000 -> add(6, EvidenceStatus.NORMAL, "Holder count", fmtCount(value), "More than 50,000 holders were reported.", tokenInfo)
            value > 5_000 -> add(3, EvidenceStatus.NORMAL, "Holder count", fmtCount(value), "More than 5,000 holders were reported.", tokenInfo)
            value < 500 -> add(-8, EvidenceStatus.RISK, "Holder count", fmtCount(value), "Fewer than 500 holders were reported.", tokenInfo)
            else -> add(0, EvidenceStatus.NORMAL, "Holder count", fmtCount(value), "Holder count is above PocketCheck's 500-holder warning threshold.", tokenInfo)
        }
    }


    val dangerousExt = mapOf(
        "permanentDelegate" to "A permanent delegate can move tokens out of holder wallets without approval.",
        "nonTransferable" to "Tokens cannot be transferred after purchase.",
        "transferFeeConfig" to "A transfer fee can take part (potentially all) of every transfer.",
        "transferHook" to "A transfer hook program runs on every transfer and can block or tax transfers.",
        "defaultAccountState" to "New token accounts may start frozen.",
        "pausableConfig" to "Transfers can be paused by an authority.",
        "mintCloseAuthority" to "The mint account can be closed by an authority.",
    )
    val foundDangerous = r.tokenExtensions?.filter { it in dangerousExt } ?: emptyList()
    when {
        r.tokenExtensions == null ->
            add(-3, EvidenceStatus.UNKNOWN, "Token extensions", "Unavailable", "Solana mainnet RPC did not confirm this mint's extensions, so this is scored cautiously, not as safe.", "Solana mainnet RPC")
        foundDangerous.isNotEmpty() ->
            add(-25, EvidenceStatus.RISK, "Token extensions", foundDangerous.joinToString(", "), foundDangerous.joinToString(" ") { dangerousExt[it] ?: it }, "Solana mainnet RPC")
        r.tokenExtensions.isEmpty() ->
            add(0, EvidenceStatus.NORMAL, "Token extensions", "None", "No Token-2022 extensions were found on this mint.", "Solana mainnet RPC")
        else ->
            add(0, EvidenceStatus.NORMAL, "Token extensions", r.tokenExtensions.joinToString(", "), "Extensions present, none of the high-risk ones PocketCheck checks for.", "Solana mainnet RPC")
    }

    val pool = r.topPool
    if (pool == null) {
        if (r.poolsFetchFailed) {
            add(0, EvidenceStatus.UNKNOWN, "Liquidity pool", "Unavailable", "Pool data could not be loaded, so liquidity could not be checked.", poolData)
        } else {
            add(-15, EvidenceStatus.RISK, "Liquidity pool", "None found", "No active liquidity pool was found.", poolData)
        }
    } else {
        val reportedLiq = pool.reserveUsd.finiteOrNull()
        // Fallback/tapped pools with an implausible reserve are credited only
        // with discounted effective liquidity, never the full reported figure.
        val liq = effectiveLiquidityUsd(reportedLiq, pool.volume24h, r.poolLiquidityDiscounted)
        if (liq == null) {
            add(0, EvidenceStatus.UNKNOWN, "Selected pool liquidity", "Unavailable", "CoinGecko did not return the selected pool's reserve.", poolData)
        } else {
            val points = liquidityPoints(liq)
            val discountedNote = if (r.poolLiquidityDiscounted && reportedLiq != null && liq < reportedLiq)
                " Reported reserve ${fmtUsd(reportedLiq)} looks implausible vs 24h volume, so only ${fmtUsd(liq)} is credited."
            else ""
            add(
                points,
                if (liq > 100_000) EvidenceStatus.NORMAL else EvidenceStatus.RISK,
                "Selected pool liquidity",
                fmtUsd(reportedLiq),
                (when {
                    liq > 1_000_000 -> "Liquidity is above $1M in the selected pool."
                    liq > 100_000 -> "Liquidity is above $100K in the selected pool."
                    liq > 20_000 -> "Liquidity is thin, so slippage risk is higher."
                    else -> "Liquidity is very thin and exiting may be difficult."
                }) + discountedNote,
                poolData,
            )
        }

        // Token age first (chain history / oldest pool lower bound). A
        // lower bound can earn credit but never a "brand new" penalty.
        // Only when token age is unproven (or a tiny lower bound) do we
        // fall back to selected-pool age, honestly labeled as pool age.
        val tAge = r.tokenAge
        if (tAge != null && (tAge.exact || tAge.days >= 7)) {
            val label = if (tAge.exact) fmtAge(tAge.days) else "at least ${fmtAge(tAge.days)}"
            val note = if (tAge.exact) "Oldest on-chain activity for this mint."
                else "Proven lower bound from chain history / oldest known pool; the token may be older."
            when {
                tAge.days > 180 -> add(6, EvidenceStatus.NORMAL, "Token age", label, "Token has existed for more than 180 days. $note", "Solana mainnet RPC")
                tAge.days > 30 -> add(3, EvidenceStatus.NORMAL, "Token age", label, "Token has existed for more than 30 days. $note", "Solana mainnet RPC")
                tAge.exact && tAge.days < 2 -> add(-10, EvidenceStatus.RISK, "Token age", label, "Token is brand new. $note", "Solana mainnet RPC")
                tAge.exact && tAge.days < 7 -> add(-5, EvidenceStatus.RISK, "Token age", label, "Token is less than a week old. $note", "Solana mainnet RPC")
                else -> add(0, EvidenceStatus.NORMAL, "Token age", label, "Token is at least a week old. $note", "Solana mainnet RPC")
            }
        } else {
            val ageDays = pool.ageDays
            if (ageDays == null) {
                add(0, EvidenceStatus.UNKNOWN, "Token age", "Unavailable", "Token creation time could not be proven and CoinGecko did not return a usable pool creation time.", poolData)
            } else {
                val note = "Token creation time could not be proven, so this is the selected pool's age, not the token's."
                when {
                    ageDays > 180 -> add(6, EvidenceStatus.NORMAL, "Selected pool age", "${ageDays.toInt()} days", "The selected pool has existed for more than 180 days. $note", poolData)
                    ageDays > 30 -> add(3, EvidenceStatus.NORMAL, "Selected pool age", "${ageDays.toInt()} days", "The selected pool has existed for more than 30 days. $note", poolData)
                    ageDays < 2 -> add(-10, EvidenceStatus.RISK, "Selected pool age", fmtAge(ageDays), "The selected pool is brand new. $note", poolData)
                    ageDays < 7 -> add(-5, EvidenceStatus.RISK, "Selected pool age", "${ageDays.toInt()} days", "The selected pool is less than a week old. $note", poolData)
                    else -> add(0, EvidenceStatus.NORMAL, "Selected pool age", "${ageDays.toInt()} days", "The selected pool is at least a week old. $note", poolData)
                }
            }
        }

        val buys1h = pool.buys1h?.takeIf { it >= 0 }
        val sells1h = pool.sells1h?.takeIf { it >= 0 }
        val total = if (buys1h != null && sells1h != null) buys1h + sells1h else -1
        if (r.poolIsQuote) {
            add(0, EvidenceStatus.UNKNOWN, "Trade counts (1h)", "Unavailable", "Selected pool quotes this token, so pool trade counts belong to the other token and were not used.", poolData)
        } else if (buys1h == null || sells1h == null) {
            add(0, EvidenceStatus.UNKNOWN, "Trade counts (1h)", "Unavailable", "Buy or sell counts were missing, so trade balance could not be judged (missing is not zero).", poolData)
        } else if (total < 20) {
            add(0, EvidenceStatus.UNKNOWN, "Trade counts (1h)", "${buys1h} buys / ${sells1h} sells", "Too few trades in the last hour to judge buy/sell balance.", poolData)
        } else {
            val sellShare = sells1h.toDouble() / total
            when {
                sellShare > 0.65 -> add(-8, EvidenceStatus.RISK, "Trade counts (1h)", "${sells1h} sells / ${buys1h} buys", "Sell pressure was high in the last hour.", poolData)
                sellShare < 0.35 -> add(4, EvidenceStatus.NORMAL, "Trade counts (1h)", "${buys1h} buys / ${sells1h} sells", "Buy pressure was stronger in the last hour.", poolData)
                else -> add(0, EvidenceStatus.NORMAL, "Trade counts (1h)", "${buys1h} buys / ${sells1h} sells", "Buy and sell counts were comparatively balanced.", poolData)
            }
        }

        if (r.poolIsQuote) {
            add(0, EvidenceStatus.UNKNOWN, "Price change (24h)", "Unavailable", "Selected pool quotes this token, so pool price change belongs to the other token and was not used.", poolData)
        } else if (pool.change24h.finiteOrNull()?.takeIf { it >= -100.0 } == null) {
            add(0, EvidenceStatus.UNKNOWN, "Price change (24h)", "Unavailable", "CoinGecko did not return the selected pool's 24-hour price change.", poolData)
        } else {
            val change = pool.change24h.finiteOrNull()!!.takeIf { it >= -100.0 }!!
            when {
                abs(change) > 100 -> add(-6, EvidenceStatus.RISK, "Price change (24h)", fmtPct(change), "Price moved more than 100% in 24 hours, which is extremely volatile.", poolData)
                change < -40 -> add(-5, EvidenceStatus.RISK, "Price change (24h)", fmtPct(change), "Price fell more than 40% in 24 hours.", poolData)
                else -> add(0, EvidenceStatus.NORMAL, "Price change (24h)", fmtPct(change), "The 24-hour move did not cross PocketCheck's volatility warning thresholds.", poolData)
            }
        }

        val fdv = r.fdvUsd.validPositiveOrNull()
        if (r.poolIsQuote || fdv == null || liq == null || liq <= 0) {
            add(0, EvidenceStatus.UNKNOWN, "Solana FDV vs liquidity", "Unavailable", "FDV and selected-pool liquidity scopes do not match, or one was missing, so this ratio could not be checked.", poolData)
        } else {
            val ratio = fdv / liq
            when {
                ratio > 100 -> add(-8, EvidenceStatus.RISK, "Solana FDV vs liquidity", "${ratio.toInt()}x", "Solana FDV (${fmtUsd(fdv)}) is ${ratio.toInt()}x the selected pool's credited liquidity, so large trades may move the price.", poolData)
                ratio < 10 -> add(3, EvidenceStatus.NORMAL, "Solana FDV vs liquidity", "${"%.1f".format(ratio)}x", "The FDV-to-liquidity ratio is below 10x.", poolData)
                else -> add(0, EvidenceStatus.NORMAL, "Solana FDV vs liquidity", "${"%.1f".format(ratio)}x", "The ratio did not cross PocketCheck's 100x warning threshold.", poolData)
            }
        }
    }

    score = score.coerceIn(0, 100)
    val criticalTitles = setOf("Mint authority", "Freeze authority", "Honeypot check", "Developer holding", "Top 10 holders", "Token extensions")
    val criticalUnknown = evidence.count { it.status == EvidenceStatus.UNKNOWN && it.title in criticalTitles }
    val unknownCount = evidence.count { it.status == EvidenceStatus.UNKNOWN }
    val riskCount = evidence.count { it.status == EvidenceStatus.RISK }
    // Any critical unknown caps below "perfect"; more unknowns cap harder.
    if (criticalUnknown >= 1) score = minOf(score, 79)
    if (criticalUnknown >= 2) score = minOf(score, 69)
    if (criticalUnknown >= 3) score = minOf(score, 59)
    if (criticalUnknown >= 4) score = minOf(score, 49)
    if (unknownCount >= 4) score = minOf(score, 74)
    if (unknownCount >= 6) score = minOf(score, 54)
    if (r.topPool == null && r.poolsFetchFailed) score = minOf(score, 59)
    if (r.topPool == null && !r.poolsFetchFailed) score = minOf(score, 54)
    val mintActive = r.mintAuthority.equals("yes", true)
    val freezeActive = r.freezeAuthority.equals("yes", true)
    if (mintActive && freezeActive) score = minOf(score, 39)
    else if (mintActive || freezeActive) score = minOf(score, 54)
    if (top10Pct != null && top10Pct >= 60) score = minOf(score, 54)
    if (top10Pct != null && top10Pct > 80) score = minOf(score, 44)
    // Developer concentration caps.
    if (devHoldingPct != null && devHoldingPct > 60) score = minOf(score, 39)
    else if (devHoldingPct != null && devHoldingPct > 40) score = minOf(score, 49)
    else if (devHoldingPct != null && devHoldingPct > 20) score = minOf(score, 64)
    else if (devHoldingPct != null && devHoldingPct > 10) score = minOf(score, 74)
    // Explicit risk signals can never hide behind positive overflow.
    if (riskCount >= 1) score = minOf(score, 89)
    if (riskCount >= 2) score = minOf(score, 79)
    if (riskCount >= 3) score = minOf(score, 69)
    if (r.topPool != null) {
        val effective = effectiveLiquidityUsd(
            r.topPool.reserveUsd, r.topPool.volume24h, r.poolLiquidityDiscounted,
        )
        score = minOf(score, liquidityScoreCap(effective))
    }
    if (foundDangerous.any { it == "permanentDelegate" || it == "nonTransferable" }) score = minOf(score, 29)
    else if (foundDangerous.isNotEmpty()) score = minOf(score, 44)
    if (r.isHoneypot.equals("yes", true)) score = minOf(score, 29)
    // Verdict band is decided by score first; reason follows. Never let a
    // reason label contradict the band (29 can never say "Review advised").
    val band = when {
        score >= 75 -> "Looks solid"
        score >= 55 -> "Review advised"
        score >= 35 -> "Risky"
        else -> "High risk"
    }
    val reason = when {
        r.isHoneypot.equals("yes", true) -> "flagged as a possible honeypot. Walk away."
        foundDangerous.any { it == "permanentDelegate" || it == "nonTransferable" } ->
            "dangerous Token-2022 extension found. Walk away unless you fully understand it."
        foundDangerous.isNotEmpty() -> "Token-2022 extension can tax, block, pause or freeze transfers."
        mintActive && freezeActive -> "mint and freeze authorities are both still active."
        mintActive -> "mint authority is still active; supply can be inflated."
        freezeActive -> "freeze authority is still active; accounts can be frozen."
        devHoldingPct != null && devHoldingPct > 20 -> "developer holds ${fmtShare(devHoldingPct)} of supply."
        top10Pct != null && top10Pct >= 60 -> "top 10 holders control most of the supply."
        criticalUnknown >= 3 -> "insufficient data — $criticalUnknown critical checks are unknown; score uses known data only."
        criticalUnknown >= 1 -> "$criticalUnknown critical safety check(s) unknown; score is capped."
        score >= 75 -> "still do your own research."
        score >= 55 -> "check the warnings below."
        score >= 35 -> "small size only, if at all."
        else -> "walk away unless you know exactly why."
    }
    val verdict = "$band — $reason"
    return RiskResult(score, verdict, evidence)
}

internal fun marketScopeLine(priceUsd: Double?, marketCapUsd: Double?, fdvUsd: Double?): String {
    val price = priceUsd.validPositiveOrNull()
    val mcap = marketCapUsd.validPositiveOrNull()
    val fdv = fdvUsd.validPositiveOrNull()
    return when {
        mcap != null && fdv != null -> "${fmtUsd(price)}  ·  Reported market cap ${fmtUsd(mcap)}  ·  Solana FDV ${fmtUsd(fdv)}"
        mcap != null -> "${fmtUsd(price)}  ·  Reported market cap ${fmtUsd(mcap)}"
        fdv != null -> "${fmtUsd(price)}  ·  Solana FDV ${fmtUsd(fdv)}"
        else -> "${fmtUsd(price)}  ·  Market cap unavailable"
    }
}

fun fmtUsd(v: Double?): String {
    if (v == null || !v.isFinite()) return "—"
    val a = abs(v)
    return when {
        a >= 1e9 -> "$" + "%.2f".format(v / 1e9) + "B"
        a >= 1e6 -> "$" + "%.2f".format(v / 1e6) + "M"
        a >= 1e3 -> "$" + "%.1f".format(v / 1e3) + "K"
        a >= 1 -> "$" + "%.2f".format(v)
        a >= 0.01 -> "$" + "%.4f".format(v)
        a > 0 -> {
            // Plain full decimals, max 8 places, trailing zeros trimmed:
            // 0.00028 -> $0.00028. No subscript/special glyphs (unreliable
            // on some device fonts).
            val s = "%.8f".format(v).trimEnd('0').trimEnd('.')
            if (s == "0" || s == "-0") (if (v < 0) "-$<0.00000001" else "$<0.00000001")
            else "$" + s
        }
        else -> "$0"
    }
}

fun fmtPct(v: Double): String {
    if (!v.isFinite()) return "—"
    val rounded = "%.1f".format(v)
    return if (rounded == "0.0" || rounded == "-0.0") "0.0%"
    else (if (v > 0) "+" else "") + rounded + "%"
}
// Share of supply: never signed (fmtPct is for price moves).
fun fmtShare(v: Double): String = if (!v.isFinite()) "—" else "%.1f".format(v) + "%"
fun fmtCount(v: Long): String = when {
    v >= 1_000_000 -> "%.1fM".format(v / 1e6)
    v >= 1_000 -> "%.1fK".format(v / 1e3)
    else -> v.toString()
}
fun fmtAge(days: Double): String = when {
    !days.isFinite() || days < 0 -> "unknown"
    days < 1.0 / 24 -> "${(days * 24 * 60).toInt()} minutes"
    days < 1 -> "${(days * 24).toInt()} hours"
    else -> "${days.toInt()} days"
}

val BASE58 = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")

// Extract a Solana address from pasted text or a scanned QR
// (raw address, solana: URI, or a URL containing one).
// Candidates must stand alone: a 32-44 char slice of a longer base58 string
// (e.g. an 88-char transaction signature in shared text) is NOT an address
// and must never be truncated into one. The lookarounds reject any candidate
// touching another base58 character on either side.
fun extractAddress(raw: String): String? {
    val text = raw.trim()
    if (BASE58.matches(text)) return text
    val boundary = "(?<![1-9A-HJ-NP-Za-km-z])([1-9A-HJ-NP-Za-km-z]{32,44})(?![1-9A-HJ-NP-Za-km-z])"
    val solanaUri = Regex("solana:$boundary").find(text)
    if (solanaUri != null) return solanaUri.groupValues[1]
    return Regex(boundary).findAll(text).map { it.groupValues[1] }.firstOrNull()
}
