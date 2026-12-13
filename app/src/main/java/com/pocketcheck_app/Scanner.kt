package com.pocketcheck_app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.pocketcheck_app.ui.theme.MintOnPrimary
import com.pocketcheck_app.ui.theme.MintPrimary
import com.pocketcheck_app.ui.theme.MintSurface
import com.pocketcheck_app.ui.theme.MintTextPrimary
import com.pocketcheck_app.ui.theme.MintTextSecondary
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

// Camera QR scanner: point at a token QR (from X, Telegram, a launchpad page)
// or choose a saved QR screenshot, then PocketCheck checks it before you buy.
@Composable
fun QrScanner(onFound: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var message by remember { mutableStateOf<String?>(null) }
    var readingImage by remember { mutableStateOf(false) }
    val delivered = remember { AtomicBoolean(false) }

    fun deliver(address: String) {
        if (delivered.compareAndSet(false, true)) onFound(address)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            message = "Camera is off. You can still choose a saved QR image."
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        readingImage = true
        message = "Reading QR image…"
        val scanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
        try {
            val image = InputImage.fromFilePath(context, uri)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val address = barcodes.asSequence()
                        .mapNotNull { it.rawValue }
                        .mapNotNull { extractAddress(it) }
                        .firstOrNull()
                    if (address != null) {
                        deliver(address)
                    } else {
                        message = "No Solana token address found in that image. " +
                            "Try a clearer QR screenshot."
                    }
                }
                .addOnFailureListener {
                    message = "That image could not be read. Try another QR screenshot."
                }
                .addOnCompleteListener {
                    readingImage = false
                    scanner.close()
                }
        } catch (_: Exception) {
            readingImage = false
            scanner.close()
            message = "That image could not be opened. Try another QR screenshot."
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val frameSize = min(maxWidth.value * 0.74f, 340f).dp
        val frameTop = ((maxHeight - frameSize) / 2 - 42.dp).coerceAtLeast(92.dp)

        if (hasPermission) {
            CameraPreview(
                delivered = delivered,
                onFound = ::deliver,
                onError = {
                    message = "Camera could not start. Choose a saved QR image instead."
                }
            )
            ScannerFrame(frameTopDp = frameTop.value, frameSizeDp = frameSize.value)
        } else {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MintSurface,
            ) {
                Column(
                    Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Camera permission is needed to scan token QR codes.",
                        color = MintTextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "You can also choose a QR screenshot from your photos.",
                        color = MintTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Allow camera")
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.58f),
        ) {
            Text(
                "Scan a token QR code",
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (hasPermission) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = frameTop + frameSize + 18.dp, start = 28.dp, end = 28.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Align the QR code inside the frame",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
                if (message != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message.orEmpty(),
                        color = MintPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else if (message != null) {
            Text(
                message.orEmpty(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 28.dp, end = 28.dp, bottom = 104.dp),
                color = MintPrimary,
                textAlign = TextAlign.Center,
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { imageLauncher.launch("image/*") },
                enabled = !readingImage,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.58f),
                    contentColor = Color.White,
                    disabledContentColor = MintTextSecondary,
                ),
                border = BorderStroke(1.dp, MintPrimary),
            ) {
                Text(
                    if (readingImage) "Reading…" else "Choose QR image",
                    fontSize = 15.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Button(
                onClick = onClose,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintPrimary,
                    contentColor = MintOnPrimary,
                ),
            ) {
                Text("Close scanner", fontSize = 15.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun ScannerFrame(frameTopDp: Float, frameSizeDp: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val frameSize = frameSizeDp.dp.toPx()
        val left = (size.width - frameSize) / 2f
        val top = frameTopDp.dp.toPx()
        val right = left + frameSize
        val bottom = top + frameSize
        val dim = Color.Black.copy(alpha = 0.48f)

        // Dim everything outside the guide frame while keeping the center clear.
        drawRect(dim, Offset.Zero, Size(size.width, top))
        drawRect(dim, Offset(0f, bottom), Size(size.width, size.height - bottom))
        drawRect(dim, Offset(0f, top), Size(left, frameSize))
        drawRect(dim, Offset(right, top), Size(size.width - right, frameSize))

        drawRoundRect(
            color = Color.White.copy(alpha = 0.32f),
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(24.dp.toPx()),
            style = Stroke(width = 2.dp.toPx()),
        )

        val corner = 38.dp.toPx()
        val stroke = 5.dp.toPx()
        val radius = 24.dp.toPx()
        // Four mint corner brackets make the intended scan area obvious.
        drawLine(MintPrimary, Offset(left + radius, top), Offset(left + corner, top), stroke, StrokeCap.Round)
        drawLine(MintPrimary, Offset(left, top + radius), Offset(left, top + corner), stroke, StrokeCap.Round)
        drawLine(MintPrimary, Offset(right - corner, top), Offset(right - radius, top), stroke, StrokeCap.Round)
        drawLine(MintPrimary, Offset(right, top + radius), Offset(right, top + corner), stroke, StrokeCap.Round)
        drawLine(MintPrimary, Offset(left + radius, bottom), Offset(left + corner, bottom), stroke, StrokeCap.Round)
        drawLine(MintPrimary, Offset(left, bottom - corner), Offset(left, bottom - radius), stroke, StrokeCap.Round)
        drawLine(MintPrimary, Offset(right - corner, bottom), Offset(right - radius, bottom), stroke, StrokeCap.Round)
        drawLine(MintPrimary, Offset(right, bottom - corner), Offset(right, bottom - radius), stroke, StrokeCap.Round)
    }
}

@Composable
private fun CameraPreview(
    delivered: AtomicBoolean,
    onFound: (String) -> Unit,
    onError: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val disposed = remember { AtomicBoolean(false) }
    var providerRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var scannerRef by remember { mutableStateOf<com.google.mlkit.vision.barcode.BarcodeScanner?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            disposed.set(true)
            try { providerRef?.unbindAll() } catch (_: Exception) {}
            try { scannerRef?.close() } catch (_: Exception) {}
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                if (disposed.get()) return@addListener
                try {
                    val provider = providerFuture.get()
                    providerRef = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val scanner = BarcodeScanning.getClient(
                        BarcodeScannerOptions.Builder()
                            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                            .build()
                    )
                    scannerRef = scanner
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { proxy: ImageProxy ->
                        val mediaImage = proxy.image
                        if (mediaImage != null && !delivered.get()) {
                            val image = InputImage.fromMediaImage(
                                mediaImage, proxy.imageInfo.rotationDegrees
                            )
                            scanner.process(image)
                                .addOnSuccessListener { barcodes: List<Barcode> ->
                                    val address = barcodes.asSequence()
                                        .mapNotNull { it.rawValue }
                                        .mapNotNull { extractAddress(it) }
                                        .firstOrNull()
                                    if (address != null) onFound(address)
                                }
                                .addOnCompleteListener { proxy.close() }
                        } else {
                            proxy.close()
                        }
                    }
                    if (disposed.get()) { scanner.close(); return@addListener }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                } catch (_: Exception) {
                    onError()
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}
