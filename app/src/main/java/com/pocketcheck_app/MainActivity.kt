package com.pocketcheck_app

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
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
import com.pocketcheck_app.ui.theme.AccentViolet
import com.pocketcheck_app.ui.theme.CheckIconColor
import com.pocketcheck_app.ui.theme.WatchIconColor
import com.pocketcheck_app.ui.theme.WalletIconColor
import com.pocketcheck_app.ui.theme.SecondaryBorder
import com.pocketcheck_app.ui.theme.FocusBorder
import com.pocketcheck_app.ui.theme.MintBackground
import com.pocketcheck_app.ui.theme.MintNegative
import com.pocketcheck_app.ui.theme.MintPositive
import com.pocketcheck_app.ui.theme.MintPrimary
import com.pocketcheck_app.ui.theme.MintOnPrimary
import com.pocketcheck_app.ui.theme.MintSecondary
import com.pocketcheck_app.ui.theme.MintPrimaryContainer
import com.pocketcheck_app.ui.theme.MintSurface
import com.pocketcheck_app.ui.theme.MintSurfaceDim
import com.pocketcheck_app.ui.theme.MintHeroStart
import com.pocketcheck_app.ui.theme.MintHeroMid
import com.pocketcheck_app.ui.theme.MintHeroEnd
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {
    // (token address, pool address) + event sequence. Notification taps carry
    // the monitored pool so the report opens the same pool (F18).
    private val sharedAddress = mutableStateOf<Pair<Pair<String?, String?>, Int>>((null to null) to 0)

    private fun addressFromIntent(intent: Intent?): Pair<String?, String?> {
        if (intent == null) return null to null
        val pool = intent.getStringExtra("pool_address")?.let { extractAddress(it) }
        intent.getStringExtra("token_address")?.let { extractAddress(it)?.let { a -> return a to pool } }
        intent.getStringExtra(Intent.EXTRA_TEXT)?.let { extractAddress(it)?.let { a -> return a to null } }
        intent.dataString?.let { extractAddress(it)?.let { a -> return a to null } }
        return null to null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedAddress.value = addressFromIntent(intent) to (sharedAddress.value.second + 1)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        sharedAddress.value = addressFromIntent(intent) to 1
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try { WatchWorker.schedule(this) } catch (e: Exception) { /* alerts optional; never block startup */ }
        setContent {
            PocketcheckAppTheme {
                val viewModel: MainViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PocketCheckApp(
                        initialCheckAddress = sharedAddress.value.first.first,
                        initialCheckPoolAddress = sharedAddress.value.first.second,
                        checkEventSeq = sharedAddress.value.second,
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
    initialCheckPoolAddress: String? = null,
    checkEventSeq: Int = 0,
    wallet: WalletUiState,
    onConnect: () -> Unit,
    onSign: (String) -> Unit,
    onDisconnect: () -> Unit,
) {
    var tab by remember { mutableStateOf(if (initialCheckAddress.isNullOrBlank()) Tab.HOME else Tab.CHECK) }
    var checkAddress by remember { mutableStateOf(initialCheckAddress) }
    var checkPoolAddress by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    LaunchedEffect(initialCheckAddress, initialCheckPoolAddress, checkEventSeq) {
        if (!initialCheckAddress.isNullOrBlank()) {
            checkAddress = initialCheckAddress
            checkPoolAddress = initialCheckPoolAddress
            tab = Tab.CHECK
        }
    }

    Box(Modifier.fillMaxSize().background(MintBackground)) {
        // Single faint brand glow at the top (8%, heavily feathered);
        // no hard-edged color blobs anywhere.
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AccentViolet.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width / 2f, 0f),
                    radius = size.width * 0.9f,
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width / 2f, 0f),
            )
        }
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            Column {
            HorizontalDivider(color = MintBorder)
            NavigationBar(containerColor = MintBackground, tonalElevation = 0.dp) {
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
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PocketHeader()
            Box(Modifier.weight(1f)) {
                // CheckScreen stays composed under other tabs and under the
                // scanner overlay, so its input/report survive tab switches
                // and scan-close (v1.1.18: closing the scanner used to
                // re-check the stale home-tapped token over the last result).
                CheckScreen(
                    initialAddress = checkAddress,
                    initialPoolAddress = checkPoolAddress,
                    checkEventSeq = checkEventSeq,
                    onScan = { scanning = true },
                )
                if (tab != Tab.CHECK) {
                    Box(Modifier.fillMaxSize().background(MintBackground)) {
                        when (tab) {
                            Tab.HOME -> HomeScreen(
                                onPoolClick = { addr, poolAddr ->
                                    checkAddress = addr; checkPoolAddress = poolAddr; tab = Tab.CHECK
                                },
                                onScan = { scanning = true },
                                onPaste = { tab = Tab.CHECK },
                            )
                            Tab.WATCH -> WatchScreen(
                                onOpen = { addr, pool -> checkAddress = addr; checkPoolAddress = pool; tab = Tab.CHECK },
                                onCheckTab = { tab = Tab.CHECK },
                            )
                            Tab.WALLET -> WalletScreen(wallet, onConnect, onSign, onDisconnect) { addr ->
                                checkAddress = addr; checkPoolAddress = null; tab = Tab.CHECK
                            }
                            Tab.CHECK -> Unit
                        }
                    }
                }
            }
        }
    }
    if (scanning) {
        Box(Modifier.fillMaxSize().background(MintBackground)) {
            QrScanner(
                onFound = { addr ->
                    scanning = false
                    checkAddress = addr
                    checkPoolAddress = null
                    tab = Tab.CHECK
                },
                onClose = { scanning = false }
            )
        }
    }
    }
}

