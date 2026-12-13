package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V108CopyTest {
    private fun report() = TokenReport(
        address = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
        name = "USD Coin",
        symbol = "USDC",
        imageUrl = "",
        gtScore = 79.0,
        gtVerified = true,
        holdersCount = 9_700_000,
        top10Pct = 42.2,
        mintAuthority = "yes",
        freezeAuthority = "yes",
        isHoneypot = "no",
        devHoldingPct = null,
        priceUsd = 0.9974,
        fdvUsd = 8_490_000_000.0,
        marketCapUsd = 69_570_000_000.0,
        topPool = Pool(
            name = "SOL / USDC",
            address = "pool",
            baseToken = "x",
            priceUsd = 0.9974,
            reserveUsd = 14_360_000.0,
            volume24h = 55_430_000.0,
            change24h = -0.3,
            change1h = 0.0,
            createdAt = "2025-01-01T00:00:00Z",
            buys1h = 688,
            sells1h = 709,
            dex = "orca",
        ),
    )

    @Test fun marketCapScopeIsLabeled() {
        assertEquals(
            "$0.9974  ·  Reported market cap $69.57B  ·  Solana FDV $8.49B",
            marketScopeLine(0.9974, 69_570_000_000.0, 8_490_000_000.0),
        )
        assertEquals(
            "$1.00  ·  Solana FDV $8.49B",
            marketScopeLine(1.0, null, 8_490_000_000.0),
        )
    }

    @Test fun evidenceUsesSelectedPoolAndNeutralFdvWarning() {
        val evidence = scoreToken(report()).evidence
        assertTrue(evidence.any { it.title == "Token info verification" && it.value == "Verified" })
        assertTrue(evidence.any { it.title == "Mint authority" && it.status == EvidenceStatus.RISK })
        assertTrue(evidence.any { it.title == "Freeze authority" && it.status == EvidenceStatus.RISK })
        assertTrue(evidence.any { it.title == "Top 10 holders" && it.value == "42.2%" })
        assertTrue(evidence.any { it.title == "Selected pool liquidity" && it.value == "$14.36M" })
        assertTrue(evidence.any { it.title == "Trade counts (1h)" && it.value == "688 buys / 709 sells" })
        assertTrue(
            evidence.any {
                it.title == "Solana FDV vs liquidity" &&
                    it.value == "591x" &&
                    it.explanation.contains("large trades may move the price")
            }
        )
        assertTrue(evidence.none { it.explanation.contains("exit door") || it.title.contains("Top pool") })
    }

    @Test fun poolAgeYearsTrimWholeDecimal() {
        assertEquals("3y old", fmtAgeCompact(365.0 * 3))
        assertEquals("1.5y old", fmtAgeCompact(365.0 * 1.5))
        assertEquals("310d old", fmtAgeCompact(310.0))
    }
}
