package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Test

class FmtUsdTest {
    @Test fun smallPricesUseSubscriptZeros() {
        assertEquals("$0.0₃27", fmtUsd(0.00027))
        assertEquals("$0.0₄54", fmtUsd(0.000054))
        assertEquals("$0.0₅40", fmtUsd(0.0000040))
        assertEquals("$0.0₂12", fmtUsd(0.0012))
        assertEquals("$0.0₈15", fmtUsd(0.0000000015))
    }

    @Test fun roundingAcrossDecade() {
        assertEquals("$0.0₂10", fmtUsd(0.000996))
    }

    @Test fun normalPricesUnchanged() {
        assertEquals("$1.00", fmtUsd(1.00))
        assertEquals("$57.88", fmtUsd(57.88))
        assertEquals("$0.1234", fmtUsd(0.1234))
        assertEquals("$0.0100", fmtUsd(0.01))
        assertEquals("$358.4K", fmtUsd(358_400.0))
        assertEquals("$15.16M", fmtUsd(15_160_000.0))
        assertEquals("$69.78B", fmtUsd(69_780_000_000.0))
    }

    @Test fun nullAndZero() {
        assertEquals("—", fmtUsd(null))
        assertEquals("$0", fmtUsd(0.0))
    }
}
