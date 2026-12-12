package com.pocketcheck_app

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletUiState(
    val address: String? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val dialogs = SeekerConnectDialogState()

    // The identity domain serves favicon.ico and /.well-known/assetlinks.json
    // so wallets can verify this Android app's package and signing certificate.
    private val seekerConnect = SeekerConnect(
        SeekerConnectConfig(
            identity = DappIdentity("PocketCheck", "https://pocketcheck-app.yunsong790.workers.dev", "favicon.ico"),
            chain = "solana:devnet",
        ),
        MwaSeekerLink(application),
        SharedPreferencesAuthorizationCache(application),
        dialogs,
    )

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    init {
        seekerConnect.authorization
            .onEach { authorization -> _uiState.update { it.copy(address = authorization?.accounts?.firstOrNull()?.address) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { try { seekerConnect.restore() } catch (e: Exception) { _uiState.update { it.copy(message = null) } } }
    }

    fun connect(host: ComponentActivity) = host.lifecycleScope.launch {
        perform { seekerConnect.connect(host); null }
    }

    fun signMessage(host: ComponentActivity, message: String) = host.lifecycleScope.launch {
        perform {
            val address = checkNotNull(_uiState.value.address)
            val signature = seekerConnect.signMessages(host, listOf(address), listOf(message.encodeToByteArray())).single()
            "Signature: ${Base58.encodeToString(signature)}"
        }
    }

    fun disconnect() = viewModelScope.launch {
        perform { seekerConnect.disconnect(); null }
    }

    private suspend fun perform(action: suspend () -> String?) {
        _uiState.update { it.copy(isLoading = true, message = null) }
        try {
            val message = action()
            _uiState.update { it.copy(message = message) }
        } catch (e: Exception) {
            _uiState.update { it.copy(message = walletErrorMessage(e)) }
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}

internal fun walletErrorMessage(error: Throwable): String {
    val code = (error as? SeekerConnectException)?.code
    return when (code) {
        SeekerConnectException.Code.NO_WALLET_FOUND ->
            "No compatible wallet was found on this phone."
        SeekerConnectException.Code.ASSOCIATION_FAILED,
        SeekerConnectException.Code.SESSION_CLOSED ->
            "The wallet session ended. Try again and wait for the wallet to return automatically — do not switch apps."
        SeekerConnectException.Code.AUTHORIZATION_DECLINED ->
            "Wallet connection was declined. Tap Connect and approve in your wallet."
        SeekerConnectException.Code.REQUEST_DECLINED ->
            "The wallet request was declined. Nothing was signed."
        SeekerConnectException.Code.CANCELLED ->
            "The wallet request was cancelled. Nothing was signed."
        SeekerConnectException.Code.WALLET_ERROR, null ->
            "That didn't work. Please try again and wait for the wallet to return automatically."
    }
}
