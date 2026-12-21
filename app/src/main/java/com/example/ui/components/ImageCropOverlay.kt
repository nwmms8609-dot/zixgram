package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ZixAccentBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

@Composable
fun ImageCropOverlay(
    sourceUri: Uri,
    title: String = "התאמת תמונה",
    circularMask: Boolean = true,
    onCancel: () -> Unit,
    onCropped: (String) -> Unit,
    onError: (String) -> Unit
) {
    BackHandler(onBack = onCancel)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var rotationDeg by remember(sourceUri) { mutableIntStateOf(0) }
    var scale by remember(sourceUri) { mutableFloatStateOf(1f) }
    var offset by remember(sourceUri) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(sourceUri) {
        val bmp = withContext(Dispatchers.IO) { decodeBitmapForCrop(context, sourceUri) }
        if (bmp == null) {
            onError("לא ניתן לפתוח את התמונה שנבחרה")
            onCancel()
        } else {
            sourceBitmap = bmp
        }
    }

    // Rotation of a full-size bitmap runs on a background dispatcher;
    // the previous bitmap stays on screen until the rotated one is
    // ready instead of freezing the UI thread on every tap.
    var displayBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(sourceBitmap, rotationDeg) {
        val bmp = sourceBitmap ?: return@LaunchedEffect
        displayBitmap = if (rotationDeg % 360 == 0) {
            bmp
        } else {
            withContext(Dispatchers.Default) {
                rotateBitmap(bmp, rotationDeg.toFloat())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060A12))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ZixGlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "ביטול",
                    onClick = onCancel,
                    modifier = Modifier.testTag("crop_cancel_button"),
                    useBackdrop = false
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                ZixGlassIconButton(
                    icon = Icons.Rounded.RotateRight,
                    contentDescription = "סובב",
                    onClick = {
                        rotationDeg = (rotationDeg + 90) % 360
                        offset = Offset.Zero
                    },
                    modifier = Modifier.testTag("crop_rotate_button"),
                    useBackdrop = false
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clipToBounds()
                    .background(Color.Black)
                    .onSizeChanged { viewportSize = it }
                    .pointerInput(displayBitmap) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            val maxPanX = (viewportSize.width * (nextScale - 1f)) / 2f + viewportSize.width * 0.35f
                            val maxPanY = (viewportSize.height * (nextScale - 1f)) / 2f + viewportSize.height * 0.35f
                            scale = nextScale
                            offset = Offset(
                                x = (offset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                y = (offset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (displayBitmap == null) {
                    CircularProgressIndicator(color = ZixAccentBlue)
                } else {
                    Image(
                        bitmap = displayBitmap!!.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    ) {
                        drawRect(Color.Black.copy(alpha = 0.55f))
                        if (circularMask) {
                            drawCircle(
                                color = Color.Transparent,
                                radius = size.minDimension / 2f,
                                center = center,
                                blendMode = BlendMode.Clear
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = size.minDimension / 2f,
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        } else {
                            drawRect(
                                color = Color.Transparent,
                                blendMode = BlendMode.Clear
                            )
                            drawRect(
                                color = Color.White.copy(alpha = 0.85f),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("זום", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    ZixGlassSlider(
                        value = scale,
                        onValueChange = { scale = it },
                        modifier = Modifier.weight(1f),
                        valueRange = 1f..4f,
                        accent = ZixAccentBlue,
                        useBackdrop = false
                    )
                }

                ZixGlassButton(
                    onClick = {
                        val bmp = displayBitmap ?: return@ZixGlassButton
                        isSaving = true
                        scope.launch {
                            val outPath = withContext(Dispatchers.IO) {
                                cropAndSaveBitmap(
                                    context = context,
                                    bitmap = bmp,
                                    viewportPx = viewportSize.width.coerceAtLeast(1),
                                    scale = scale,
                                    offset = offset
                                )
                            }
                            isSaving = false
                            if (outPath != null) {
                                onCropped(outPath)
                            } else {
                                onError("חיתוך התמונה נכשל")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("crop_confirm_button"),
                    enabled = !isSaving && displayBitmap != null && viewportSize.width > 0,
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                        Text("שמור והעלה תמונה", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun decodeBitmapForCrop(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = max(info.size.width, info.size.height)
                if (maxSide > 2048) {
                    val ratio = 2048f / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, optsBounds) }
            var sample = 1
            while (optsBounds.outWidth / sample > 2048 || optsBounds.outHeight / sample > 2048) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }
    }.getOrNull()
}

private fun rotateBitmap(bmp: Bitmap, degrees: Float): Bitmap {
    val matrix = android.graphics.Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
}

private fun cropAndSaveBitmap(
    context: Context,
    bitmap: Bitmap,
    viewportPx: Int,
    scale: Float,
    offset: Offset
): String? {
    return runCatching {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val v = viewportPx.toFloat()

        // ContentScale.Crop fits the smaller dimension to viewport
        val baseFitScale = max(v / bw, v / bh)
        val totalScale = baseFitScale * scale

        val drawnWidth = bw * totalScale
        val drawnHeight = bh * totalScale

        val leftOnScreen = (v - drawnWidth) / 2f + offset.x
        val topOnScreen = (v - drawnHeight) / 2f + offset.y

        val srcLeft = ((-leftOnScreen) / totalScale).coerceIn(0f, bw - 1f)
        val srcTop = ((-topOnScreen) / totalScale).coerceIn(0f, bh - 1f)
        val srcRight = ((v - leftOnScreen) / totalScale).coerceIn(srcLeft + 1f, bw)
        val srcBottom = ((v - topOnScreen) / totalScale).coerceIn(srcTop + 1f, bh)

        val cropW = (srcRight - srcLeft).toInt().coerceAtLeast(1)
        val cropH = (srcBottom - srcTop).toInt().coerceAtLeast(1)
        val squareSide = min(cropW, cropH)

        val cropped = Bitmap.createBitmap(
            bitmap,
            srcLeft.toInt().coerceIn(0, (bitmap.width - 1).coerceAtLeast(0)),
            srcTop.toInt().coerceIn(0, (bitmap.height - 1).coerceAtLeast(0)),
            squareSide.coerceAtMost(bitmap.width - srcLeft.toInt()),
            squareSide.coerceAtMost(bitmap.height - srcTop.toInt())
        )
        val targetSize = min(1024, squareSide).coerceAtLeast(256)
        val scaled = if (cropped.width != targetSize) {
            Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        } else {
            cropped
        }
        val outFile = File(context.cacheDir, "zix_cropped_${System.currentTimeMillis()}.jpg")
        outFile.outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        outFile.absolutePath
    }.getOrNull()
}
