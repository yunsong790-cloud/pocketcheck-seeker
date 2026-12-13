package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.1.12: holdings by USD value, token age instead of pool age. */
class V1112HoldingsTokenAgeTest {
    @Test fun holdingsSortByValueUnknownLast() {
        val sorted = sortHoldingsByValue(listOf(
            Holding("aaa", 1_000_000.0, priceUsd = null),      // huge qty, unknown
            Holding("bbb", 2.0, priceUsd = 50.0),             // $100
            Holding("ccc", 10.0, priceUsd = 50.0),            // $500
            Holding("ddd", 5.0, priceUsd = 0.0),              // invalid quote
        ))
        assertEquals(listOf("ccc", "bbb", "aaa", "ddd"), sorted.map { it.mint })
        assertNull(sorted[2].valueUsd)
        assertEquals(500.0, sorted[0].valueUsd!!, 0.001)
    }

    @Test fun resolveTokenAgeExactAndLowerBound() {
        // v1.1.13 (F09/F10): signature history never proves creation, so the
        // result is always an "at least" lower bound with a named source.
        val a = resolveTokenAge(400.0, true, 200.0)!!
        assertEquals(400.0, a.days, 0.001); assertEquals(false, a.exact)
        val b = resolveTokenAge(3.0, false, 200.0)!!
        assertEquals(200.0, b.days, 0.001); assertEquals(false, b.exact)
        val c = resolveTokenAge(3.0, false, null)!!
        assertEquals(3.0, c.days, 0.001); assertEquals(false, c.exact)
        assertNull(resolveTokenAge(null, false, null))
        assertNull(resolveTokenAge(-1.0, true, null))
    }

    private fun report(tokenAge: TokenAge?, poolCreatedAt: String) = TokenReport(
        address = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
        name = "Test", symbol = "TST", imageUrl = "",
        gtScore = 100.0, gtVerified = true, holdersCount = 500_000, top10Pct = 10.0,
        mintAuthority = "no", freezeAuthority = "no", isHoneypot = "no",
        devHoldingPct = 0.0, priceUsd = 1.0, fdvUsd = 10_000_000.0,
        marketCapUsd = 10_000_000.0,
        topPool = Pool("TST / SOL", "pool", "x", 1.0, 5_000_000.0, 1_000_000.0,
            0.0, 0.0, poolCreatedAt, 90, 10, "raydium"),
        tokenExtensions = emptyList(), tokenAge = tokenAge,
    )

    @Test fun oldTokenNewPoolUsesTokenAge() {
        // Pool created yesterday, token proven 400 days old: no brand-new penalty.
        val recent = java.time.Instant.now().minusSeconds(86400).toString()
        val e = scoreToken(report(TokenAge(400.0, false), recent))
            .evidence.first { it.title == "Token age" }
        assertEquals(EvidenceStatus.NORMAL, e.status)
        assertTrue(e.value.startsWith("at least"))
    }

    @Test fun brandNewTokenPenalizedOnlyWhenExact() {
        val e = scoreToken(report(TokenAge(1.0, true), "2024-01-01T00:00:00Z"))
            .evidence.first { it.title == "Token age" }
        assertEquals(EvidenceStatus.RISK, e.status)
    }

    @Test fun unprovenTokenAgeFallsBackToLabeledPoolAge() {
        val e = scoreToken(report(null, "2024-01-01T00:00:00Z"))
            .evidence.first { it.title == "Selected pool age" }
        assertTrue(e.explanation.contains("not the token"))
        // Tiny lower bound must not be treated as proven token age either.
        val e2 = scoreToken(report(TokenAge(1.0, false), "2024-01-01T00:00:00Z"))
            .evidence.first { it.title == "Selected pool age" }
        assertEquals(EvidenceStatus.NORMAL, e2.status)
    }
}
