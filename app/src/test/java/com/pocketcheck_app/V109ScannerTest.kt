package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class V109ScannerTest {
    private val usdc = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    private val bonk = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"

    @Test fun qrImageAddressExtraction() {
        assertEquals(usdc, extractAddress(usdc))
        assertEquals(bonk, extractAddress("solana:$bonk"))
        assertEquals(usdc, extractAddress("https://example.com/token/$usdc"))
    }

    @Test fun unrelatedQrTextIsRejected() {
        assertNull(extractAddress("hello pocketcheck"))
    }
}
