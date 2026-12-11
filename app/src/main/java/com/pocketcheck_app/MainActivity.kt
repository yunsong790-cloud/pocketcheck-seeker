package com.pocketcheck_app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketcheck_app.ui.theme.PocketcheckAppTheme
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import kotlinx.coroutines.launch

private val Green = Color(0xFF14F195)
private val Purple = Color(0xFF9945FF)
private val Red = Color(0xFFFF5C5C)
private val Amber = Color(0xFFFFB020)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try { WatchWorker.schedule(this) } catch (e: Exception) { /* alerts optional; never block startup */ }
        setContent {
            PocketcheckAppTheme {
                val viewModel: MainViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PocketCheckApp(
                        wallet = state,
                        onConnect = { viewModel.connect(this) },
                        onSign = { msg -> viewModel.signMessage(this, msg) },
                        onDisconnect = { viewModel.disconnect() },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
                SeekerConnectDialogs(viewModel.dialogs)
            }
        }
    }
}

private enum class Tab { HOME, CHECK, WATCH, WALLET }

@Composable
fun PocketCheckApp(
    wallet: WalletUiState,
    onConnect: () -> Unit,
    onSign: (String) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var checkAddress by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }

    if (scanning) {
        QrScanner(
            onFound = { addr ->
                scanning = false
                checkAddress = addr
                tab = Tab.CHECK
            },
            onClose = { scanning = false }
        )
        return
    }

    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("PocketCheck", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "Scan before you buy. Data by CoinGecko.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(Modifier.weight(1f)) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    onPoolClick = { addr -> checkAddress = addr; tab = Tab.CHECK },
                    onScan = { scanning = true },
                    onPaste = { tab = Tab.CHECK },
                )
                Tab.CHECK -> CheckScreen(
                    initialAddress = checkAddress,
                    onScan = { scanning = true },
                )
                Tab.WATCH -> WatchScreen(
                    onOpen = { addr -> checkAddress = addr; tab = Tab.CHECK }
                )
                Tab.WALLET -> WalletScreen(wallet, onConnect, onSign, onDisconnect)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TabButton("Trending", tab == Tab.HOME, Modifier.weight(1f)) { tab = Tab.HOME }
            TabButton("Check", tab == Tab.CHECK, Modifier.weight(1f)) { tab = Tab.CHECK }
            TabButton("Watch", tab == Tab.WATCH, Modifier.weight(1f)) { tab = Tab.WATCH }
            TabButton("Wallet", tab == Tab.WALLET, Modifier.weight(1f)) { tab = Tab.WALLET }
        }
    }
}

@Composable
private fun TabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val content: @Composable () -> Unit = {
        Text(label, maxLines = 1, softWrap = false, fontSize = 13.sp)
    }
    if (selected) Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp)
    ) { content() }
    else OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp)
    ) { content() }
}

