package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Test

class V1114UiTest {
    @Test fun compactPriceShortensTinyPrices() {
        assertEquals("$0.001499", fmtPriceCompact(0.00149889))
        assertEquals("$0.0001226", fmtPriceCompact(0.00012261))
        assertEquals("$58.05", fmtPriceCompact(58.05))
        assertEquals("—", fmtPriceCompact(null))
        assertEquals("$0", fmtPriceCompact(0.0))
    }
}
