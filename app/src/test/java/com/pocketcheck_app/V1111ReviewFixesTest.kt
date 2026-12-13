package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Third-round three-model review counterexamples (v1.1.11). */
class V1111ReviewFixesTest {
    private fun perfect(
        mint: String = "no", freeze: String = "no", top10: Double? = 10.0,
        liq: Double? = 5_000_000.0, volume: Double? = 1_000_000.0,
        honeypot: String = "no", dev: Double? = 0.0, gt: Double? = 100.0,
        extensions: List<String>? = emptyList(), buys: Int? = 90, sells: Int? = 10,
        change: Double? = 0.0, fdv: Double? = 10_000_000.0,
        createdAt: String = "2024-01-01T00:00:00Z",
    ) = TokenReport(
        address = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
        name = "Test", symbol = "TST", imageUrl = "",
        gtScore = gt, gtVerified = true, holdersCount = 500_000, top10Pct = top10,
        mintAuthority = mint, freezeAuthority = freeze, isHoneypot = honeypot,
        devHoldingPct = dev, priceUsd = 1.0, fdvUsd = fdv, marketCapUsd = 10_000_000.0,
        topPool = Pool("TST / SOL", "pool", "x", 1.0, liq, volume, change, 0.0,
            createdAt, buys, sells, "raydium"),
        tokenExtensions = extensions,
    )

    @Test fun singleCriticalUnknownCannotReach100() {
        assertTrue(scoreToken(perfect(honeypot = "")).score <= 79)
        assertTrue(scoreToken(perfect(mint = "")).score <= 79)
        assertTrue(scoreToken(perfect(top10 = null)).score <= 79)
        assertTrue(scoreToken(perfect(extensions = null)).score <= 79)
        assertTrue(scoreToken(perfect(honeypot = "", extensions = null, change = null)).score <= 69)
    }

    @Test fun explicitRisksCannotReach100() {
        assertTrue(scoreToken(perfect(dev = 50.0)).score <= 49)
        assertTrue(scoreToken(perfect(dev = 90.0, top10 = null)).score <= 39)
        assertTrue(scoreToken(perfect(top10 = 60.0)).score <= 54)
        assertTrue(scoreToken(perfect(change = -80.0)).score <= 89)
        assertTrue(scoreToken(perfect(dev = 50.0, change = -80.0, buys = 10, sells = 90)).score <= 49)
    }

    @Test fun verdictBandMatchesScore() {
        val low = scoreToken(perfect(mint = "", freeze = "", liq = 1.0, volume = 1.0))
        assertTrue(low.score < 35)
        assertTrue(low.verdict.startsWith("High risk"))
        for (r in listOf(perfect(), perfect(mint = "yes", liq = 1.0, volume = 1.0),
            perfect(honeypot = "", dev = null), perfect(dev = 55.0))) {
            val band = when {
                r.let { scoreToken(it).score } >= 75 -> "Looks solid"
                scoreToken(r).score >= 55 -> "Review advised"
                scoreToken(r).score >= 35 -> "Risky"
                else -> "High risk"
            }
            assertTrue(scoreToken(r).verdict.startsWith(band))
        }
    }

    @Test fun missingTradeSideIsUnknown() {
        val r = scoreToken(perfect(buys = 100, sells = null))
        val e = r.evidence.first { it.title == "Trade counts (1h)" }
        assertEquals(EvidenceStatus.UNKNOWN, e.status)
    }

    @Test fun invalidBusinessValuesAreUnknown() {
        assertEquals(EvidenceStatus.UNKNOWN,
            scoreToken(perfect(top10 = -5.0)).evidence.first { it.title == "Top 10 holders" }.status)
        assertEquals(EvidenceStatus.UNKNOWN,
            scoreToken(perfect(top10 = 0.0)).evidence.first { it.title == "Top 10 holders" }.status)
        assertEquals(EvidenceStatus.UNKNOWN,
            scoreToken(perfect(dev = -5.0)).evidence.first { it.title == "Developer holding" }.status)
        assertEquals(EvidenceStatus.UNKNOWN,
            scoreToken(perfect(gt = 999.0)).evidence.first { it.title == "GT Score" }.status)
        assertEquals(EvidenceStatus.UNKNOWN,
            scoreToken(perfect(fdv = -100.0)).evidence.first { it.title == "Solana FDV vs liquidity" }.status)
        assertEquals(EvidenceStatus.UNKNOWN,
            scoreToken(perfect(createdAt = "2999-01-01T00:00:00Z"))
                .evidence.first { it.title == "Selected pool age" }.status)
    }

    @Test fun reserveVolumeBoundaryHasNoCliff() {
        val a = effectiveLiquidityUsd(100_000.0, 1_000.0, discounted = false)!!
        val b = effectiveLiquidityUsd(100_000.0, 999.0, discounted = true)!!
        assertTrue("a=$a b=$b", abs(a - b) < 2_000.0)
        assertNull(effectiveLiquidityUsd(2_000_000.0, null, discounted = true))
        assertEquals(0.0, effectiveLiquidityUsd(2_000_000.0, 0.0, discounted = true)!!, 0.001)
    }

    @Test fun extensionsMissingArrayIsUnknown() {
        assertNull(classifyMintExtensions(TOKEN_2022_PROGRAM_ID, "mint", null))
        assertEquals(emptyList<String>(), classifyMintExtensions(TOKEN_2022_PROGRAM_ID, "mint", emptyList()))
    }

    @Test fun coverageCountsPresent() {
        val r = scoreToken(perfect(honeypot = ""))
        assertEquals(r.evidence.size, r.checksTotal)
        assertTrue(r.checksAvailable < r.checksTotal)
    }
}
