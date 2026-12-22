package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Base64
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import java.io.ByteArrayOutputStream

/** Captures the app's own current screen (never gallery upload). */
fun captureAppScreen(view: View): Bitmap? = runCatching {
    val root = view.rootView
    val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
    root.draw(Canvas(bmp))
    // Downscale for Firestore size limits.
    val targetW = 540
    if (bmp.width > targetW) {
        val h = (bmp.height.toFloat() * targetW / bmp.width).toInt()
        Bitmap.createScaledBitmap(bmp, targetW, h, true)
    } else bmp
}.getOrNull()

private fun applyBlurBoxes(src: Bitmap, boxes: List<Offset>): Bitmap {
    if (boxes.isEmpty()) return src
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val paint = android.graphics.Paint().apply { color = android.graphics.Color.rgb(40, 40, 48) }
    boxes.forEach { center ->
        val w = out.width * 0.42f
        val h = out.height * 0.10f
        val left = (center.x * out.width - w / 2).coerceIn(0f, out.width - w)
        val top = (center.y * out.height - h / 2).coerceIn(0f, out.height - h)
        // Pixelate: shrink region then stretch back, plus dark overlay.
        runCatching {
            val region = Bitmap.createBitmap(
                out, left.toInt(), top.toInt(), w.toInt(), h.toInt()
            )
            val tiny = Bitmap.createScaledBitmap(region, 8, 4, true)
            canvas.drawBitmap(
                tiny, null,
                android.graphics.RectF(left, top, left + w, top + h),
                android.graphics.Paint().apply { isFilterBitmap = false }
            )
        }
        paint.alpha = 90
        canvas.drawRect(left, top, left + w, top + h, paint)
    }
    return out
}

fun encodeFeedbackScreenshot(src: Bitmap, boxes: List<Offset>): String {
    val blurred = applyBlurBoxes(src, boxes)
    val stream = ByteArrayOutputStream()
    blurred.compress(Bitmap.CompressFormat.JPEG, 55, stream)
    return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
}

/** 6.2 rating / bug report dialog with in-app screenshot + blur. */
@Composable
fun FeedbackDialog(
    screenshot: Bitmap?,
    onDismiss: () -> Unit,
    onSubmit: (stars: Int, text: String, screenshotBase64: String) -> Unit
) {
    val c = LocalZixColors.current
    var stars by remember { mutableIntStateOf(5) }
    var text by remember { mutableStateOf("") }
    var blurBoxes by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val preview = remember(screenshot, blurBoxes) {
        screenshot?.let { applyBlurBoxes(it, blurBoxes) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(c.card)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "דרג / דווח על בעיה",
                color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { i ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "$i כוכבים",
                        tint = if (i <= stars) Color(0xFFFFB300) else c.mut,
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { stars = i }
                    )
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(1000) },
                label = { Text("מה אהבת / מה מפריע?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            if (preview != null) {
                Text(
                    "צילום המסך שיצורף — הקש על פרטים כדי לטשטש אותם:",
                    color = c.mut, fontSize = 12.5.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                blurBoxes = blurBoxes + Offset(
                                    offset.x / size.width,
                                    offset.y / size.height
                                )
                            }
                        }
                ) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "תצוגה מקדימה של צילום המסך",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                    )
                }
                if (blurBoxes.isNotEmpty()) {
                    ZixGlassButton(
                        text = "נקה טשטושים",
                        onClick = { blurBoxes = emptyList() },
                        useBackdrop = false
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = onDismiss,
                    useBackdrop = false,
                    modifier = Modifier.weight(1f)
                )
                ZixGlassButton(
                    text = "שלח לצוות Zix",
                    onClick = {
                        val encoded = screenshot?.let {
                            encodeFeedbackScreenshot(it, blurBoxes)
                        }.orEmpty()
                        onSubmit(stars, text.trim(), encoded)
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
