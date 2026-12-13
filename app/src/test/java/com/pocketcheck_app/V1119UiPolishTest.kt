package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** v1.1.19: UI-review polish (issuer banner keyed by exact mint). */
class V1119UiPolishTest {
    @Test fun issuerBannerOnlyForRecognizedStablecoins() {
        assertEquals("Circle USDC", recognizedStablecoin("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"))
        assertEquals("Tether USDT", recognizedStablecoin("Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB"))
        assertNull(recognizedStablecoin("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"))
    }
}
