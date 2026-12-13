package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * v1.1.9 counterexamples from the morning audit + real-device findings.
 * The base report is deliberately "perfect" (every other signal maxed) so a
 * passing cap proves the cap, not weak points, keeps the score down.
 */
class V119FixesTest {
    private fun perfect(
        mint: String = "no", freeze: String = "no",
        top10: Double? = 10.0, liq: Double? = 5_000_000.0,
        volume: Double? = 1_000_000.0,
        honeypot: String = "no", dev: Double? = 0.0,
        gt: Double? = 100.0, verified: Boolean? = true,
        extensions: List<String>? = emptyList(),
        discounted: Boolean = false,
    ) = TokenReport(
        address = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
        name = "Test", symbol = "TST", imageUrl = "",
        gtScore = gt, gtVerified = verified,
        holdersCount = 500_000, top10Pct = top10,
        mintAuthority = mint, freezeAuthority = freeze,
        isHoneypot = honeypot, devHoldingPct = dev,
        priceUsd = 1.0, fdvUsd = 10_000_000.0, marketCapUsd = 10_000_000.0,
        topPool = Pool(
            name = "TST / SOL", address = "pool", baseToken = "x",
            priceUsd = 1.0, reserveUsd = liq, volume24h = volume,
            change24h = 2.0, change1h = 0.5,
            createdAt = "2024-01-01T00:00:00Z",
            buys1h = 60, sells1h = 40, dex = "raydium",
        ),
        poolLiquidityDiscounted = discounted,
        tokenExtensions = extensions,
    )

    // 1. Score saturation caps ---------------------------------------------

    @Test fun perfectTokenCanScoreHigh() {
        assertTrue(scoreToken(perfect()).score >= 90)
    }

    @Test fun mintAndFreezeBothActiveCannotReach95() {
        val r = scoreToken(perfect(mint = "yes", freeze = "yes"))
        assertTrue("score=${r.score}", r.score <= 39)
    }

    @Test fun singleActiveAuthorityCapsAt54() {
        assertTrue(scoreToken(perfect(mint = "yes")).score <= 54)
        assertTrue(scoreToken(perfect(freeze = "yes")).score <= 54)
    }

    @Test fun twoCriticalUnknownsCannotReach100OrLookSolid() {
        // Mint + freeze unknown, everything else perfect.
        val r = scoreToken(perfect(mint = "", freeze = ""))
        assertTrue("score=${r.score}", r.score <= 74)
        // Honeypot + top-10 unknown likewise.
        assertTrue(scoreToken(perfect(honeypot = "", top10 = null)).score <= 74)
    }

    @Test fun threeCriticalUnknownsCapBelow60() {
        assertTrue(scoreToken(perfect(mint = "", freeze = "", honeypot = "")).score <= 59)
    }

    @Test fun top10Over60CapsAt54() {
        assertTrue(scoreToken(perfect(top10 = 61.0)).score <= 54)
        assertTrue(scoreToken(perfect(top10 = 95.0)).score <= 44)
    }

    @Test fun liquidityCapHasNo10kCliff() {
        val below = liquidityScoreCap(9_999.0)
        val above = liquidityScoreCap(10_001.0)
        assertTrue("below=$below above=$above", abs(above - below) <= 2)
        assertTrue(above <= 56)
        // Monotonic and smooth across the old cliff neighbourhood.
        var prev = liquidityScoreCap(100.0)
        for (liq in listOf(500.0, 1_000.0, 5_000.0, 9_000.0, 11_000.0, 20_000.0, 50_000.0, 200_000.0, 2_000_000.0)) {
            val cap = liquidityScoreCap(liq)
            assertTrue("liq=$liq cap=$cap prev=$prev", cap >= prev)
            prev = cap
        }
        assertEquals(29, liquidityScoreCap(0.0))
        assertTrue(liquidityScoreCap(500.0) <= 39)
        assertTrue(liquidityScoreCap(null) <= 60)
        // A perfect token just over $10K liquidity still cannot look solid.
        assertTrue(scoreToken(perfect(liq = 10_001.0, volume = 5_000.0)).score <= 56)
    }

    // 2. Mainnet holdings aggregation ---------------------------------------

    @Test fun aggregateHoldingsMergesSameMintAndDropsJunk() {
        val merged = aggregateHoldings(
            listOf(
                Holding("mintA", 1.5), Holding("mintA", 2.5),
                Holding("mintB", 10.0), Holding("mintC", 0.0),
                Holding("mintD", Double.NaN), Holding("", 5.0),
            )
        )
        assertEquals(listOf(Holding("mintB", 10.0), Holding("mintA", 4.0)), merged)
    }

    // 3. Quote-pool chart ----------------------------------------------------

    @Test fun quotePoolChartNeverDrawn() {
        assertFalse(shouldShowSparkline(poolIsQuote = true, closesCount = 24))
        assertTrue(shouldShowSparkline(poolIsQuote = false, closesCount = 24))
        assertFalse(shouldShowSparkline(poolIsQuote = false, closesCount = 1))
    }

    // 6. Token-2022 mint validation -----------------------------------------

