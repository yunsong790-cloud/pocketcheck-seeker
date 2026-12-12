package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvidenceRiskTest {
    private fun unknownReport() = TokenReport(
        address = "11111111111111111111111111111111",
        name = "Unknown",
        symbol = "?",
        imageUrl = "",
        gtScore = null,
        gtVerified = null,
        holdersCount = null,
        top10Pct = null,
        mintAuthority = "",
        freezeAuthority = "",
        isHoneypot = "",
        devHoldingPct = null,
        priceUsd = null,
        fdvUsd = null,
        marketCapUsd = null,
        topPool = null,
        poolsFetchFailed = true,
    )

    @Test fun missingDataIsUnknownNotRiskOrPassed() {
        val result = scoreToken(unknownReport())
        assertEquals(39, result.score) // 50 -5 honeypot unknown -3 dev unknown -3 extensions unknown
        assertTrue(result.evidence.isNotEmpty())
        assertTrue(result.evidence.all { it.status == EvidenceStatus.UNKNOWN })
        assertTrue(result.evidence.all { it.source.startsWith("CoinGecko") || it.source.startsWith("Solana") })
    }

    @Test fun knownRiskAndPassedChecksKeepTheirStatuses() {
        val report = unknownReport().copy(
            gtScore = 20.0,
            gtVerified = false,
            mintAuthority = "yes",
            freezeAuthority = "no",
            isHoneypot = "no",
        )
        val result = scoreToken(report)
        assertTrue(result.evidence.any { it.title == "GT Score" && it.status == EvidenceStatus.RISK })
        assertTrue(result.evidence.any { it.title == "Mint authority" && it.status == EvidenceStatus.RISK })
        assertTrue(result.evidence.any { it.title == "Freeze authority" && it.status == EvidenceStatus.NORMAL })
        assertTrue(result.evidence.any { it.title == "Honeypot check" && it.status == EvidenceStatus.NORMAL })
        assertTrue(result.evidence.any { it.title == "Top 10 holders" && it.status == EvidenceStatus.UNKNOWN })
    }
}
