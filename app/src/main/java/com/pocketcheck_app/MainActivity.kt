package com.pocketcheck_app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketcheck_app.ui.theme.MintBorder
import com.pocketcheck_app.ui.theme.MintHeroEnd
import com.pocketcheck_app.ui.theme.MintHeroStart
import com.pocketcheck_app.ui.theme.MintNegative
import com.pocketcheck_app.ui.theme.MintPositive
import com.pocketcheck_app.ui.theme.MintPrimary
import com.pocketcheck_app.ui.theme.MintPrimaryContainer
import com.pocketcheck_app.ui.theme.MintSecondary
import com.pocketcheck_app.ui.theme.MintSurface
import com.pocketcheck_app.ui.theme.MintSurfaceHigh
import com.pocketcheck_app.ui.theme.MintTextMuted
import com.pocketcheck_app.ui.theme.MintTextPrimary
import com.pocketcheck_app.ui.theme.MintTextSecondary
import com.pocketcheck_app.ui.theme.MintWarning
import com.pocketcheck_app.ui.theme.MintWarningContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.pocketcheck_app.ui.theme.PocketcheckAppTheme
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try { WatchWorker.schedule(this) } catch (e: Exception) { /* alerts optional; never block startup */ }
        setContent {
            PocketcheckAppTheme {
                val viewModel: MainViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PocketCheckApp(
                        initialCheckAddress = intent?.getStringExtra("token_address"),
                        wallet = state,
                        onConnect = { viewModel.connect(this) },
                        onSign = { msg -> viewModel.signMessage(this, msg) },
                        onDisconnect = { viewModel.disconnect() },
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
    initialCheckAddress: String? = null,
    wallet: WalletUiState,
    onConnect: () -> Unit,
    onSign: (String) -> Unit,
    onDisconnect: () -> Unit,
) {
    var tab by remember { mutableStateOf(if (initialCheckAddress.isNullOrBlank()) Tab.HOME else Tab.CHECK) }
    var checkAddress by remember { mutableStateOf(initialCheckAddress) }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MintSurface, tonalElevation = 0.dp) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MintPrimary,
                    selectedTextColor = MintPrimary,
                    indicatorColor = MintPrimaryContainer,
                    unselectedIconColor = MintTextMuted,
                    unselectedTextColor = MintTextMuted,
                )
                NavigationBarItem(
                    selected = tab == Tab.HOME, onClick = { tab = Tab.HOME }, colors = itemColors,
                    icon = { Icon(painterResource(R.drawable.ic_trending), contentDescription = "Trending") },
                    label = { Text("Trending") },
                )
                NavigationBarItem(
                    selected = tab == Tab.CHECK, onClick = { tab = Tab.CHECK }, colors = itemColors,
                    icon = { Icon(painterResource(R.drawable.ic_search), contentDescription = "Check") },
                    label = { Text("Check") },
                )
                NavigationBarItem(
                    selected = tab == Tab.WATCH, onClick = { tab = Tab.WATCH }, colors = itemColors,
                    icon = { Icon(painterResource(R.drawable.ic_star), contentDescription = "Watch") },
                    label = { Text("Watch") },
                )
                NavigationBarItem(
                    selected = tab == Tab.WALLET, onClick = { tab = Tab.WALLET }, colors = itemColors,
                    icon = { Icon(painterResource(R.drawable.ic_wallet), contentDescription = "Wallet") },
                    label = { Text("Wallet") },
                )
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PocketHeader()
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
                        onOpen = { addr -> checkAddress = addr; tab = Tab.CHECK },
                        onCheckTab = { tab = Tab.CHECK },
                    )
                    Tab.WALLET -> WalletScreen(wallet, onConnect, onSign, onDisconnect)
                }
            }
        }
    }
}

@Composable
private fun PocketHeader() {
    Column {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(MintPrimaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_shield), contentDescription = null,
                tint = MintPrimary, modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("PocketCheck", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Scan before you buy.",
                style = MaterialTheme.typography.bodyMedium,
                color = MintTextMuted,
            )
        }
    }
    HorizontalDivider(color = MintBorder)
    }
}