    @Test fun nonMintAccountNeverProvesNoExtensions() {
        // A token account (or any non-mint) is UNKNOWN, not "None".
        assertNull(classifyMintExtensions(TOKEN_2022_PROGRAM_ID, "account", null))
        assertNull(classifyMintExtensions(SPL_TOKEN_PROGRAM_ID, "account", null))
        assertNull(classifyMintExtensions("SomeOtherProgram1111111111111111111111111", "mint", null))
        assertNull(classifyMintExtensions(null, null, null))
        // Real mints: classic SPL has none by construction; Token-2022 reports.
        assertEquals(emptyList<String>(), classifyMintExtensions(SPL_TOKEN_PROGRAM_ID, "mint", null))
        assertEquals(
            listOf("transferFeeConfig"),
            classifyMintExtensions(TOKEN_2022_PROGRAM_ID, "mint", listOf("transferFeeConfig")),
        )
        assertEquals(emptyList<String>(), classifyMintExtensions(TOKEN_2022_PROGRAM_ID, "mint", null))
    }

    @Test fun extensionEvidenceUsesShortLabel() {
        val r = scoreToken(perfect(extensions = listOf("permanentDelegate")))
        assertTrue(r.evidence.any { it.title == "Token extensions" })
        assertTrue(r.evidence.none { it.title == "Token-2022 extensions" })
    }

    // 7. Same-pool selection --------------------------------------------------

    private fun candidate(name: String, reserve: Double, volume: Double, isBase: Boolean = true) =
        PoolCandidate(
            isBase = isBase,
            pool = Pool(
                name = name, address = name, baseToken = "x", priceUsd = null,
                reserveUsd = reserve, volume24h = volume, change24h = 0.0,
                change1h = 0.0, createdAt = "2024-01-01T00:00:00Z",
                buys1h = 0, sells1h = 0, dex = "orca",
            ),
            priceUsd = 1.0, fdvUsd = null, marketCapUsd = null,
        )

    @Test fun preferredTrendingPoolIsTheScoredPool() {
        val tapped = candidate("tappedPool", 50_000.0, 20_000.0)
        val bigger = candidate("biggerPool", 5_000_000.0, 1_000_000.0)
        assertEquals(
            "tappedPool",
            selectPoolCandidate(listOf(bigger, tapped), preferredPoolAddress = "tappedPool")?.pool?.name,
        )
        // Unknown preferred pool falls back to normal selection.
        assertEquals(
            "biggerPool",
            selectPoolCandidate(listOf(bigger, tapped), preferredPoolAddress = "missing")?.pool?.name,
        )
    }

    // 8. Share image spec -----------------------------------------------------

    @Test fun shareImageIsPngWithReadGrant() {
        val spec = shareImageSpec()
        assertEquals("image/png", spec.mimeType)
        assertTrue(spec.grantReadPermission)
    }

    // 9. P1: extraction, NaN, fallback discount ------------------------------

    @Test fun signatureIsNotTruncatedIntoAnAddress() {
        // 88-char base58 signature shape.
        val signature = "5".repeat(88)
        assertNull(extractAddress(signature))
        assertNull(extractAddress("tx: $signature done"))
        assertNull(extractAddress("solana:$signature"))
        // A real address after a signature is still found, untruncated.
        val mint = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
        assertEquals(mint, extractAddress("sig $signature mint $mint"))
        assertEquals(mint, extractAddress("solana:$mint?amount=1"))
    }

    @Test fun nanInputsAreUnknownNotSafeOrCrash() {
        val r = scoreToken(
            perfect(
                gt = Double.NaN, dev = Double.NaN, top10 = Double.NaN,
                liq = Double.NaN, extensions = null,
            )
        )
        assertTrue(r.score in 0..74)
        assertTrue(r.evidence.first { it.title == "GT Score" }.status == EvidenceStatus.UNKNOWN)
        assertTrue(r.evidence.first { it.title == "Top 10 holders" }.status == EvidenceStatus.UNKNOWN)
        assertTrue(r.evidence.first { it.title == "Selected pool liquidity" }.status == EvidenceStatus.UNKNOWN)
        assertEquals("—", fmtUsd(Double.NaN))
        assertEquals("—", fmtUsd(Double.POSITIVE_INFINITY))
        assertEquals("—", fmtPct(Double.NaN))
        assertEquals("—", fmtShare(Double.NaN))
    }

    @Test fun fallbackReserveIsNotCountedInFull() {
        // $1M reported reserve on $1K volume: credited at most 5x volume.
        assertEquals(5_000.0, effectiveLiquidityUsd(1_000_000.0, 1_000.0, discounted = true)!!, 0.001)
        assertEquals(1_000_000.0, effectiveLiquidityUsd(1_000_000.0, 1_000.0, discounted = false)!!, 0.001)
        assertTrue(reserveIsSuspect(1_000_000.0, 1_000.0))
        assertFalse(reserveIsSuspect(1_000_000.0, 500_000.0))
        // Fallback selection marks the reserve suspect...
        val quiet = candidate("quiet", 1_000_000.0, 100.0)
        val traded = candidate("traded", 500_000.0, 1_000.0)
        val picked = selectPoolCandidate(listOf(quiet, traded))
        assertEquals("traded", picked?.pool?.name)
        assertTrue(picked!!.reserveSuspect)
        // ...and a perfect token on discounted liquidity cannot look solid.
        val r = scoreToken(perfect(liq = 1_000_000.0, volume = 1_000.0, discounted = true))
        assertTrue("score=${r.score}", r.score <= 54)
        assertTrue(
            r.evidence.first { it.title == "Selected pool liquidity" }
                .explanation.contains("only")
        )
    }
}
