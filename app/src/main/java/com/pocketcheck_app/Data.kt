package com.pocketcheck_app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlin.math.abs
import kotlin.math.log10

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

    suspend fun solPriceUsd(): Double? = try {
        get("$CG/simple/price?ids=solana&vs_currencies=usd&include_24hr_change=true")
            .getJSONObject("solana").getDouble("usd")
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
        val root = get(url)
        val arr = root.getJSONArray("data")
        return (0 until arr.length()).map { i ->
            val p = arr.getJSONObject(i)
            val a = p.getJSONObject("attributes")
            val rel = p.getJSONObject("relationships")
            Pool(
                name = a.optString("name").replace("\n", " ").trim(),
                address = a.optString("address"),
                baseToken = rel.getJSONObject("base_token").getJSONObject("data")
                    .optString("id").removePrefix("solana_"),
                priceUsd = a.optString("base_token_price_usd").toDoubleOrNull(),
                reserveUsd = a.optString("reserve_in_usd").toDoubleOrNull(),
                volume24h = a.optJSONObject("volume_usd")?.optString("h24")?.toDoubleOrNull(),
                change24h = a.optJSONObject("price_change_percentage")?.optString("h24")?.toDoubleOrNull(),
                change1h = a.optJSONObject("price_change_percentage")?.optString("h1")?.toDoubleOrNull(),
                createdAt = a.optString("pool_created_at"),
                buys1h = a.optJSONObject("transactions")?.optJSONObject("h1")?.optInt("buys") ?: 0,
                sells1h = a.optJSONObject("transactions")?.optJSONObject("h1")?.optInt("sells") ?: 0,
                dex = rel.optJSONObject("dex")?.optJSONObject("data")?.optString("id") ?: "",
            )
        }
    }

    suspend fun tokenReport(address: String): TokenReport {
        val proxy = BuildConfig.PROXY_BASE_URL.trimEnd('/')
        val infoUrl = if (proxy.isNotEmpty())
            "$proxy/onchain/networks/solana/tokens/$address/info"
        else "$GT/networks/solana/tokens/$address/info"
        val poolsUrl = if (proxy.isNotEmpty())
            "$proxy/onchain/networks/solana/tokens/$address/pools?page=1"
        else "$GT/networks/solana/tokens/$address/pools?page=1"

        val info = get(infoUrl).getJSONObject("data").getJSONObject("attributes")
        val poolsRoot = try { get(poolsUrl) } catch (e: Exception) { null }

        var best: Pool? = null
        var price: Double? = null
        var fdv: Double? = null
        var mcap: Double? = null
        if (poolsRoot != null) {
            val arr = poolsRoot.optJSONArray("data")
            if (arr != null) for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val a = p.getJSONObject("attributes")
                val rel = p.getJSONObject("relationships")
                val base = rel.getJSONObject("base_token").getJSONObject("data")
                    .optString("id").removePrefix("solana_")
                val quote = rel.getJSONObject("quote_token").getJSONObject("data")
                    .optString("id").removePrefix("solana_")
                if (base != address && quote != address) continue
                val reserve = a.optString("reserve_in_usd").toDoubleOrNull() ?: 0.0
                if (best == null || reserve > (best.reserveUsd ?: 0.0)) {
                    best = Pool(
                        name = a.optString("name").replace("\n", " ").trim(),
                        address = a.optString("address"),
                        baseToken = base,
                        priceUsd = null,
                        reserveUsd = reserve,
                        volume24h = a.optJSONObject("volume_usd")?.optString("h24")?.toDoubleOrNull(),
                        change24h = a.optJSONObject("price_change_percentage")?.optString("h24")?.toDoubleOrNull(),
                        change1h = a.optJSONObject("price_change_percentage")?.optString("h1")?.toDoubleOrNull(),
                        createdAt = a.optString("pool_created_at"),
                        buys1h = a.optJSONObject("transactions")?.optJSONObject("h1")?.optInt("buys") ?: 0,
                        sells1h = a.optJSONObject("transactions")?.optJSONObject("h1")?.optInt("sells") ?: 0,
                        dex = rel.optJSONObject("dex")?.optJSONObject("data")?.optString("id") ?: "",
                    )
                    price = if (base == address)
                        a.optString("base_token_price_usd").toDoubleOrNull()
                    else a.optString("quote_token_price_usd").toDoubleOrNull()
                    fdv = a.optString("fdv_usd").toDoubleOrNull()
                    mcap = a.optString("market_cap_usd").toDoubleOrNull()
                }
            }
        }

        val holders = info.optJSONObject("holders")
        val dist = holders?.optJSONObject("distribution_percentage")
        return TokenReport(
            address = address,
            name = info.optString("name", "Unknown"),
            symbol = info.optString("symbol", "?"),
            imageUrl = info.optString("image_url"),
            gtScore = if (info.has("gt_score") && !info.isNull("gt_score")) info.optDouble("gt_score") else null,
            gtVerified = info.optBoolean("gt_verified", false),
            holdersCount = holders?.optLong("count")?.takeIf { it > 0 },
            top10Pct = dist?.optString("top_10")?.toDoubleOrNull(),
            mintAuthority = info.optString("mint_authority"),
            freezeAuthority = info.optString("freeze_authority"),
            isHoneypot = info.optString("is_honeypot"),
            devHoldingPct = if (info.has("developer_holding_percentage") && !info.isNull("developer_holding_percentage"))
                info.optDouble("developer_holding_percentage") else null,
            priceUsd = price,
            fdvUsd = fdv,
            marketCapUsd = mcap,
            topPool = best,
        )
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
            JSONObject(body).getJSONObject("result").getLong("value") / 1_000_000_000.0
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
    val buys1h: Int,
    val sells1h: Int,
    val dex: String,
) {
    val ageDays: Double? get() = try {
        (Instant.now().epochSecond - Instant.parse(createdAt).epochSecond) / 86400.0
    } catch (e: Exception) { null }
}

