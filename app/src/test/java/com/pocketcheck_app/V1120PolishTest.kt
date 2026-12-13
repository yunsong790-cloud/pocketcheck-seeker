package com.pocketcheck_app

import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.1.20: plain-English one-sentence summary (Gemini polish). */
class V1120PolishTest {
    private fun report(
        address: String = "SomeMemecoin1111111111111111111111111111111",
        top10: Double? = 10.0, reserve: Double? = 5_000_000.0,
        honeypot: String = "no",
    ) = TokenReport(
        address = address, name = "Test", symbol = "TST", imageUrl = "",
        gtScore = 80.0, gtVerified = true, holdersCount = 100_000, top10Pct = top10,
        mintAuthority = "no", freezeAuthority = "no", isHoneypot = honeypot,
        devHoldingPct = 0.0, priceUsd = 1.0, fdvUsd = 10_000_000.0,
        marketCapUsd = 10_000_000.0,
        topPool = Pool("TST / SOL", "pool", address, 1.0, reserve, 1_000_000.0,
            0.0, 0.0, "2020-01-01T00:00:00Z", 100, 100, "orca"),
        tokenExtensions = emptyList(),
        tokenAge = TokenAge(1000.0, false),
    )

    @Test fun stablecoinSummarySaysIssuerNormal() {
        val r = report(address = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v", top10 = 42.9)
        val s = plainEnglishSummary(r, scoreToken(r))
        assertTrue(s, s.contains("issuer controls are normal"))
        assertTrue(s, s.contains("don't judge it like a new memecoin"))
    }

    @Test fun concentratedThinPoolSummaryIsBlunt() {
        val r = report(top10 = 55.0, reserve = 30_000.0)
        val s = plainEnglishSummary(r, scoreToken(r))
        assertTrue(s, s.contains("pool is thin"))
    }

    @Test fun honeypotSummaryWarns() {
        val r = report(honeypot = "yes")
        assertTrue(plainEnglishSummary(r, scoreToken(r)).contains("honeypot"))
    }

    @Test fun solidSummaryStillNoGuarantee() {
        val r = report()
        val risk = scoreToken(r)
        assertTrue("score=${risk.score}", risk.score >= 75)
        assertTrue(plainEnglishSummary(r, risk).contains("not a guarantee"))
    }
}
