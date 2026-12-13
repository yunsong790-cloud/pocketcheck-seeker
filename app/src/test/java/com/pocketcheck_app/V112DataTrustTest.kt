package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V112DataTrustTest {
    private fun report() = TokenReport(
        address = "11111111111111111111111111111111", name = "Unknown", symbol = "?",
        imageUrl = "", gtScore = null, gtVerified = null, holdersCount = null,
        top10Pct = null, mintAuthority = "", freezeAuthority = "", isHoneypot = "",
        devHoldingPct = null, priceUsd = null, fdvUsd = null, marketCapUsd = null,
        topPool = null, poolsFetchFailed = true,
    )
    private fun pool(reserve: Double?) = Pool(
        name = "A / B", address = "pool", baseToken = "11111111111111111111111111111111",
        priceUsd = 1.0, reserveUsd = reserve, volume24h = 100000.0, change24h = 1.0,
        change1h = 0.0, createdAt = "2024-01-01T00:00:00Z", buys1h = 50, sells1h = 50, dex = "orca",
    )

    @Test fun allUnknownIsInsufficientData() {
        val r = scoreToken(report())
        assertTrue(r.verdict.contains("insufficient data", true))
        assertTrue(r.score <= 60)
    }

    @Test fun missingLiquidityIsUnknownNotZeroRisk() {
        val r = scoreToken(report().copy(
            gtScore = 90.0, gtVerified = true, mintAuthority = "no", freezeAuthority = "no",
            isHoneypot = "no", devHoldingPct = 0.0, top10Pct = 10.0, holdersCount = 100000,
            topPool = pool(null), poolsFetchFailed = false, fdvUsd = 1000000.0,
        ))
        val liq = r.evidence.first { it.title == "Selected pool liquidity" }
        assertEquals(EvidenceStatus.UNKNOWN, liq.status)
    }

    @Test fun basePoolPreferredOverQuotePool() {
        val quote = PoolCandidate(isBase = false, pool = pool(999999999.0), priceUsd = 1.0, fdvUsd = null, marketCapUsd = null)
        val base = PoolCandidate(isBase = true, pool = pool(1000000.0), priceUsd = 1.0, fdvUsd = 1.0, marketCapUsd = 1.0)
        assertEquals(true, selectPoolCandidate(listOf(quote, base))?.isBase)
    }

    @Test fun quotePoolFdvRatioIsUnknownButLiquidityUsable() {
        val r = scoreToken(report().copy(
            gtScore = 90.0, gtVerified = true, mintAuthority = "no", freezeAuthority = "no",
            isHoneypot = "no", devHoldingPct = 0.0, top10Pct = 10.0, holdersCount = 100000,
            topPool = pool(1000000.0), poolsFetchFailed = false, poolIsQuote = true,
        ))
        assertEquals(EvidenceStatus.NORMAL, r.evidence.first { it.title == "Selected pool liquidity" }.status)
        assertEquals(EvidenceStatus.UNKNOWN, r.evidence.first { it.title == "Solana FDV vs liquidity" }.status)
    }
}