private fun dexDisplayName(dex: String): String {
    val known = mapOf(
        "pumpswap" to "PumpSwap",
        "raydium" to "Raydium",
        "raydium-clmm" to "Raydium CLMM",
        "orca" to "Orca",
        "orca-whirlpool" to "Orca Whirlpool",
        "meteora" to "Meteora",
        "meteora-dlmm" to "Meteora DLMM",
    )
    known[dex.lowercase()]?.let { return it }
    if (dex.isBlank()) return "Unknown DEX"
    return dex.split('-', '_').filter { it.isNotBlank() }.joinToString(" ") { part ->
        when (part.lowercase()) {
            "clmm", "dlmm", "amm", "dex" -> part.uppercase()
            else -> part.replaceFirstChar { it.uppercase() }
        }
    }
}

@Composable
private fun PocketCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MintSurface,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth().border(1.dp, MintBorder, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) { content() }
}

internal fun fmtAgeCompact(days: Double?): String = when {
    days == null -> "age unknown"
    days < 1.0 / 24 -> "${(days * 24 * 60).toInt()}m old"
    days < 1 -> "${(days * 24).toInt()}h old"
    days < 365 -> "${days.toInt()}d old"
    else -> "${"%.1f".format(days / 365).removeSuffix(".0")}y old"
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
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(MintHeroStart, MintHeroEnd)))
                    .border(1.dp, MintBorder, RoundedCornerShape(24.dp))
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("Check any Solana token", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Scan a QR code or paste a token address to see its risk signals.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintTextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onScan,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_qr), contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Scan QR", maxLines = 1, softWrap = false, fontSize = 15.sp)
                        }
                        OutlinedButton(
                            onClick = onPaste,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFF3A4A5E)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_paste), contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Paste", maxLines = 1, softWrap = false, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Trending on Solana", style = MaterialTheme.typography.titleMedium)
                solPrice?.let {
                    Surface(
                        shape = CircleShape,
                        color = MintPrimaryContainer,
                        border = BorderStroke(1.dp, MintPrimary.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            "SOL ${fmtUsd(it)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Text(
                "24h change · Tap a pool to check its token.",
                style = MaterialTheme.typography.bodyMedium,
                color = MintTextMuted,
            )
        }
        when {
            error != null -> item {
                PocketCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(error!!, color = MintNegative, style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { load() }, shape = RoundedCornerShape(14.dp)) { Text("Retry") }
                    }
                }
            }
            pools == null -> item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MintPrimary)
                        Spacer(Modifier.height(12.dp))
                        Text("Loading trending pools…", color = MintTextMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            else -> items(pools!!) { pool -> PoolCard(pool) { onPoolClick(pool.baseToken) } }
        }
        item {
            Text(
                "Market data by CoinGecko. Not financial advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MintTextMuted,
                modifier = Modifier.padding(vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun PoolCard(pool: Pool, onClick: () -> Unit) {
    PocketCard(Modifier.clickable { onClick() }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pool.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                pool.change24h?.let { ch ->
                    val c = when {
                        ch > 0.05 -> MintPositive
                        ch < -0.05 -> MintNegative
                        else -> MintTextMuted
                    }
                    Surface(shape = CircleShape, color = c.copy(alpha = 0.14f)) {
                        Text(
                            fmtPct(ch),
                            color = c,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Text(
                fmtUsd(pool.priceUsd),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MintTextSecondary,
            )
            HorizontalDivider(color = MintBorder)
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Liquidity", style = MaterialTheme.typography.bodySmall, color = MintTextMuted, maxLines = 1)
                    Text(
                        fmtUsd(pool.reserveUsd),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("24h volume", style = MaterialTheme.typography.bodySmall, color = MintTextMuted, maxLines = 1)
                    Text(
                        fmtUsd(pool.volume24h),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                    )
                }
                Column(Modifier.weight(0.75f)) {
                    Text("Pool age", style = MaterialTheme.typography.bodySmall, color = MintTextMuted, maxLines = 1)
                    Text(
                        fmtAgeCompact(pool.ageDays).removeSuffix(" old"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Text(
                "${dexDisplayName(pool.dex)} · 1h: ${pool.buys1h} buys / ${pool.sells1h} sells",
                style = MaterialTheme.typography.bodySmall,
                color = MintTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
    var inputHint by remember { mutableStateOf<String?>(null) }
    var watched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var notifDenied by remember { mutableStateOf(false) }
    var checkSeq by remember { mutableStateOf(0) }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifDenied = !granted }

    fun check(raw: String) {
        if (raw.isBlank()) {
            inputHint = "Paste a token address first, or tap Scan QR."
            return
        }
        inputHint = null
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
        val seq = ++checkSeq
        scope.launch {
            try {
                val result = Api.tokenReport(address)
                if (seq == checkSeq) report = result
            } catch (e: Api.ApiException) {
                if (seq != checkSeq) return@launch
                error = when (e.code) {
                    404 -> "CoinGecko has no data for this token yet. Check the address or retry later."
                    429 -> "Data service is rate limited. Wait a minute and retry."
                    else -> "Data request failed (HTTP ${e.code}). Please retry."
                }
            } catch (e: Exception) {
                if (seq == checkSeq) error = "Couldn't reach CoinGecko. Check your connection and retry."
            } finally {
                if (seq == checkSeq) loading = false
            }
        }
    }

    LaunchedEffect(initialAddress) {
        if (!initialAddress.isNullOrBlank()) check(initialAddress)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    if (it.isNotBlank()) inputHint = null
                },
                label = { Text("Solana token address") },
                trailingIcon = if (input.isNotEmpty()) {
                    {
                        IconButton(onClick = {
                            input = ""
                            inputHint = null
                        }) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = "Clear address",
                                tint = MintTextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MintSurface,
                    focusedContainerColor = MintSurface,
                    unfocusedBorderColor = MintBorder,
                    focusedBorderColor = MintPrimary,
                ),
            )
            inputHint?.let { hint ->
                Spacer(Modifier.height(6.dp))
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MintWarning)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { check(input) }, enabled = !loading,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Check token") }
                OutlinedButton(
                    onClick = onScan,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_qr), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan QR")
                }
            }
            Spacer(Modifier.height(14.dp))
            // One-tap examples so judges can verify the flow in seconds.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Try an example:", style = MaterialTheme.typography.bodyMedium, color = MintTextMuted)
                ExampleChip("USDC") { check("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v") }
                ExampleChip("BONK") { check("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263") }
            }
        }
        if (loading) item {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MintPrimary)
                    Spacer(Modifier.height(12.dp))
                    Text("Reading CoinGecko onchain data…", color = MintTextMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        error?.let {
            item {
                PocketCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Text(it, color = MintNegative, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                }
            }
        }
        if (!loading && report == null && error == null) item { CheckGuide() }
        report?.let { r ->
            val risk = scoreToken(r)
            item { ReportCard(r, risk) }
            item {
                if (watched) {
                    OutlinedButton(
                        onClick = {
                            WatchStore.remove(context, r.address)
                            watched = false
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("Remove from watchlist") }
                } else {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            WatchStore.upsert(
                                context,
                                WatchItem(r.address, r.symbol, r.name, r.priceUsd, risk.score)
                            )
                            WatchWorker.schedule(context)
                            watched = true
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_bell), contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Watch this token")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (notifDenied) {
                    Text(
                        "Notifications are off, so alerts will not arrive. You can enable them in system settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintWarning,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    "Checked about every 30 min. Alerts for ≥10% price moves or a ≥15-point score drop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MintTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ExampleChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MintPrimaryContainer,
        modifier = Modifier.clickable { onClick() },
    ) {
        Text(
            label,
            color = MintPrimary,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun CheckGuide() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(80.dp).clip(CircleShape).background(MintPrimaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_shield), contentDescription = null, tint = MintPrimary, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("Check a token", style = MaterialTheme.typography.titleMedium, fontSize = 20.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "Understand the risks before you buy.",
            style = MaterialTheme.typography.bodyMedium,
            color = MintTextMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                "Liquidity & trading activity",
                "Holder concentration",
                "Mint & freeze authorities",
            ).forEach { line ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = MintPositive, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = MintTextSecondary)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Market data by CoinGecko.", style = MaterialTheme.typography.bodySmall, color = MintTextMuted)
    }
}

@Composable
private fun ScoreRing(score: Int, color: Color) {
    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2
            drawArc(
                color = MintBorder,
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f, sweepAngle = 360f * (score.coerceIn(0, 100) / 100f), useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
            Text("/100", style = MaterialTheme.typography.bodySmall, color = MintTextMuted)
        }
    }
}


@Composable
private fun EvidenceSection(
    title: String,
    items: List<RiskEvidence>,
    iconRes: Int,
    color: Color,
    containerColor: Color = MintSurface,
) {
    PocketCard(containerColor = containerColor) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(iconRes), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = color)
                Spacer(Modifier.width(8.dp))
                Text("${items.size}", style = MaterialTheme.typography.bodyMedium, color = MintTextMuted)
            }
            items.forEach { item ->
                Row {
                    Icon(
                        painterResource(iconRes),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                item.value,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = color,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                        Text(item.explanation, style = MaterialTheme.typography.bodySmall, color = MintTextSecondary)
                        Text(item.source, style = MaterialTheme.typography.labelSmall, color = MintTextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportCard(r: TokenReport, risk: RiskResult) {
    val scoreColor = when {
        risk.score >= 75 -> MintPositive
        risk.score >= 55 -> MintWarning
        risk.score >= 35 -> Color(0xFFFF9E57)
        else -> MintNegative
    }
    val warnings = risk.evidence.filter { it.status == EvidenceStatus.RISK }
    val positives = risk.evidence.filter { it.status == EvidenceStatus.NORMAL }
    val unknowns = risk.evidence.filter { it.status == EvidenceStatus.UNKNOWN }
    val checkedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(r.checkedAtEpochMs))
    val verdictShort = risk.verdict.substringBefore(" —")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PocketCard {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        r.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(shape = CircleShape, color = MintSurfaceHigh) {
                        Text(
                            r.symbol,
                            style = MaterialTheme.typography.labelMedium,
                            color = MintTextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Text(
                    marketScopeLine(r.priceUsd, r.marketCapUsd, r.fdvUsd),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MintTextSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScoreRing(risk.score, scoreColor)
                    Spacer(Modifier.width(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(verdictShort, color = scoreColor, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (warnings.isEmpty()) "No risk signals" else "${warnings.size} risk signal${if (warnings.size == 1) "" else "s"} to review",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (warnings.isEmpty()) MintPositive else MintWarning,
                        )
                        Text(
                            "PocketCheck score · Higher is better",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintTextMuted,
                        )
                        if (unknowns.isNotEmpty()) {
                            Text(
                                "${unknowns.size} check${if (unknowns.size == 1) "" else "s"} unknown",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextMuted,
                            )
                        }
                    }
                }
            }
        }
        Text(
            "Evidence checked $checkedTime · CoinGecko Onchain API",
            style = MaterialTheme.typography.bodySmall,
            color = MintTextMuted,
        )
        if (warnings.isNotEmpty()) {
            EvidenceSection(
                title = "Risk evidence",
                items = warnings,
                iconRes = R.drawable.ic_warning,
                color = MintWarning,
                containerColor = MintWarningContainer,
            )
        }
        if (positives.isNotEmpty()) {
            EvidenceSection(
                title = "Checks passed",
                items = positives,
                iconRes = R.drawable.ic_check,
                color = MintPositive,
            )
        }
        if (unknowns.isNotEmpty()) {
            EvidenceSection(
                title = "Unknown checks",
                items = unknowns,
                iconRes = R.drawable.ic_unknown,
                color = MintTextMuted,
            )
        }
        r.topPool?.let { p ->
            PocketCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Market details", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Selected pool: ${p.name} · ${dexDisplayName(p.dex)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintTextSecondary,
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("Liquidity", style = MaterialTheme.typography.bodySmall, color = MintTextMuted, maxLines = 1)
                            Text(fmtUsd(p.reserveUsd), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Medium)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("24h volume", style = MaterialTheme.typography.bodySmall, color = MintTextMuted, maxLines = 1)
                            Text(fmtUsd(p.volume24h), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Medium)
                        }
                        Column {
                            Text("24h change", style = MaterialTheme.typography.bodySmall, color = MintTextMuted)
                            Text(
                                p.change24h?.let { fmtPct(it) } ?: "—",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = when {
                                    p.change24h == null -> MintTextSecondary
                                    p.change24h > 0.05 -> MintPositive
                                    p.change24h < -0.05 -> MintNegative
                                    else -> MintTextMuted
                                },
                            )
                        }
                    }
                }
            }
        }
        Text(
            "Evidence uses CoinGecko Onchain API data checked at $checkedTime. " +
                "Unknown means data was unavailable, not that a check passed. Not financial advice.",
            style = MaterialTheme.typography.bodySmall,
            color = MintTextMuted,
        )
    }
}

@Composable
fun WatchScreen(onOpen: (String) -> Unit, onCheckTab: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(WatchStore.load(context)) }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Watchlist", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Monitor tokens and get alerts on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MintTextMuted,
            )
        }
        if (items.isEmpty()) item {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(80.dp).clip(CircleShape).background(MintPrimaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_bell), contentDescription = null, tint = MintPrimary, modifier = Modifier.size(36.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text("No tokens watched yet", style = MaterialTheme.typography.titleMedium, fontSize = 20.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Add a token to get alerts about price swings and score changes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp),
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onCheckTab,
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Check a token") }
                Spacer(Modifier.height(24.dp))
                PocketCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.ic_bell),
                                contentDescription = null,
                                tint = MintPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("How alerts work", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "PocketCheck checks watched tokens about every 30 minutes on this device. " +
                                "You get an alert for a price move of 10% or more, or a score drop of 15 points or more. " +
                                "No account is needed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MintTextSecondary,
                        )
                    }
                }
            }
        }
        items(items) { item ->
            PocketCard(Modifier.clickable { onOpen(item.address) }) {
                Row(
                    Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${item.name} (${item.symbol})",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Last ${fmtUsd(item.lastPrice)} · Score ${item.lastScore ?: "—"}/100 · alert ±${item.alertPct.toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintTextMuted,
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
        Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 16.dp),
    ) {
        Text("Wallet", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Connect your Seeker wallet and sign a message.",
            style = MaterialTheme.typography.bodyMedium,
            color = MintTextMuted,
        )
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Box(
            Modifier.size(80.dp).clip(CircleShape).background(MintSurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_wallet), contentDescription = null, tint = MintSecondary, modifier = Modifier.size(36.dp))
        }
        Text(
            if (state.address == null) "Connect your Seeker wallet" else "Your Seeker wallet",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            "Sign a message; PocketCheck shows the signature your wallet returns.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MintTextMuted,
        )
        if (state.address == null) {
            SeekerConnectButton(onClick = onConnect, enabled = !state.isLoading)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = MintPositive, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Message signing only. No transaction fees.", style = MaterialTheme.typography.bodyMedium, color = MintTextSecondary)
            }
        } else {
            PocketCard {
                Column(
                    Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Connected: ${state.address.take(4)}…${state.address.takeLast(4)}", style = MaterialTheme.typography.titleSmall)
                    balance?.let { b ->
                        Text(
                            "Devnet (test network) balance: ${"%.4f".format(b)} SOL (test tokens, no market value)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MintTextSecondary,
                        )
                    }
                }
            }
            Button(
                onClick = { onSign("PocketCheck: I checked before I bought. ${System.currentTimeMillis()}") },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Sign PocketCheck message") }
            OutlinedButton(
                onClick = onDisconnect, enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Disconnect") }
        }
        if (state.isLoading) CircularProgressIndicator(color = MintPrimary)
        state.message?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MintTextSecondary)
        }
        Text(
            "Powered by Seeker Connect.\nMarket data by CoinGecko.\nPocketCheck v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MintTextMuted,
            textAlign = TextAlign.Center,
        )
        }
    }
}
