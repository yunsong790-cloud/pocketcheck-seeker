package com.pocketcheck_app

import com.solanamobile.seekerconnect.SeekerConnectException
import org.junit.Assert.assertEquals
import org.junit.Test

class V110WalletErrorTest {
    @Test fun sessionClosedTellsUserNotToSwitchApps() {
        val error = SeekerConnectException(
            SeekerConnectException.Code.SESSION_CLOSED,
            "closed",
        )
        assertEquals(
            "The wallet session ended. Try again and wait for the wallet to return automatically — do not switch apps.",
            walletErrorMessage(error),
        )
    }

    @Test fun declinedSigningSaysNothingWasSigned() {
        val error = SeekerConnectException(
            SeekerConnectException.Code.REQUEST_DECLINED,
            "declined",
        )
        assertEquals(
            "The wallet request was declined. Nothing was signed.",
            walletErrorMessage(error),
        )
    }
}