@Composable
private fun PocketHeader() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Same indigo-to-cyan shield mark as the launcher icon, no circle
        // badge behind it (one brand mark everywhere).
        Icon(
            painterResource(R.drawable.ic_shield_gradient), contentDescription = "PocketCheck logo",
            tint = Color.Unspecified, modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text("PocketCheck", style = MaterialTheme.typography.titleMedium)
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
    // v1.1.20: optional faint gradient lifts the core verdict card above
    // dimmer secondary cards; hierarchy by lightness, not border weight.
    gradient: Brush? = null,
    borderAlpha: Float = 0.14f,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth()
            .then(if (gradient != null) Modifier.background(gradient, RoundedCornerShape(16.dp)) else Modifier)
            .border(1.dp, MintPrimary.copy(alpha = borderAlpha), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (gradient != null) Color.Transparent else containerColor,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) { content() }
}

internal fun fmtAgeCompact(days: Double?): String = when {
    days == null || !days.isFinite() || days < 0 -> "age unknown"
    days < 1.0 / 24 -> "${(days * 24 * 60).toInt()}m old"
    days < 1 -> "${(days * 24).toInt()}h old"
    days < 365 -> "${days.toInt()}d old"
    else -> "${"%.1f".format(days / 365).removeSuffix(".0")}y old"
}