data class TokenReport(
    val address: String,
    val name: String,
    val symbol: String,
    val imageUrl: String,
    val gtScore: Double?,
    val gtVerified: Boolean,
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
)

data class RiskResult(val score: Int, val verdict: String, val reasons: List<Pair<Boolean, String>>)

// Transparent, explainable risk score 0-100 (higher = safer).
// Every point is traceable to a CoinGecko/GeckoTerminal field shown in the UI.
fun scoreToken(r: TokenReport): RiskResult {
    var score = 50
    val reasons = mutableListOf<Pair<Boolean, String>>()
    fun add(delta: Int, good: Boolean, text: String) {
        score += delta
        reasons += good to text
    }

    r.gtScore?.let {
        val d = ((it - 50) / 2.5).toInt().coerceIn(-20, 20)
        add(d, it >= 50, "CoinGecko GT Score ${it.toInt()}/100")
    }
    if (r.gtVerified) add(8, true, "Verified by GeckoTerminal")
    else add(-4, false, "Not verified by GeckoTerminal")

    when (r.mintAuthority.lowercase()) {
        "no" -> add(8, true, "Mint authority revoked — supply can't be inflated")
        "yes" -> add(-10, false, "Mint authority still active — supply can be inflated")
        else -> add(-2, false, "Mint authority unknown")
    }
    when (r.freezeAuthority.lowercase()) {
        "no" -> add(6, true, "Freeze authority revoked — your tokens can't be frozen")
        "yes" -> add(-8, false, "Freeze authority active — holdings could be frozen")
        else -> add(-2, false, "Freeze authority unknown")
    }
    if (r.isHoneypot.equals("yes", true)) add(-30, false, "Flagged as possible honeypot")
    r.devHoldingPct?.let {
        if (it > 10) add(-10, false, "Developer holds ${fmtShare(it)} of supply")
        else if (it > 0) add(-3, false, "Developer holds ${fmtShare(it)} of supply")
    }
    r.top10Pct?.let {
        when {
            it > 60 -> add(-14, false, "Top 10 holders own ${fmtShare(it)} — very concentrated")
            it > 40 -> add(-7, false, "Top 10 holders own ${fmtShare(it)}")
            it > 20 -> add(2, true, "Top 10 holders own ${fmtShare(it)}")
            else -> add(6, true, "Top 10 holders own only ${fmtShare(it)} — well distributed")
        }
    }
    r.holdersCount?.let {
        when {
            it > 50_000 -> add(6, true, "${fmtCount(it)} holders")
            it > 5_000 -> add(3, true, "${fmtCount(it)} holders")
            it < 500 -> add(-8, false, "Only ${fmtCount(it)} holders")
            else -> reasons += false to "${fmtCount(it)} holders"
        }
    }
    val pool = r.topPool
    if (pool == null) {
        add(-15, false, "No active liquidity pool found")
    } else {
        val liq = pool.reserveUsd ?: 0.0
        when {
            liq > 1_000_000 -> add(10, true, "Deep liquidity: ${fmtUsd(liq)} in top pool")
            liq > 100_000 -> add(5, true, "Liquidity ${fmtUsd(liq)} in top pool")
            liq > 20_000 -> add(-2, false, "Thin liquidity: ${fmtUsd(liq)} — slippage risk")
            else -> add(-12, false, "Very thin liquidity: ${fmtUsd(liq)} — hard to exit")
        }
        pool.ageDays?.let { days ->
            when {
                days > 180 -> add(6, true, "Top pool is ${days.toInt()} days old")
                days > 30 -> add(3, true, "Top pool is ${days.toInt()} days old")
                days < 2 -> add(-10, false, "Top pool created ${fmtAge(days)} ago — brand new")
                days < 7 -> add(-5, false, "Top pool only ${days.toInt()} days old")
                else -> reasons += true to "Top pool ${days.toInt()} days old"
            }
        }
        val total = pool.buys1h + pool.sells1h
        if (total >= 20) {
            val sellShare = pool.sells1h.toDouble() / total
            when {
                sellShare > 0.65 -> add(-8, false, "Sell pressure: ${pool.sells1h} sells vs ${pool.buys1h} buys in the last hour")
                sellShare < 0.35 -> add(4, true, "Buy pressure: ${pool.buys1h} buys vs ${pool.sells1h} sells in the last hour")
                else -> reasons += true to "Balanced flow: ${pool.buys1h} buys / ${pool.sells1h} sells (1h)"
            }
        }
        pool.change24h?.let {
            if (abs(it) > 100) add(-6, false, "Price moved ${fmtPct(it)} in 24h — extremely volatile")
            else if (it < -40) add(-5, false, "Down ${fmtPct(abs(it))} in 24h")
        }
        // FDV vs liquidity: a huge valuation on a puddle of liquidity is the classic trap.
        val fdv = r.fdvUsd
        if (fdv != null && liq > 0) {
            val ratio = fdv / liq
            if (ratio > 100) add(-8, false, "FDV is ${ratio.toInt()}x the liquidity — exit door is tiny")
            else if (ratio < 10) add(3, true, "FDV/liquidity ratio is healthy (${"%.1f".format(ratio)}x)")
        }
    }

    score = score.coerceIn(0, 100)
    val verdict = when {
        score >= 75 -> "Looks solid — still do your own research"
        score >= 55 -> "Mostly OK — check the warnings below"
        score >= 35 -> "Risky — small size only, if at all"
        else -> "High risk — walk away unless you know exactly why"
    }
    return RiskResult(score, verdict, reasons)
}

