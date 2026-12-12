package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Test

class FmtUsdTest {
    @Test fun smallPricesUsePlainDecimals() {
        assertEquals("$0.00028", fmtUsd(0.00028))
        assertEquals("$0.000053", fmtUsd(0.000053))
        assertEquals("$0.0000039", fmtUsd(0.0000039))
        assertEquals("$0.0012", fmtUsd(0.0012))
        assertEquals("$0.000996", fmtUsd(0.000996))
        assertEquals("$<0.00000001", fmtUsd(0.0000000015))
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
