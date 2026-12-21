package com.example.ui.screens

import android.Manifest
import android.util.Size
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.theme.LocalZixColors
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

@Composable
fun QrDesktopScannerOverlay(
    onDismiss: () -> Unit,
    onConfirmQrLink: (String) -> Unit
) {
    BackHandler { onDismiss() }

    val c = LocalZixColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var detectedLink by remember { mutableStateOf<String?>(null) }
    var manualLink by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember { MultiFormatReader() }
    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundProvider?.unbindAll() }
            analyzerExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZixGlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "סגור",
                    onClick = onDismiss,
                    modifier = Modifier.testTag("qr_scanner_close"),
                    useBackdrop = false
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "סריקת QR לקישור מכשיר שולחני",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF111824))
                    .border(1.5.dp, c.ac.copy(alpha = 0.6f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val future = ProcessCameraProvider.getInstance(ctx)
                            future.addListener({
                                val provider = runCatching { future.get() }.getOrNull() ?: return@addListener
                                boundProvider = provider
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                                // Cap analysis at 720p and decode at
                                // most ~7 frames/sec: full-resolution
                                // frames decoded back-to-back were
                                // pure heat/battery for a QR code
                                // that reads fine at 720p.
                                var lastDecodeMs = 0L
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .setResolutionSelector(
                                        ResolutionSelector.Builder()
                                            .setResolutionStrategy(
                                                ResolutionStrategy(
                                                    Size(1280, 720),
                                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                                )
                                            )
                                            .build()
                                    )
                                    .build()
                                    .also { imageAnalysis ->
                                        imageAnalysis.setAnalyzer(analyzerExecutor) { image ->
                                            try {
                                                val nowMs = System.currentTimeMillis()
                                                if (detectedLink == null && nowMs - lastDecodeMs >= 140L) {
                                                    lastDecodeMs = nowMs
                                                    val plane = image.planes.firstOrNull()
                                                    if (plane != null) {
                                                        val buffer = plane.buffer
                                                        val data = ByteArray(buffer.remaining())
                                                        buffer.get(data)
                                                        val source = PlanarYUVLuminanceSource(
                                                            data,
                                                            plane.rowStride,
                                                            image.height,
                                                            0,
                                                            0,
                                                            image.width,
                                                            image.height,
                                                            false
                                                        )
                                                        val bitmap = BinaryBitmap(HybridBinarizer(source))
                                                        val decoded = reader.decodeWithState(bitmap)?.text.orEmpty()
                                                        reader.reset()
                                                        if (decoded.startsWith("tg://login", ignoreCase = true)) {
                                                            ContextCompat.getMainExecutor(ctx).execute {
                                                                if (detectedLink == null) {
                                                                    detectedLink = decoded
                                                                    onConfirmQrLink(decoded)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            } catch (_: Throwable) {
                                                reader.reset()
                                            } finally {
                                                image.close()
                                            }
                                        }
                                    }
                                runCatching {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .border(2.dp, c.ac, RoundedCornerShape(22.dp))
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = c.ac, modifier = Modifier.size(48.dp))
                        Text("נדרשת גישה למצלמה לסריקת קוד QR", color = Color.White, fontSize = 15.sp)
                        ZixGlassButton(
                            onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                            style = ZixGlassButtonStyle.Clear,
                            useBackdrop = false
                        ) {
                            Text("אשר גישה למצלמה", color = Color.White)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.card)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "או הזינו קישור התחברות ידנית (tg://login?token=...)",
                    color = c.mut,
                    fontSize = 12.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualLink,
                        onValueChange = { manualLink = it },
                        placeholder = { Text("tg://login?token=...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    ZixGlassButton(
                        text = "אשר",
                        onClick = { onConfirmQrLink(manualLink) },
                        modifier = Modifier.height(50.dp),
                        enabled = manualLink.isNotBlank(),
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false
                    )
                }
            }
        }
    }
}
