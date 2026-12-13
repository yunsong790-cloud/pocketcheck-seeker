package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** v1.1.13: GPT v1.1.12 review F03-F08, F09-F15, F19, F20, F27 fixes. */
class V1113ReviewFixesTest {
    private fun perfect(
        mint: String = "no", freeze: String = "no", top10: Double? = 10.0,
        liq: Double? = 5_000_000.0, volume: Double? = 1_000_000.0,
        honeypot: String = "no", dev: Double? = 0.0, gt: Double? = 100.0,
        verified: Boolean? = true, holders: Long? = 500_000,
        extensions: List<String>? = emptyList(), buys: Int? = 90, sells: Int? = 10,
        change: Double? = 0.0, fdv: Double? = 10_000_000.0,
        poolIsQuote: Boolean = false, tokenAge: TokenAge? = TokenAge(400.0, false),
    ) = TokenReport(
        address = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
        name = "Test", symbol = "TST", imageUrl = "",
        gtScore = gt, gtVerified = verified, holdersCount = holders, top10Pct = top10,
        mintAuthority = mint, freezeAuthority = freeze, isHoneypot = honeypot,
        devHoldingPct = dev, priceUsd = 1.0, fdvUsd = fdv, marketCapUsd = 10_000_000.0,
        topPool = Pool("TST / SOL", "pool", "x", 1.0, liq, volume, change, 0.0,
            "2024-01-01T00:00:00Z", buys, sells, "raydium"),
        tokenExtensions = extensions, poolIsQuote = poolIsQuote, tokenAge = tokenAge,
    )

    // F03: one critical UNKNOWN must not be green.
    @Test fun singleCriticalUnknownNotGreen() {
        for (r in listOf(
            perfect(honeypot = ""), perfect(mint = ""), perfect(freeze = ""),
            perfect(dev = null), perfect(top10 = null), perfect(extensions = null),
        )) {
            val res = scoreToken(r)
            assertTrue("score=${res.score}", res.score <= 74)
            assertFalse(res.verdict.startsWith("Looks solid"))
        }
    }

    // F04: non-critical unknowns cap below 100; quote pool (3 unknowns) <= 84.
    @Test fun unknownCoverageCaps() {
        assertEquals(100, unknownScoreCap(0))
        assertEquals(94, unknownScoreCap(1))
        assertEquals(89, unknownScoreCap(2))
        assertEquals(84, unknownScoreCap(3))
        assertEquals(74, unknownScoreCap(4))
        assertEquals(54, unknownScoreCap(6))
        assertTrue(scoreToken(perfect(gt = null)).score <= 94)
        assertTrue(scoreToken(perfect(gt = null, verified = null, holders = null)).score <= 84)
        val quote = scoreToken(perfect(poolIsQuote = true, fdv = null))
        assertTrue("quote score=${quote.score}", quote.score <= 94) // v1.1.18: quote-scope unknowns count once
    }

    // F05: extreme crash cannot look solid; smooth between -40 and -80.
    @Test fun crashCaps() {
        assertTrue(scoreToken(perfect(change = -99.0)).score <= 54)
        assertTrue(scoreToken(perfect(change = -80.0)).score <= 54)
        assertTrue(scoreToken(perfect(change = -41.0)).score <= 74)
        assertFalse(scoreToken(perfect(change = -99.0)).verdict.startsWith("Looks solid"))
        assertEquals(74, priceChangeScoreCap(-40.0).coerceAtMost(74))
        assertTrue(abs(priceChangeScoreCap(-40.01) - priceChangeScoreCap(-39.99).coerceAtMost(74)) <= 1)
        assertTrue(scoreToken(perfect(change = 150.0)).score <= 74)
    }

    // F06: zero sells earns no credit and is flagged.
    @Test fun zeroSellsNoCredit() {
        val r = scoreToken(perfect(buys = 100, sells = 0))
        val e = r.evidence.first { it.title == "Trade counts (1h)" }
        assertEquals(EvidenceStatus.RISK, e.status)
        assertTrue(e.explanation.contains("No sells observed"))
        assertTrue(r.score <= 89)
        val few = scoreToken(perfect(buys = 100, sells = 1))
        assertEquals(EvidenceStatus.RISK,
            few.evidence.first { it.title == "Trade counts (1h)" }.status)
    }