fun fmtUsd(v: Double?): String {
    if (v == null) return "—"
    val a = abs(v)
    return when {
        a >= 1e9 -> "$" + "%.2f".format(v / 1e9) + "B"
        a >= 1e6 -> "$" + "%.2f".format(v / 1e6) + "M"
        a >= 1e3 -> "$" + "%.1f".format(v / 1e3) + "K"
        a >= 1 -> "$" + "%.2f".format(v)
        a >= 0.01 -> "$" + "%.4f".format(v)
        a > 0 -> {
            // Subscript-zero notation (Dexscreener style): $0.0₃27 = $0.00027.
            // zeros = count of zeros after the decimal point before the first
            // significant digit; mantissa keeps two significant figures.
            var zeros = (-log10(a)).toInt()
            var mantissa = "%.1f".format(a * Math.pow(10.0, (zeros + 1).toDouble()))
            if (mantissa == "10.0") { // rounded up across a decade, e.g. 0.000996
                zeros -= 1
                mantissa = "1.0"
            }
            val sub = zeros.toString().map { "₀₁₂₃₄₅₆₇₈₉"[it - '0'] }.joinToString("")
            (if (v < 0) "-$0.0" else "$0.0") + sub + mantissa.replace(".", "")
        }
        else -> "$0"
    }
}

fun fmtPct(v: Double): String = (if (v > 0) "+" else "") + "%.1f".format(v) + "%"
// Share of supply: never signed (fmtPct is for price moves).
fun fmtShare(v: Double): String = "%.1f".format(v) + "%"
fun fmtCount(v: Long): String = when {
    v >= 1_000_000 -> "%.1fM".format(v / 1e6)
    v >= 1_000 -> "%.1fK".format(v / 1e3)
    else -> v.toString()
}
fun fmtAge(days: Double): String = when {
    days < 1.0 / 24 -> "${(days * 24 * 60).toInt()} minutes"
    days < 1 -> "${(days * 24).toInt()} hours"
    else -> "${days.toInt()} days"
}

val BASE58 = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")

// Extract a Solana address from pasted text or a scanned QR
// (raw address, solana: URI, or a URL containing one).
fun extractAddress(raw: String): String? {
    val text = raw.trim()
    if (BASE58.matches(text)) return text
    val solanaUri = Regex("solana:([1-9A-HJ-NP-Za-km-z]{32,44})").find(text)
    if (solanaUri != null) return solanaUri.groupValues[1]
    return Regex("[1-9A-HJ-NP-Za-km-z]{32,44}").findAll(text)
        .map { it.value }.firstOrNull { it.length in 32..44 }
}
