package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.1.18: emulator full-test fixes. */
class V1118EmulatorFixesTest {
    private fun report(
        address: String = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
        mint: String = "yes", freeze: String = "yes", honeypot: String = "",
        dev: Double? = null, top10: Double? = 42.9, poolIsQuote: Boolean = true,
    ) = TokenReport(
        address = address, name = "USD Coin", symbol = "USDC", imageUrl = "",
        gtScore = 79.0, gtVerified = true, holdersCount = 9_700_000, top10Pct = top10,
        mintAuthority = mint, freezeAuthority = freeze, isHoneypot = honeypot,
        devHoldingPct = dev, priceUsd = 1.0, fdvUsd = null, marketCapUsd = null,
        topPool = Pool("SOL / USDC", "pool", "sol", 1.0, 235_410_000.0, 500_000_000.0, 0.0, 0.0,
            "2021-01-01T00:00:00Z", 100, 100, "orca"),
        tokenExtensions = emptyList(), poolIsQuote = poolIsQuote,
        tokenAge = TokenAge(1500.0, false),
    )

    // Official USDC must not be Risky/39 below a new memecoin.
    @Test fun officialUsdcNotRisky() {
        val res = scoreToken(report())
        assertTrue("score=${res.score} verdict=${res.verdict}", res.score >= 55)
        assertFalse(res.verdict.startsWith("Risky"))
        assertTrue(res.evidence.any { it.title == "Mint authority" && it.value == "Issuer-controlled" })
    }

    // Same authorities on a non-stablecoin still cap hard.
    @Test fun memecoinAuthoritiesStillCap() {
        val res = scoreToken(report(address = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"))
        assertTrue("score=${res.score}", res.score <= 39)
    }

    @Test fun recognizedStablecoinsExactMintOnly() {
        assertEquals("Circle USDC", recognizedStablecoin("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"))
        assertEquals(null, recognizedStablecoin("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1x"))
    }

    @Test fun fmtAgeSingular() {
        assertEquals("1 day", fmtAge(1.2))
        assertEquals("2 days", fmtAge(2.2))
        assertEquals("1 hour", fmtAge(1.5 / 24))
    }
}
