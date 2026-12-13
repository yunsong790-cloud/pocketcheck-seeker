package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskScoreTest {
    private fun report(
        mint: String = "no", freeze: String = "no", top10: Double = 15.0,
        liq: Double = 2_000_000.0, gt: Double = 80.0, verified: Boolean = true,
    ) = TokenReport(
        address = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
        name = "Test", symbol = "TST", imageUrl = "",
        gtScore = gt, gtVerified = verified,
        holdersCount = 100_000, top10Pct = top10,
        mintAuthority = mint, freezeAuthority = freeze,
        isHoneypot = "no", devHoldingPct = 0.0,
        priceUsd = 1.0, fdvUsd = 10_000_000.0, marketCapUsd = 10_000_000.0,
        topPool = Pool(
            name = "TST / SOL", address = "pool", baseToken = "x",
            priceUsd = 1.0, reserveUsd = liq, volume24h = 500_000.0,
            change24h = 2.0, change1h = 0.5,
            createdAt = "2024-01-01T00:00:00Z",
            buys1h = 60, sells1h = 40, dex = "raydium",
        ),
        tokenExtensions = emptyList(),
    )

    @Test fun solidTokenScoresHigh() {
        assertTrue(scoreToken(report()).score >= 75)
    }

    @Test fun rugShapeScoresLow() {
        val r = scoreToken(
            report(mint = "yes", freeze = "yes", top10 = 85.0, liq = 3_000.0, gt = 20.0, verified = false)
        )
        assertTrue(r.score < 35)
    }

    @Test fun extractAddressFromSolanaUri() {
        assertEquals(
            "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
            extractAddress("solana:DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263?amount=1")
        )
    }

    @Test fun extractAddressRejectsGarbage() {
        assertEquals(null, extractAddress("hello world"))
    }

    @Test fun shareFormatHasNoPlusSign() {
        assertEquals("41.0%", fmtShare(40.97))
        assertEquals("+2.0%", fmtPct(2.0))
    }

    @Test fun reasonsNeverShowSignedShare() {
        val r = scoreToken(report(top10 = 85.0))
        assertTrue(r.evidence.none { it.explanation.contains("own +") })
    }

    @Test fun extractAddressFromUrl() {
        assertEquals(
            "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
            extractAddress("https://example.com/token/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263")
        )
    }
}
