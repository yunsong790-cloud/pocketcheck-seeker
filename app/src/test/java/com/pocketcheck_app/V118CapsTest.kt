package com.pocketcheck_app

import org.junit.Assert.assertTrue
import org.junit.Test

class V118CapsTest {
    private fun report(
        honeypot: String = "no",
        mint: String = "no", freeze: String = "no",
        dev: Double? = 0.0, top10: Double? = 15.0,
        liq: Double? = 2_000_000.0,
        extensions: List<String>? = emptyList(),
    ) = TokenReport(
        address = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
        name = "Test", symbol = "TST", imageUrl = "",
        gtScore = 30.0, gtVerified = true,
        holdersCount = 100_000, top10Pct = top10,
        mintAuthority = mint, freezeAuthority = freeze,
        isHoneypot = honeypot, devHoldingPct = dev,
        priceUsd = 1.0, fdvUsd = 10_000_000.0, marketCapUsd = 10_000_000.0,
        topPool = Pool(
            name = "TST / SOL", address = "pool", baseToken = "x",
            priceUsd = 1.0, reserveUsd = liq, volume24h = 500_000.0,
            change24h = 2.0, change1h = 0.5,
            createdAt = "2024-01-01T00:00:00Z",
            buys1h = 60, sells1h = 40, dex = "raydium",
        ),
        tokenExtensions = extensions,
    )

    @Test fun honeypotCapsIntoHighRiskAndVerdictNotMasked() {
        // Even with several unknowns, honeypot verdict wins and score <= 29.
        val r = scoreToken(report(honeypot = "yes", mint = "", freeze = "", dev = null, top10 = null))
        assertTrue(r.score <= 29)
        assertTrue(r.verdict.startsWith("High risk"))
    }

    @Test fun zeroLiquidityCannotLookSafe() {
        assertTrue(scoreToken(report(liq = 0.0)).score <= 29)
        assertTrue(scoreToken(report(liq = 500.0)).score <= 39)
        assertTrue(scoreToken(report(liq = 5_000.0)).score <= 54)
        assertTrue(scoreToken(report(liq = null)).score <= 60)
    }

    @Test fun threeCriticalUnknownsCapAt60() {
        val r = scoreToken(report(mint = "", freeze = "", honeypot = ""))
        assertTrue(r.score <= 60)
    }

    @Test fun unknownHoneypotAndDevScoreLowerThanKnownSafe() {
        val known = scoreToken(report()).score
        val unknown = scoreToken(report(honeypot = "", dev = null)).score
        assertTrue(unknown < known)
    }

    @Test fun dangerousExtensionsCapHard() {
        assertTrue(scoreToken(report(extensions = listOf("permanentDelegate"))).score <= 29)
        assertTrue(scoreToken(report(extensions = listOf("nonTransferable"))).score <= 29)
        assertTrue(scoreToken(report(extensions = listOf("transferFeeConfig"))).score <= 44)
        val r = scoreToken(report(extensions = listOf("permanentDelegate")))
        assertTrue(r.verdict.startsWith("High risk"))
    }

    @Test fun unknownExtensionsNotTreatedAsSafe() {
        val known = scoreToken(report(extensions = emptyList())).score
        val unknown = scoreToken(report(extensions = null)).score
        assertTrue(unknown < known)
    }
}