@Composable
fun HomeScreen(onPoolClick: (String, String?) -> Unit, onScan: () -> Unit, onPaste: () -> Unit) {
    var pools by remember { mutableStateOf<List<Pool>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var solPrice by remember { mutableStateOf<Double?>(null) }
    var riskScores by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    fun load() {
        error = null
        scope.launch {
            try {
                launch { solPrice = Api.solPriceUsd() } // secondary; never blocks trending
                val loaded = Api.trendingPools()
                pools = loaded
                // Score badges load after the list, never blocking it, at most
                // 4 at a time so the data service is not hammered. Each badge
                // is scored on the exact trending pool shown, and only shown
                // when that pool is the one that was scored — otherwise the
                // badge would describe a different pool than the card.
                scope.launch {
                    val targets = loaded.take(8).distinctBy { it.address }
                    val gate = Semaphore(4)
                    coroutineScope {
                        targets.map { pool ->
                            async {
                                gate.withPermit {
                                    try {
                                        val report = Api.tokenReport(pool.baseToken, pool.address, light = true)
                                        if (report.topPool?.address == pool.address) {
                                            // Incremental, keyed by POOL address.
                                            riskScores = riskScores + (pool.address to scoreToken(report).score)
                                        }
                                    } catch (e: Exception) { }
                                }
                            }
                        }.awaitAll()
                    }
                }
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
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MintSurface)
                    .background(
                        Brush.radialGradient(
                            listOf(MintPrimary.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(0f, 0f), radius = 520f,
                        )
                    )
                    .border(1.dp, MintBorder, RoundedCornerShape(16.dp))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Check any Solana token", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Scan or paste a token. Get a plain-English risk verdict.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintTextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onScan,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_qr), contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Scan QR", maxLines = 1, softWrap = false, fontSize = 15.sp)
                        }
                        OutlinedButton(
                            onClick = onPaste,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SecondaryBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextSecondary),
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
                        color = MintSecondary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MintSecondary.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            "SOL ${fmtUsd(it)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MintSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Text(
                "Score = safety · higher is safer",
                style = MaterialTheme.typography.bodyMedium,
                color = MintTextMuted,
            )
        }
        when {
            error != null -> item {
                PocketCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(error!!, color = MintNegative, style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { load() }, shape = RoundedCornerShape(12.dp)) { Text("Retry") }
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
            else -> items(pools!!) { pool -> PoolCard(pool, riskScores[pool.address]) { onPoolClick(pool.baseToken, pool.address) } }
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
private fun PoolCard(pool: Pool, riskScore: Int? = null, onClick: () -> Unit) {
    PocketCard(Modifier.clickable { onClick() }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pool.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                riskScore?.let { sc ->
                    val c = when { sc >= 75 -> MintPositive; sc >= 55 -> MintWarning; sc >= 35 -> MintWarning; else -> MintNegative }
                    Surface(shape = CircleShape, color = c.copy(alpha = 0.14f)) {
                        Text("Score $sc", color = c, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                }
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
                fmtPriceCompact(pool.priceUsd),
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
                if (pool.buys1h != null && pool.sells1h != null)
                    "${dexDisplayName(pool.dex)} · 1h: ${pool.buys1h} buys / ${pool.sells1h} sells"
                else "${dexDisplayName(pool.dex)} · 1h trade counts unavailable",
                style = MaterialTheme.typography.bodySmall,
                color = MintTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CheckScreen(initialAddress: String?, initialPoolAddress: String? = null, checkEventSeq: Int = 0, onScan: () -> Unit) {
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
    var activeRequestAddress by remember { mutableStateOf<String?>(null) }

    // Invalidate any in-flight request AND clear loading together, so the
    // Check button can never stay disabled after clearing/editing (F16/F17).
    fun invalidateCheck() {
        checkSeq++
        loading = false
        activeRequestAddress = null
        report = null; watched = false; error = null
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifDenied = !granted }

    fun check(raw: String, preferredPoolAddress: String? = null) {
        if (raw.isBlank()) {
            inputHint = "Paste a token address first, or tap Scan QR."
            return
        }
        inputHint = null
        val address = extractAddress(raw)
        if (address == null) {
            invalidateCheck()
            error = "That doesn't look like a Solana token address."
            return
        }
        input = address
        activeRequestAddress = address
        loading = true
        error = null
        report = null
        watched = WatchStore.load(context).any { it.address == address }
        val seq = ++checkSeq
        scope.launch {
            try {
                val result = Api.tokenReport(address, preferredPoolAddress)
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

    LaunchedEffect(initialAddress, initialPoolAddress, checkEventSeq) {
        if (!initialAddress.isNullOrBlank()) check(initialAddress, initialPoolAddress)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    if (it.isNotBlank()) inputHint = null
                    // Editing away from the in-flight request or the shown
                    // report invalidates both (F17: report may still be null
                    // while a request is running).
                    val edited = extractAddress(it)
                    if ((loading && edited != activeRequestAddress) ||
                        (report != null && edited != report!!.address)) {
                        invalidateCheck()
                    }
                },
                label = { Text("Solana token address") },
                trailingIcon = if (input.isNotEmpty()) {
                    {
                        IconButton(onClick = {
                            input = ""
                            inputHint = null
                            invalidateCheck()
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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MintSurface,
                    focusedContainerColor = MintSurfaceHigh,
                    unfocusedBorderColor = MintBorder,
                    focusedBorderColor = FocusBorder,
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
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = MintOnPrimary),
                ) { Text("Check token", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                OutlinedButton(
                    onClick = onScan,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SecondaryBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextSecondary),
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
            item { ReportCard(r, risk) {

                if (watched) {
                    OutlinedButton(
                        onClick = {
                            WatchStore.remove(context, r.address)
                            watched = false
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SecondaryBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextSecondary),
                    ) { Text("Remove from watchlist", maxLines = 1, softWrap = false) }
                } else {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            WatchStore.upsert(
                                context,
                                WatchItem(r.address, r.symbol, r.name, r.priceUsd, risk.score, poolAddress = r.topPool?.address, lastUnknownCount = risk.evidence.count { it.status == EvidenceStatus.UNKNOWN })
                            )
                            WatchWorker.schedule(context)
                            watched = true
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = MintOnPrimary),
                    ) {
                        Icon(painterResource(R.drawable.ic_bell), contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Watch this token", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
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
            } }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ExampleChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MintSurfaceHigh,
        border = BorderStroke(1.dp, MintBorder),
        modifier = Modifier.clickable { onClick() },
    ) {
        Text(
            label,
            color = MintTextSecondary,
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
            Modifier.size(64.dp).clip(CircleShape).background(CheckIconColor.copy(alpha = 0.14f)).border(1.dp, CheckIconColor.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_shield_outline), contentDescription = "Check a token", tint = CheckIconColor, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Check a token", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Understand the risks before you buy.",
            style = MaterialTheme.typography.bodyMedium,
            color = MintTextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp),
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
    Box(Modifier.size(118.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 11.dp.toPx()
            val inset = stroke / 2
            drawArc(
                color = MintBorder,
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            val sweep = 360f * (score.coerceIn(0, 100) / 100f)
            // v1.1.20: faint same-color halo under a gradient arc with
            // round caps — a risk gauge, not a plain progress ring.
            if (sweep > 0f) {
                drawArc(
                    color = color.copy(alpha = 0.16f),
                    startAngle = -90f, sweepAngle = sweep, useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke * 2.1f, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = Brush.linearGradient(
                        listOf(color.copy(alpha = 0.62f), color),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, 0f),
                    ),
                    startAngle = -90f, sweepAngle = sweep, useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", fontSize = 36.sp, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp, style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"))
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
    containerColor: Color = MintSurfaceDim,
) {
    // Jupiter safety-card style: one line per check (icon + name + value).
    // Explanation expands on tap; sources merge into one footer line.
    var expanded by remember(title) { mutableStateOf<Set<Int>>(emptySet()) }
    PocketCard(containerColor = containerColor, borderAlpha = 0.08f) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(iconRes), contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = color)
                Spacer(Modifier.width(8.dp))
                Text("${items.size}", style = MaterialTheme.typography.bodyMedium, color = MintTextMuted)
            }
            Spacer(Modifier.height(4.dp))
            items.forEachIndexed { idx, item ->
                val open = idx in expanded
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .clickable { expanded = if (open) expanded - idx else expanded + idx }
                        .padding(vertical = 9.dp, horizontal = 2.dp),
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(painterResource(iconRes), contentDescription = "${item.title}: ${item.value}. Tap for explanation.", tint = color, modifier = Modifier.size(17.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            item.title,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            softWrap = true,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            item.value,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum", lineHeight = 20.sp),
                            color = color,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            modifier = Modifier.widthIn(min = 72.dp, max = 148.dp),
                        )
                        Text(if (open) "▾" else "▸", color = MintTextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.width(18.dp).padding(top = 2.dp))
                    }
                    if (open) {
                        Text(
                            item.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MintTextSecondary,
                            modifier = Modifier.padding(start = 27.dp, top = 4.dp, end = 8.dp),
                        )
                    }
                }
            }
            val sources = items.map { it.source }.distinct()
            if (sources.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Sources: " + sources.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MintTextMuted,
                )
            }
        }
    }
}

@Composable
fun ReportCard(r: TokenReport, risk: RiskResult, watchAction: @Composable () -> Unit = {}) {
    val scoreColor = when {
        risk.score >= 75 -> MintPositive
        risk.score >= 55 -> MintWarning
        risk.score >= 35 -> MintWarning
        else -> MintNegative
    }
    val warnings = risk.evidence.filter { it.status == EvidenceStatus.RISK }
    val positives = risk.evidence.filter { it.status == EvidenceStatus.NORMAL }
    val unknowns = risk.evidence.filter { it.status == EvidenceStatus.UNKNOWN }
    val checkedTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(r.checkedAtEpochMs))
    val verdictShort = risk.verdict.substringBefore(" —")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PocketCard(
            gradient = Brush.linearGradient(listOf(MintHeroStart, MintHeroMid, MintHeroEnd)),
            borderAlpha = 0.22f,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                    "Mint ${shortAddress(r.address)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MintTextMuted,
                    maxLines = 1,
                )
                Text(
                    marketScopeLine(r.priceUsd, r.marketCapUsd, r.fdvUsd),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MintTextSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScoreRing(risk.score, scoreColor)
                    Spacer(Modifier.width(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(verdictShort, color = scoreColor, style = MaterialTheme.typography.titleMedium)
                        Text(
                            risk.verdict.substringAfter(" — ", ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MintTextPrimary,
                        )
                        Text(
                            "${risk.checksAvailable}/${risk.checksTotal} checks" +
                                (if (warnings.isNotEmpty()) " · ${warnings.size} risk signal${if (warnings.size == 1) "" else "s"}" else "") +
                                (if (unknowns.isNotEmpty()) " · ${unknowns.size} unknown" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MintTextMuted,
                        )
                    }
                }
                // One-sentence plain-English takeaway (v1.1.20).
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("IN PLAIN ENGLISH", style = MaterialTheme.typography.labelSmall, color = MintTextMuted)
                    Text(
                        plainEnglishSummary(r, risk),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintTextPrimary,
                    )
                }
            }
        }
        recognizedStablecoin(r.address)?.let { issuer ->
            // Issuer mechanism is shown apart from the score so a yellow
            // verdict on USDC/USDT is not read as "issuer is risky" (v1.1.19).
            PocketCard(containerColor = MintSecondary.copy(alpha = 0.10f)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Recognized issuer stablecoin · $issuer", style = MaterialTheme.typography.titleSmall, color = MintSecondary)
                    Text(
                        "Issuer mint/freeze controls are by design and are not counted as memecoin risk. " +
                            "The score above still reflects holder concentration and any unknown checks — that is why it may not be green.",
                        style = MaterialTheme.typography.bodySmall, color = MintTextSecondary,
                    )
                }
            }
        }
        if (r.requestedPoolUnavailable) {
            PocketCard(containerColor = MintWarningContainer) {
                Text(
                    "The pool you tapped was not in the latest pool list, so this report uses another pool. Scores may differ from the home badge.",
                    style = MaterialTheme.typography.bodySmall, color = MintWarning,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        // Visible Watch entry right under the verdict, not buried below
        // evidence/chart/market details (v1.1.18).
        watchAction()
        Text(
            "Checked $checkedTime · CoinGecko pool data · figures refresh on each check",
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
        SparklineCard(r)
        ShareResultButton(r, risk)
        r.topPool?.let { p ->
            PocketCard(containerColor = MintSurfaceDim, borderAlpha = 0.08f) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Market details", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Selected pool: ${p.name} · ${dexDisplayName(p.dex)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintTextSecondary,
                    )
                    Text(
                        if (r.poolIsQuote) "1h buys/sells and 24h change belong to the other token in this pool, so they are not shown."
                        else if (p.buys1h != null && p.sells1h != null) "1h: ${p.buys1h} buys / ${p.sells1h} sells in this pool."
                        else "1h trade counts unavailable for this pool.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintTextMuted,
                    )
                    val creditedLiq = effectiveLiquidityUsd(p.reserveUsd, p.volume24h, r.poolLiquidityDiscounted)
                    if (creditedLiq != null && p.reserveUsd != null && creditedLiq < p.reserveUsd - 0.5) {
                        Text(
                            "Scoring liquidity ${fmtUsd(creditedLiq)} (reported ${fmtUsd(p.reserveUsd)}, discounted vs volume).",
                            style = MaterialTheme.typography.bodySmall, color = MintTextMuted,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Liquidity", style = MaterialTheme.typography.labelSmall, color = MintTextMuted)
                            Text(fmtUsd(p.reserveUsd), fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("24h volume", style = MaterialTheme.typography.labelSmall, color = MintTextMuted)
                            Text(fmtUsd(p.volume24h), fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("24h change", style = MaterialTheme.typography.labelSmall, color = MintTextMuted)
                            Text(
                                if (r.poolIsQuote) "—" else p.change24h?.let { fmtPct(it) } ?: "—",
                                fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = when {
                                    r.poolIsQuote || p.change24h == null -> MintTextSecondary
                                    p.change24h > 0.05 -> MintPositive
                                    p.change24h < -0.05 -> MintNegative
                                    else -> MintTextMuted
                                },
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Pool age", style = MaterialTheme.typography.labelSmall, color = MintTextMuted)
                            Text(fmtAgeCompact(p.ageDays).removeSuffix(" old"), fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                        }
                    }
                }
            }
        }
        Text(
            "Unknown = data unavailable, not a pass. Not financial advice.",
            style = MaterialTheme.typography.bodySmall,
            color = MintTextMuted,
        )
    }
}


@Composable
private fun SparklineCard(r: TokenReport) {
    var closes by remember(r.address, r.topPool?.address, r.poolIsQuote) {
        mutableStateOf<List<Double>>(emptyList())
    }
    LaunchedEffect(r.address, r.topPool?.address, r.poolIsQuote) {
        // Quote-side pool: OHLCV closes are the OTHER token's price; do not
        // even fetch them for this token's chart.
        closes = if (r.poolIsQuote) emptyList()
        else r.topPool?.address?.let { Api.poolOhlcvCloses(it) } ?: emptyList()
    }
    // Quote-side pool: never draw the other token's price; say so plainly.
    if (r.poolIsQuote) {
        PocketCard(containerColor = MintSurfaceDim, borderAlpha = 0.08f) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Price, last 24h", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Chart unavailable: the selected pool quotes this token, so its price history belongs to the other token.",
                    style = MaterialTheme.typography.bodySmall, color = MintTextMuted,
                )
            }
        }
        return
    }
    if (!shouldShowSparkline(r.poolIsQuote, closes.size)) return // honest hide when OHLCV unavailable
    PocketCard(containerColor = MintSurfaceDim, borderAlpha = 0.08f) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Price · 24h", style = MaterialTheme.typography.titleSmall)
                // Same pool 24h change as evidence/market details; the
                // closes-derived move can differ by window (v1.1.18).
                val pct = r.topPool?.change24h ?: if (closes.first() != 0.0) (closes.last() / closes.first() - 1) * 100 else 0.0
                Text(fmtPct(pct), color = if (pct >= 0) MintPositive else MintNegative,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold)
            }
            val up = closes.last() >= closes.first()
            val line = if (up) MintPositive else MintNegative
            Canvas(Modifier.fillMaxWidth().height(72.dp)) {
                val min = closes.min(); val max = closes.max()
                val span0 = if (max > min) max - min else 1.0
                val step0 = size.width / (closes.size - 1)
                val path = androidx.compose.ui.graphics.Path()
                closes.forEachIndexed { i, v ->
                    val x = i * step0
                    val y = size.height - ((v - min) / span0).toFloat() * (size.height - 8f) - 4f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.lineTo(size.width, size.height); path.lineTo(0f, size.height); path.close()
                drawPath(path, Brush.verticalGradient(listOf(line.copy(alpha = 0.16f), line.copy(alpha = 0.02f))))
                val span = if (max > min) max - min else 1.0
                val stepX = size.width / (closes.size - 1)
                var prev: Offset? = null
                closes.forEachIndexed { i, v ->
                    val pt = Offset(i * stepX, size.height - ((v - min) / span).toFloat() * (size.height - 8f) - 4f)
                    prev?.let { drawLine(line, it, pt, strokeWidth = 3f, cap = StrokeCap.Round) }
                    prev = pt
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("24h ago", style = MaterialTheme.typography.labelSmall, color = MintTextMuted, maxLines = 1)
                Text("Now", style = MaterialTheme.typography.labelSmall, color = MintTextMuted, maxLines = 1)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Low" to closes.min(), "High" to closes.max()).forEach { (label, v) ->
                    Surface(shape = RoundedCornerShape(8.dp), color = MintSurfaceHigh, modifier = Modifier.weight(1f)) {
                        Text(
                            "$label ${fmtUsd(v)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MintTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (label == "Low") TextAlign.Start else TextAlign.End,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Text("Hourly closes · CoinGecko pool data · % is the pool 24h change, same as evidence above", style = MaterialTheme.typography.labelSmall, color = MintTextMuted)
        }
    }
}

@Composable
private fun ShareResultButton(r: TokenReport, risk: RiskResult) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val text = "PocketCheck: ${r.name} (${r.symbol}) scored ${risk.score}/100 — ${risk.verdict}\n${r.address}\nChecked with CoinGecko data. Not financial advice."
            try {
                // v1.1.20: compact vertical share card (1080x1350) with
                // score badge + ring + plain-English verdict + CoinGecko
                // credit, readable when posted to X / group chats.
                val bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bmp)
                val scoreRgb = when {
                    risk.score >= 75 -> android.graphics.Color.rgb(61, 214, 140)
                    risk.score >= 35 -> android.graphics.Color.rgb(242, 181, 68)
                    else -> android.graphics.Color.rgb(242, 85, 90)
                }
                run {
                    val shader = android.graphics.LinearGradient(
                        0f, 0f, 1080f, 1350f,
                        intArrayOf(
                            android.graphics.Color.rgb(30, 36, 56),
                            android.graphics.Color.rgb(17, 20, 31),
                        ),
                        null, android.graphics.Shader.TileMode.CLAMP,
                    )
                    canvas.drawRect(0f, 0f, 1080f, 1350f, Paint().apply { this.shader = shader })
                }
                fun wrap(text: String, paint: Paint, maxWidth: Float, startY: Float, lineHeight: Float, maxY: Float): Float {
                    var line = ""; var y = startY
                    for (w in text.split(" ")) {
                        if (paint.measureText("$line $w") > maxWidth && line.isNotEmpty()) {
                            if (y > maxY) return y
                            canvas.drawText(line, 72f, y, paint); y += lineHeight; line = w
                        } else line = if (line.isEmpty()) w else "$line $w"
                    }
                    if (line.isNotEmpty() && y <= maxY) { canvas.drawText(line, 72f, y, paint); y += lineHeight }
                    return y
                }
                val paint = Paint().apply { isAntiAlias = true; color = android.graphics.Color.rgb(237, 238, 243) }
                paint.textSize = 58f
                canvas.drawText("PocketCheck", 72f, 118f, paint)
                // Score badge pill, top right.
                val badge = "Score ${risk.score}/100"
                paint.textSize = 40f
                val badgeW = paint.measureText(badge) + 56f
                val badgePaint = Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(38, android.graphics.Color.red(scoreRgb), android.graphics.Color.green(scoreRgb), android.graphics.Color.blue(scoreRgb))
                }
                canvas.drawRoundRect(1080f - 72f - badgeW, 62f, 1080f - 72f, 132f, 35f, 35f, badgePaint)
                paint.color = scoreRgb
                canvas.drawText(badge, 1080f - 72f - badgeW + 28f, 110f, paint)
                paint.color = android.graphics.Color.rgb(237, 238, 243); paint.textSize = 64f
                var titleLine = "${r.name} (${r.symbol})"
                while (paint.measureText(titleLine) > 936f && titleLine.length > 4) {
                    titleLine = titleLine.dropLast(2).trimEnd() + "…"
                }
                canvas.drawText(titleLine, 72f, 238f, paint)
                paint.textSize = 36f; paint.color = android.graphics.Color.rgb(163, 168, 184)
                canvas.drawText(
                    "Mint ${shortAddress(r.address)}" +
                        (r.topPool?.address?.let { " · Pool ${shortAddress(it)}" } ?: ""),
                    72f, 298f, paint,
                )
                // Score ring with halo, centered.
                val cx = 540f; val cy = 580f; val radius = 185f
                val track = Paint().apply {
                    isAntiAlias = true; style = Paint.Style.STROKE; strokeWidth = 34f
                    strokeCap = Paint.Cap.ROUND; color = android.graphics.Color.rgb(35, 40, 56)
                }
                canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, -90f, 360f, false, track)
                val sweep = 360f * (risk.score.coerceIn(0, 100) / 100f)
                if (sweep > 0f) {
                    val halo = Paint(track).apply {
                        strokeWidth = 72f
                        color = android.graphics.Color.argb(41, android.graphics.Color.red(scoreRgb), android.graphics.Color.green(scoreRgb), android.graphics.Color.blue(scoreRgb))
                    }
                    canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, -90f, sweep, false, halo)
                    val arc = Paint(track).apply { color = scoreRgb }
                    canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, -90f, sweep, false, arc)
                }
                paint.textAlign = Paint.Align.CENTER
                paint.color = android.graphics.Color.rgb(237, 238, 243); paint.textSize = 128f
                canvas.drawText("${risk.score}", cx, cy + 28f, paint)
                paint.textSize = 40f; paint.color = android.graphics.Color.rgb(107, 113, 131)
                canvas.drawText("/100", cx, cy + 86f, paint)
                paint.textAlign = Paint.Align.LEFT
                // Verdict band + plain-English summary + full reason.
                paint.color = scoreRgb; paint.textSize = 58f
                var y = wrap(risk.verdict.substringBefore(" —"), paint, 936f, 900f, 68f, 970f)
                paint.color = android.graphics.Color.rgb(237, 238, 243); paint.textSize = 44f
                y = wrap(plainEnglishSummary(r, risk), paint, 936f, y + 14f, 56f, 1130f)
                paint.color = android.graphics.Color.rgb(163, 168, 184); paint.textSize = 36f
                val unknownN = risk.evidence.count { it.status == EvidenceStatus.UNKNOWN }
                y = wrap(
                    "${risk.checksAvailable}/${risk.checksTotal} checks · $unknownN unknown · " +
                        risk.verdict.substringAfter(" — ", ""),
                    paint, 936f, y + 10f, 46f, 1240f,
                )
                paint.textSize = 30f; paint.color = android.graphics.Color.rgb(107, 113, 131)
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(r.checkedAtEpochMs))
                canvas.drawText("Data by CoinGecko · Checked $time · Not financial advice", 72f, 1300f, paint)
                val file = File(context.cacheDir, "pocketcheck-result.png")
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                val spec = shareImageSpec()
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = spec.mimeType // image/png, matches the .png file
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, text)
                    // ClipData carries the read grant through the chooser;
                    // without it receivers cannot open/thumbnail the image
                    // and show a "?" placeholder instead.
                    clipData = ClipData.newUri(context.contentResolver, "PocketCheck result", uri)
                    if (spec.grantReadPermission) addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(send, "Share PocketCheck result").apply {
                    if (spec.grantReadPermission) addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(send, "Share PocketCheck result"))
            }
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SecondaryBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextSecondary),
    ) { Text("Share this result", maxLines = 1, softWrap = false) }
}

@Composable
fun WatchScreen(onOpen: (String, String?) -> Unit, onCheckTab: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(WatchStore.load(context)) }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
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
                    Modifier.size(64.dp).clip(CircleShape).background(WatchIconColor.copy(alpha = 0.14f)).border(1.dp, WatchIconColor.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_bell_outline), contentDescription = "Watchlist alerts", tint = WatchIconColor, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("No tokens watched yet", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Check any token, then tap \"Watch this token\" under its score to add it here for price and score alerts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 280.dp),
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onCheckTab,
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = MintOnPrimary),
                ) { Text("Check a token", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                Spacer(Modifier.height(20.dp))
                Text("Quick add an example:", style = MaterialTheme.typography.bodyMedium, color = MintTextMuted)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple("USDC", "USD Coin", "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"),
                        Triple("BONK", "Bonk", "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"),
                    ).forEach { (sym, name, addr) ->
                        OutlinedButton(
                            onClick = {
                                items = WatchStore.upsert(context, WatchItem(addr, sym, name, null, null))
                                WatchWorker.schedule(context)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SecondaryBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextSecondary),
                        ) { Text("+ $sym", maxLines = 1) }
                    }
                }
                Spacer(Modifier.height(24.dp))
                PocketCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
            PocketCard(Modifier.clickable { onOpen(item.address, item.poolAddress) }) {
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
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MintTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
    onOpenToken: (String) -> Unit = {},
) {
    var balance by remember { mutableStateOf<Double?>(null) }
    var holdingsResult by remember { mutableStateOf<HoldingsResult?>(null) }
    var holdingsChecked by remember { mutableStateOf(false) }
    var holdingsLoading by remember { mutableStateOf(false) }
    var holdingScores by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var holdingScoreFailed by remember { mutableStateOf<Set<String>>(emptySet()) }
    var holdingsProgress by remember { mutableStateOf<String?>(null) }
    val walletScope = rememberCoroutineScope()
    var holdingsJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var holdingsSeq by remember { mutableStateOf(0) }
    LaunchedEffect(state.address) {
        // New wallet: cancel old job, never show previous wallet's holdings.
        holdingsJob?.cancel(); holdingsSeq++
        holdingsResult = null
        holdingsChecked = false
        holdingsLoading = false
        holdingScores = emptyMap()
        holdingScoreFailed = emptySet()
        holdingsProgress = null
        balance = null
        val addr = state.address
        if (addr != null) balance = Api.solBalance(addr)
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 32.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Wallet", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Check mainnet holdings. Signing is optional.",
            style = MaterialTheme.typography.bodyMedium,
            color = MintTextMuted,
        )
      } }
      item { Column(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(WalletIconColor.copy(alpha = 0.14f)).border(1.dp, WalletIconColor.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_wallet_outline), contentDescription = "Wallet", tint = WalletIconColor, modifier = Modifier.size(30.dp))
        }
        Text(
            if (state.address == null) "Connect your Seeker wallet" else "Your Seeker wallet",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            "Read-only. Your keys stay in your wallet.",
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
            PocketCard {
                Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("After connecting", style = MaterialTheme.typography.titleSmall)
                    listOf(
                        "Holdings health check" to "Every mainnet token scored, riskiest first to review.",
                        "Optional message signing" to "Prove the wallet is yours. No transaction, no fees.",
                        "Read-only" to "PocketCheck never moves funds or asks for your seed phrase.",
                    ).forEach { (t, d) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = MintPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(t, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(d, style = MaterialTheme.typography.bodySmall, color = MintTextMuted)
                            }
                        }
                    }
                }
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
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Sign PocketCheck message") }
            OutlinedButton(
                onClick = {
                    val addr = state.address ?: return@OutlinedButton
                    holdingsLoading = true
                    holdingScores = emptyMap()
                    holdingScoreFailed = emptySet()
                    holdingsJob?.cancel()
                    val seq = ++holdingsSeq
                    holdingsJob = walletScope.launch {
                        // Mainnet holdings (real tokens): quote each mint,
                        // sort by USD value (unknown value last), then
                        // score the top 10 by value.
                        val found = Api.walletHoldings(addr)
                        if (seq != holdingsSeq || state.address != addr) return@launch
                        val gate = Semaphore(4)
                        val priced = if (found == null) null else {
                            // Quote at most 50 (by quantity) with progress and a
                            // per-quote budget; coverage is disclosed, and the
                            // result is never claimed as a full-wallet top 10
                            // when holdings were left unquoted (F21/F22/F25).
                            val toQuote = found.holdings.take(50)
                            var done = 0
                            if (seq == holdingsSeq) holdingsProgress =
                                "Found ${found.holdings.size} holding(s). Quoting 0 of ${toQuote.size}…"
                            val quotes = coroutineScope {
                                toQuote.map { h ->
                                    async { gate.withPermit {
                                        val q = withTimeoutOrNull(12_000) { Api.tokenPriceUsd(h.mint) }
                                        done++
                                        if (seq == holdingsSeq) holdingsProgress =
                                            "Found ${found.holdings.size} holding(s). Quoting $done of ${toQuote.size}…"
                                        h.mint to q
                                    } }
                                }.awaitAll().toMap()
                            }
                            if (seq != holdingsSeq || state.address != addr) return@launch
                            found.copy(
                                holdings = sortHoldingsByValue(
                                    found.holdings.map { it.copy(priceUsd = quotes[it.mint]) },
                                ),
                                quotedCount = toQuote.size,
                                pricedCount = quotes.values.count { it != null },
                            )
                        }
                        holdingsResult = priced
                        holdingsChecked = true
                        holdingsLoading = false
                        holdingsProgress = null
                        coroutineScope {
                            priced?.holdings?.take(10)?.map { h ->
                                async {
                                    gate.withPermit {
                                        try {
                                            val sc = scoreToken(Api.tokenReport(h.mint)).score
                                            if (seq == holdingsSeq) holdingScores = holdingScores + (h.mint to sc)
                                        } catch (e: Exception) {
                                            if (seq == holdingsSeq) holdingScoreFailed = holdingScoreFailed + h.mint
                                        }
                                    }
                                }
                            }?.awaitAll()
                        }
                    }
                },
                enabled = !state.isLoading && !holdingsLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SecondaryBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextSecondary),
            ) { Text(if (holdingsLoading) "Checking mainnet holdings…" else "Check my holdings (mainnet)") }
            holdingsProgress?.let { progress ->
                Text(progress, style = MaterialTheme.typography.bodySmall, color = MintTextMuted,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (holdingsChecked) {
                PocketCard {
                    Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Holdings health check (mainnet)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Real mainnet tokens in this wallet. Up to 10 are scored. Score = safety, higher is safer. " +
                                "The SOL balance above is Devnet (test network) and is separate.",
                            style = MaterialTheme.typography.bodySmall, color = MintTextMuted,
                        )
                        val result = holdingsResult
                        when {
                            result == null -> Text(
                                "Couldn't load mainnet holdings from Solana RPC. Try again later.",
                                style = MaterialTheme.typography.bodyMedium, color = MintWarning,
                            )
                            result.holdings.isEmpty() -> Text(
                                if (result.isComplete)
                                    "No token holdings found for this wallet on mainnet."
                                else
                                    "No holdings loaded, and part of the check failed — this list may be incomplete.",
                                style = MaterialTheme.typography.bodyMedium, color = MintTextSecondary,
                            )
                            else -> {
                                if (!result.isComplete) Text(
                                    "Part of the mainnet check failed (${result.failedPrograms} of ${result.totalPrograms} token programs, ${result.unparsedAccounts} unparsed account(s)) — this list may be incomplete.",
                                    style = MaterialTheme.typography.bodySmall, color = MintWarning,
                                )
                                Text(
                                    "${result.holdings.size} holding(s) found · ${result.pricedCount} priced · " +
                                        "${result.holdings.size - result.pricedCount} value unknown · " +
                                        "scoring up to 10 highest priced.",
                                    style = MaterialTheme.typography.bodySmall, color = MintTextMuted,
                                )
                                if (result.holdings.size > result.quotedCount) Text(
                                    "Only ${result.quotedCount} of ${result.holdings.size} holdings were quoted (largest quantities first), " +
                                        "so this may not be the full wallet's value top 10.",
                                    style = MaterialTheme.typography.bodySmall, color = MintWarning,
                                )
                                Text(
                                    "Sorted by USD value; holdings whose price could not be quoted are shown last as value unknown." +
                                        if (result.holdings.size > 10) " Showing 10 of ${result.holdings.size}." else "",
                                    style = MaterialTheme.typography.bodySmall, color = MintTextMuted,
                                )
                                result.holdings.take(10).forEach { h ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable { onOpenToken(h.mint) },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${h.mint.take(4)}…${h.mint.takeLast(4)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                "Amount ${"%.4f".format(h.amount)} · " +
                                                    (h.valueUsd?.let { "≈${fmtUsd(it)}" } ?: "value unknown") +
                                                    " · tap for full check" +
                                                    if (h.mint in holdingScoreFailed) " · scoring failed" else "",
                                                style = MaterialTheme.typography.bodySmall, color = MintTextMuted,
                                            )
                                        }
                                        val sc = holdingScores[h.mint]
                                        Text(
                                            if (sc == null) "Score —" else "Score $sc/100",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = when {
                                                sc == null -> MintTextMuted
                                                sc >= 75 -> MintPositive
                                                sc >= 55 -> MintWarning
                                                else -> MintNegative
                                            },
                                        )
                                    }
                                }
                                if (holdingScoreFailed.isNotEmpty()) Text(
                                    "${holdingScoreFailed.size} holding(s) could not be scored — results are incomplete.",
                                    style = MaterialTheme.typography.bodySmall, color = MintWarning,
                                )
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = onDisconnect, enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SecondaryBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MintTextSecondary),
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
        } }
    }
}