    // F07: no cliff at 60%; display precision near threshold.
    @Test fun top10Smooth() {
        val a = scoreToken(perfect(top10 = 59.99)).score
        val b = scoreToken(perfect(top10 = 60.0)).score
        assertTrue("59.99=$a 60=$b", abs(a - b) <= 8)
        assertTrue(b <= 54)
        assertTrue(scoreToken(perfect(top10 = 50.0)).score <= 74)
        assertEquals("59.99%", fmtShare(59.99))
        assertEquals("60.00%", fmtShare(60.0))
        assertEquals("<0.1%", fmtShare(0.01))
    }

    // F08: GT Score 0 cannot look solid.
    @Test fun gtZeroCaps() {
        assertTrue(scoreToken(perfect(gt = 0.0)).score <= 54)
        assertFalse(scoreToken(perfect(gt = 0.0)).verdict.startsWith("Looks solid"))
        assertEquals(100, gtScoreCap(50.0))
        assertTrue(gtScoreCap(25.0) in 70..75)
    }

    // F09/F10/F11: age is always a lower bound with a named source.
    @Test fun tokenAgeNeverExact() {
        val conflict = resolveTokenAge(2.0, true, 200.0)!!
        assertEquals(200.0, conflict.days, 0.001)
        assertFalse(conflict.exact)
        assertTrue(conflict.source.contains("pool"))
        val sigOnly = resolveTokenAge(400.0, true, null)!!
        assertFalse(sigOnly.exact)
        assertTrue(sigOnly.source.contains("RPC"))
        val poolOnly = resolveTokenAge(null, false, 90.0)!!
        assertEquals(90.0, poolOnly.days, 0.001)
        assertTrue(poolOnly.source.contains("pool"))
        // Evidence source follows the actual evidence, not a fixed RPC label.
        val e = scoreToken(perfect(tokenAge = poolOnly))
            .evidence.first { it.title == "Token age" }
        assertTrue(e.source.contains("pool"))
        assertTrue(e.value.startsWith("at least"))
    }

    // F12/F14: credited liquidity disclosed even below the 100x suspect label.
    @Test fun creditedLiquidityDisclosed() {
        // reserve/volume = 100 -> credited far below reported.
        val r = scoreToken(perfect(liq = 500_000.0, volume = 5_000.0))
        val liqE = r.evidence.first { it.title == "Selected pool liquidity" }
        assertTrue(liqE.explanation.contains("credited for scoring"))
        val fdvE = r.evidence.first { it.title == "Solana FDV vs liquidity" }
        assertTrue(fdvE.explanation.contains("credited for scoring"))
        assertTrue(fdvE.explanation.contains("reported reserve"))
    }

    // F15/F27: invalid change / counts are UNKNOWN at parse helpers.
    @Test fun invalidValuesUnknown() {
        assertEquals(null, (-150.0).validChangeOrNull())
        assertEquals(-100.0, (-100.0).validChangeOrNull())
    }

    // F19: thinner data does not notify as risk drop nor overwrite baseline.
    @Test fun watchDecision() {
        val thinner = watchScoreDecision(100, 79, unknownCount = 1, criticalUnknown = 1, lastUnknownCount = 0)
        assertFalse(thinner.notifyRiskDrop)
        assertTrue(thinner.notifyChecksUnavailable)
        assertFalse(thinner.updateBaseline)
        val real = watchScoreDecision(100, 80, unknownCount = 0, criticalUnknown = 0, lastUnknownCount = 0)
        assertTrue(real.notifyRiskDrop)
        assertTrue(real.updateBaseline)
        val sameCoverage = watchScoreDecision(90, 70, unknownCount = 3, criticalUnknown = 0, lastUnknownCount = 3)
        assertTrue(sameCoverage.notifyRiskDrop)
    }

    // F20: share-card short address.
    @Test fun shortAddressFormat() {
        assertEquals("EPjF…Dt1v", shortAddress("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"))
    }
}