@Composable
fun HomeScreen(onPoolClick: (String) -> Unit, onScan: () -> Unit, onPaste: () -> Unit) {
    var pools by remember { mutableStateOf<List<Pool>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var solPrice by remember { mutableStateOf<Double?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        error = null
        scope.launch {
            try {
                solPrice = Api.solPriceUsd()
                pools = Api.trendingPools()
            } catch (e: Exception) {
                error = "Couldn't load trending pools right now. Check your connection and tap Retry."
            }
        }
    }
    LaunchedEffect(Unit) { load() }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("About to ape a token from X or Telegram?", fontWeight = FontWeight.Bold)
                    Text(
                        "Scan its QR or paste the address. PocketCheck reads CoinGecko " +
                            "liquidity, holder and authority data and gives a plain-language verdict.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onScan) { Text("Scan QR") }
                        OutlinedButton(onClick = onPaste) { Text("Paste address") }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Trending on Solana", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    solPrice?.let { "SOL ${fmtUsd(it)}" } ?: "",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "Tap any pool to run a PocketCheck on its token.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        when {
            error != null -> item {
                Column {
                    Text(error!!, color = Red)
                    Button(onClick = { load() }) { Text("Retry") }
                }
            }
            pools == null -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            else -> items(pools!!) { pool ->
                Card(
                    Modifier.fillMaxWidth().clickable { onPoolClick(pool.baseToken) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pool.name, fontWeight = FontWeight.Bold)
                            pool.change24h?.let {
                                Text(fmtPct(it), color = if (it >= 0) Green else Red, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            "${fmtUsd(pool.priceUsd)} · Liq ${fmtUsd(pool.reserveUsd)} · Vol 24h ${fmtUsd(pool.volume24h)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "${pool.dex} · pool ${pool.ageDays?.let { fmtAge(it) + " old" } ?: "age unknown"} · " +
                                "${pool.buys1h} buys / ${pool.sells1h} sells (1h)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Market data by CoinGecko. Not financial advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
fun CheckScreen(initialAddress: String?, onScan: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf(initialAddress ?: "") }
    var report by remember { mutableStateOf<TokenReport?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var watched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun check(raw: String) {
        val address = extractAddress(raw)
        if (address == null) {
            error = "That doesn't look like a Solana token address."
            return
        }
        input = address
        loading = true
        error = null
        report = null
        watched = WatchStore.load(context).any { it.address == address }
        scope.launch {
            try {
                report = Api.tokenReport(address)
            } catch (e: Api.ApiException) {
                error = when (e.code) {
                    404 -> "CoinGecko has no data for this token yet. Brand-new tokens are the riskiest kind."
                    429 -> "Rate limited by the free data API. Wait a minute and retry."
                    else -> "Data request failed (HTTP ${e.code})."
                }
            } catch (e: Exception) {
                error = "Couldn't reach CoinGecko. Check your connection and retry."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(initialAddress) {
        if (!initialAddress.isNullOrBlank()) check(initialAddress)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Token address") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { check(input) }, enabled = !loading) { Text("Check token") }
                OutlinedButton(onClick = onScan) { Text("Scan QR") }
            }
            // One-tap examples so judges can verify the flow in seconds.
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { check("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v") }) {
                    Text("Try USDC")
                }
                TextButton(onClick = { check("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263") }) {
                    Text("Try BONK")
                }
            }
        }
        if (loading) item {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text("Reading CoinGecko onchain data…")
                }
            }
        }
        error?.let { item { Text(it, color = Red) } }
        report?.let { r ->
            val risk = scoreToken(r)
            item { ReportCard(r, risk) }
            item {
                if (watched) {
                    OutlinedButton(onClick = {
                        WatchStore.remove(context, r.address)
                        watched = false
                    }) { Text("Remove from watchlist") }
                } else {
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        WatchStore.upsert(
                            context,
                            WatchItem(r.address, r.symbol, r.name, r.priceUsd, risk.score)
                        )
                        WatchWorker.schedule(context)
                        watched = true
                    }) { Text("Watch + alert me on big moves") }
                }
                Text(
                    "Alerts run on your phone every ~30 min: price move ≥10% or score drop ≥15.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun ReportCard(r: TokenReport, risk: RiskResult) {
    val scoreColor = when {
        risk.score >= 75 -> Green
        risk.score >= 55 -> Color(0xFF7ED957)
        risk.score >= 35 -> Amber
        else -> Red
    }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(scoreColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${risk.score}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("${r.name} (${r.symbol})", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(risk.verdict, color = scoreColor, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${fmtUsd(r.priceUsd)} · MCap ${fmtUsd(r.marketCapUsd ?: r.fdvUsd)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            r.topPool?.let { p ->
                Text(
                    "Top pool: ${p.name} on ${p.dex} · Liq ${fmtUsd(p.reserveUsd)} · " +
                        "Vol 24h ${fmtUsd(p.volume24h)} · ${p.change24h?.let { fmtPct(it) + " 24h" } ?: ""}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(4.dp))
            risk.reasons.forEach { (good, text) ->
                Row {
                    Text(if (good) "✓ " else "⚠ ", color = if (good) Green else Amber)
                    Text(text, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                "Score is explainable: every line above maps to a CoinGecko/GeckoTerminal field. " +
                    "Data by CoinGecko. Not financial advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WatchScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(WatchStore.load(context)) }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Watchlist", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                "PocketCheck re-scores these on your phone and notifies you on big moves.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (items.isEmpty()) item {
            Text("Nothing watched yet. Check a token and tap “Watch”.")
        }
        items(items) { item ->
            Card(
                Modifier.fillMaxWidth().clickable { onOpen(item.address) },
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${item.name} (${item.symbol})", fontWeight = FontWeight.Bold)
                        Text(
                            "Last ${fmtUsd(item.lastPrice)} · Score ${item.lastScore ?: "—"}/100 · alert ±${item.alertPct.toInt()}%",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(onClick = {
                        items = WatchStore.remove(context, item.address)
                    }) { Text("Remove") }
                }
            }
        }
    }
}

@Composable
fun WalletScreen(
    state: WalletUiState,
    onConnect: () -> Unit,
    onSign: (String) -> Unit,
    onDisconnect: () -> Unit,
) {
    var balance by remember { mutableStateOf<Double?>(null) }
    var solPrice by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(state.address) {
        val addr = state.address
        if (addr != null) {
            balance = Api.solBalance(addr)
            solPrice = Api.solPriceUsd()
        }
    }
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Your Seeker wallet", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Connect through Seeker Connect / Mobile Wallet Adapter, then sign a " +
                "PocketCheck message to prove the wallet is yours. No transaction, no fees.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.address == null) {
            SeekerConnectButton(onClick = onConnect, enabled = !state.isLoading)
        } else {
            Text("Connected: ${state.address.take(4)}…${state.address.takeLast(4)}")
            balance?.let { b ->
                Text(
                    "Devnet balance: ${"%.4f".format(b)} SOL" +
                        (solPrice?.let { " ≈ ${fmtUsd(b * it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = { onSign("PocketCheck: I checked before I bought. ${System.currentTimeMillis()}") },
                enabled = !state.isLoading
            ) { Text("Sign PocketCheck message") }
            OutlinedButton(onClick = onDisconnect, enabled = !state.isLoading) {
                Text("Disconnect")
            }
        }
        if (state.isLoading) CircularProgressIndicator()
        state.message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
        Text(
            "Wallet flow by Solana Mobile Seeker Connect. Prices by CoinGecko.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
