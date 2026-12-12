package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Test

class PoolSelectionTest {
    private fun candidate(name: String, reserve: Double, volume: Double) = PoolCandidate(
        pool = Pool(
            name = name, address = name, baseToken = "x", priceUsd = null,
            reserveUsd = reserve, volume24h = volume, change24h = 0.0,
            change1h = 0.0, createdAt = "2024-01-01T00:00:00Z",
            buys1h = 0, sells1h = 0, dex = "orca",
        ),
        priceUsd = 1.0, fdvUsd = null, marketCapUsd = null,
    )

    @Test fun ignoresAbsurdReservePool() {
        val absurd = candidate("GRAM / USDC", 9_992_287_517.0, 106_168.0)
        val real = candidate("SOL / USDC", 14_299_908.0, 56_005_461.0)
        assertEquals("SOL / USDC", selectPoolCandidate(listOf(absurd, real))?.pool?.name)
    }

    @Test fun normalLargestPoolStillWins() {
        val small = candidate("small", 100_000.0, 50_000.0)
        val large = candidate("large", 2_000_000.0, 500_000.0)
        assertEquals("large", selectPoolCandidate(listOf(small, large))?.pool?.name)
    }

    @Test fun fallbackUsesVolumeWhenAllFiltered() {
        val quiet = candidate("quiet", 1_000_000.0, 100.0)
        val traded = candidate("traded", 500_000.0, 1_000.0)
        assertEquals("traded", selectPoolCandidate(listOf(quiet, traded))?.pool?.name)
    }

    @Test fun zeroPercentHasNoSign() {
        assertEquals("0.0%", fmtPct(0.0))
        assertEquals("0.0%", fmtPct(0.04))
        assertEquals("0.0%", fmtPct(-0.04))
        assertEquals("+0.1%", fmtPct(0.06))
    }
}
